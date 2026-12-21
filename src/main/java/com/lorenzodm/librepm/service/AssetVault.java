package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.Asset;
import com.lorenzodm.librepm.core.entity.AssetVersion;
import com.lorenzodm.librepm.repository.AssetRepository;
import com.lorenzodm.librepm.repository.AssetVersionRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The project's file vault: the versions of an attachment and the check of its bytes against the recorded SHA-256.
 * The current version lives in the shared database and in the local cache; earlier versions stay on the disk of
 * the computer that received them, and are never sent anywhere else.
 */
@Service
@Transactional
public class AssetVault {

    public enum Integrity { INTACT, CHANGED, MISSING, UNVERIFIED }

    private static final int MAX_COMMENT = 1_000;

    private final AssetRepository assets;
    private final AssetVersionRepository versions;
    private final UserRepository users;
    private final FileStorageService storage;
    private final AssetContentStore contents;
    private final ProjectAccess access;

    public AssetVault(AssetRepository assets, AssetVersionRepository versions, UserRepository users,
                      FileStorageService storage, AssetContentStore contents, ProjectAccess access) {
        this.assets = assets;
        this.versions = versions;
        this.users = users;
        this.storage = storage;
        this.contents = contents;
        this.access = access;
    }

    /** The versions of a file, newest first; a file never replaced has the one version it was uploaded with. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> versions(String actor, String projectId, String assetId) {
        access.require(actor, projectId, "PROJECT_READ");
        Asset asset = asset(assetId, projectId);
        List<AssetVersion> recorded = versions.findByAssetIdOrderByVersionNumberDesc(assetId);
        if (recorded.isEmpty()) return List.of(view(first(asset), true));
        List<Map<String, Object>> out = new ArrayList<>();
        for (AssetVersion version : recorded) out.add(view(version, version == recorded.getFirst()));
        return out;
    }

    /**
     * A new version of a file: it becomes the content everyone downloads, while the previous one keeps its number
     * and stays on this computer.
     */
    public Map<String, Object> addVersion(String actor, String projectId, String assetId, MultipartFile file, String comment) {
        access.require(actor, projectId, "PROJECT_READ");
        Asset asset = asset(assetId, projectId);
        access.require(actor, projectId, asset.getTask() != null ? "TASK_WRITE" : "PROJECT_WRITE");
        String note = RequestValues.limited(comment, "comment", MAX_COMMENT);
        if (versions.findTopByAssetIdOrderByVersionNumberDesc(assetId).isEmpty()) versions.save(first(asset));
        FileStorageService.StoredFile stored = storage.store(file);
        try {
            asset.setFileName(stored.originalFileName());
            asset.setFilePath(stored.relativePath());
            asset.setMimeType(stored.mimeType());
            asset.setSizeBytes(stored.sizeBytes());
            asset.setChecksum(stored.checksumSha256());
            assets.saveAndFlush(asset);
            contents.save(assetId, stored.absolutePath());
        } catch (IOException | RuntimeException error) {
            try { Files.deleteIfExists(stored.absolutePath()); } catch (IOException ignored) { /* nothing to clean */ }
            if (error instanceof RuntimeException runtime) throw runtime;
            throw new IllegalStateException("The new version could not be saved", error);
        }
        AssetVersion version = new AssetVersion();
        version.setAsset(asset);
        version.setVersionNumber(versions.findTopByAssetIdOrderByVersionNumberDesc(assetId).orElseThrow().getVersionNumber() + 1);
        version.setFilePath(stored.relativePath());
        version.setFileSize(stored.sizeBytes());
        version.setChecksum(stored.checksumSha256());
        version.setComment(note);
        users.findById(actor).ifPresent(version::setUploadedBy);
        return view(versions.save(version), true);
    }

    /** An earlier version, from this computer's disk; the current one comes from the attachment download. */
    @Transactional(readOnly = true)
    public AssetService.AssetContent earlierVersion(String actor, String projectId, String assetId, int number) {
        access.require(actor, projectId, "PROJECT_READ");
        Asset asset = asset(assetId, projectId);
        List<AssetVersion> recorded = versions.findByAssetIdOrderByVersionNumberDesc(assetId);
        AssetVersion version = (recorded.isEmpty() ? List.of(first(asset)) : recorded).stream()
                .filter(v -> v.getVersionNumber() == number).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Version not found"));
        Path local = local(version.getFilePath());
        if (local == null || !Files.isRegularFile(local)) {
            throw new ResourceNotFoundException("This version is kept only on the computer that received it");
        }
        Asset named = new Asset();
        named.setFileName(asset.getFileName());
        named.setMimeType(asset.getMimeType());
        return new AssetService.AssetContent(named, new FileSystemResource(local));
    }

    /**
     * Reads the file again and compares it with the SHA-256 recorded at upload: the shared copy, the copy on this
     * computer and the earlier versions kept here.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> integrity(String actor, String projectId, String assetId) {
        access.require(actor, projectId, "PROJECT_READ");
        Asset asset = asset(assetId, projectId);
        String expected = blankToNull(asset.getChecksum());
        List<String> found = new ArrayList<>();
        if (contents.exists(assetId)) found.add(sharedDigest(assetId));
        Path local = local(asset.getFilePath());
        if (local != null && Files.isRegularFile(local)) found.add(fileDigest(local));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("assetId", assetId);
        out.put("status", status(expected, found));
        out.put("expected", expected);
        // A differing copy is the one worth showing; otherwise any copy, all being equal.
        out.put("actual", found.stream().filter(d -> expected != null && !d.equalsIgnoreCase(expected)).findFirst()
                .orElse(found.isEmpty() ? null : found.getFirst()));
        out.put("checkedAt", Instant.now().toString());
        List<Map<String, Object>> earlier = new ArrayList<>();
        List<AssetVersion> recorded = versions.findByAssetIdOrderByVersionNumberDesc(assetId);
        for (AssetVersion version : recorded.size() > 1 ? recorded.subList(1, recorded.size()) : List.<AssetVersion>of()) {
            Path file = local(version.getFilePath());
            boolean here = file != null && Files.isRegularFile(file);
            earlier.add(Map.of("versionNumber", version.getVersionNumber(),
                    "status", here ? status(blankToNull(version.getChecksum()), List.of(fileDigest(file))) : Integrity.MISSING));
        }
        out.put("versions", earlier);
        return out;
    }

    /** Removes the earlier versions kept on this computer, with their records, when the file goes away. */
    public void forget(String assetId) {
        for (AssetVersion version : versions.findByAssetIdOrderByVersionNumberDesc(assetId)) {
            Path file = local(version.getFilePath());
            if (file != null) {
                try { Files.deleteIfExists(file); } catch (IOException ignored) { /* the record goes anyway */ }
            }
            versions.delete(version);
        }
    }

    private static Integrity status(String expected, List<String> found) {
        if (found.isEmpty()) return Integrity.MISSING;
        if (expected == null) return Integrity.UNVERIFIED;
        return found.stream().allMatch(expected::equalsIgnoreCase) ? Integrity.INTACT : Integrity.CHANGED;
    }

    private Asset asset(String assetId, String projectId) {
        Asset asset = assets.findById(assetId).orElseThrow(() -> new ResourceNotFoundException("Asset not found in project"));
        String owner = asset.getProjectId() != null ? asset.getProjectId()
                : asset.getTask() != null && asset.getTask().getProject() != null ? asset.getTask().getProject().getId() : null;
        if (!projectId.equals(owner)) throw new ResourceNotFoundException("Asset not found in project");
        return asset;
    }

    /** The version a file had when it was uploaded, before any record of versions existed. */
    private static AssetVersion first(Asset asset) {
        AssetVersion version = new AssetVersion();
        version.setAsset(asset);
        version.setVersionNumber(1);
        version.setFilePath(asset.getFilePath());
        version.setFileSize(asset.getSizeBytes());
        version.setChecksum(asset.getChecksum());
        version.setUploadedBy(asset.getOwner());
        if (asset.getCreatedAt() != null) version.setUploadedAt(asset.getCreatedAt());
        return version;
    }

    private Map<String, Object> view(AssetVersion version, boolean current) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", version.getId());
        out.put("versionNumber", version.getVersionNumber());
        out.put("fileSize", version.getFileSize() != null ? version.getFileSize() : 0);
        out.put("checksum", version.getChecksum() != null ? version.getChecksum() : "");
        out.put("uploadedBy", version.getUploadedBy() != null ? version.getUploadedBy().getDisplayName() : "");
        out.put("uploadedAt", version.getUploadedAt() != null ? version.getUploadedAt().toString() : "");
        out.put("comment", version.getComment() != null ? version.getComment() : "");
        out.put("current", current);
        Path file = current ? null : local(version.getFilePath());
        out.put("availableHere", current || (file != null && Files.isRegularFile(file)));
        return out;
    }

    private Path local(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) return null;
        try {
            return storage.resolveLocal(relativePath);
        } catch (RuntimeException invalid) {
            return null;
        }
    }

    private String sharedDigest(String assetId) {
        MessageDigest digest = sha256();
        try (OutputStream out = new DigestOutputStream(OutputStream.nullOutputStream(), digest)) {
            contents.copyTo(assetId, out);
        } catch (IOException error) {
            throw new IllegalStateException("The shared copy could not be read", error);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static String fileDigest(Path file) {
        MessageDigest digest = sha256();
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[64 * 1024];
            for (int read; (read = in.read(buffer)) != -1; ) digest.update(buffer, 0, read);
        } catch (IOException error) {
            throw new IllegalStateException("The local copy could not be read", error);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
