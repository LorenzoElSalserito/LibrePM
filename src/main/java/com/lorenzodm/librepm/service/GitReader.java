package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/**
 * A local Git repository, read only, through the {@code git} command when it is installed. Each call runs {@code git}
 * without a shell, offline, with the system and global configuration ignored, no hooks, no file-system monitor and no
 * signature checks (which would run other programs), a time limit and a size limit. References given by people are
 * resolved to a commit hash first, and only hashes reach the other commands.
 */
@Service
public class GitReader {

    public record Branch(String name, String commit, Instant date) {}
    public record Commit(String hash, String author, Instant date, String subject, String message) {}
    public record Entry(String name, String path, String type, long size) {}
    public record FileContent(String path, String text, long size, boolean binary, boolean truncated) {}

    private static final Pattern HASH = Pattern.compile("[0-9a-f]{40}([0-9a-f]{24})?");
    /** Branch, tag or hash as people type it, with ^ and ~ for ancestors; never an option, never a search ({@code ^{/text}}). */
    private static final Pattern REF = Pattern.compile("[\\p{L}\\p{N}._/@^~+,-]{1,200}");
    private static final long TIMEOUT_SECONDS = 15;
    /** Ends git processes that run past the time limit; a daemon thread, so it never keeps the application alive. */
    private static final ScheduledExecutorService WATCHDOG = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "git-watchdog");
        thread.setDaemon(true);
        return thread;
    });
    private static final int MAX_OUTPUT = 8 * 1024 * 1024;
    private static final int MAX_FILE = 512 * 1024;
    private static final char UNIT = '\u001f';
    private static final char RECORD = '\u001e';

    private final String command;
    private volatile Boolean installed;

    public GitReader(@Value("${librepm.git.command:git}") String command) {
        this.command = command;
    }

    /** Whether {@code git} runs on this machine. */
    public boolean installed() {
        if (installed == null) {
            try {
                installed = run(null, "--version").startsWith("git version");
            } catch (RuntimeException e) {
                installed = false;
            }
        }
        return installed;
    }

    /** The folder as a repository: it must exist and be the top folder of its own Git working tree. */
    public void requireRepository(String folder) {
        if (!installed()) throw new ConflictException("GIT_NOT_INSTALLED");
        Path path = folder == null ? null : Path.of(folder);
        if (path == null || !path.isAbsolute() || !Files.isDirectory(path)) throw new BadRequestException("GIT_FOLDER_NOT_FOUND");
        // The folder must be the top of its own working tree: a folder inside another repository would show all of it.
        boolean top;
        try {
            top = Path.of(run(path, "rev-parse", "--show-toplevel").strip()).toRealPath().equals(path.toRealPath());
        } catch (ConflictException e) {
            throw e; // git too slow says so, rather than calling the folder something it is not
        } catch (RuntimeException | IOException e) {
            top = false;
        }
        if (!top) throw new BadRequestException("GIT_NOT_A_REPOSITORY");
    }

    public List<Branch> branches(String folder) {
        String out = run(dir(folder), "for-each-ref", "--count=500", "--sort=-committerdate",
                "--format=%(refname:short)" + UNIT + "%(objectname)" + UNIT + "%(committerdate:iso-strict)", "refs/heads", "refs/remotes");
        List<Branch> branches = new ArrayList<>();
        for (String line : out.split("\n")) {
            String[] f = line.split(String.valueOf(UNIT), -1);
            if (f.length == 3 && !f[0].endsWith("/HEAD")) branches.add(new Branch(f[0], f[1], instant(f[2])));
        }
        return branches;
    }

    /** The newest commits reachable from {@code ref} (or from every branch when {@code ref} is null). */
    public List<Commit> commits(String folder, String ref, int limit) {
        Path dir = dir(folder);
        List<String> args = new ArrayList<>(List.of("log", "-n", String.valueOf(Math.max(1, Math.min(limit, 1000))),
                "--format=%H" + UNIT + "%an" + UNIT + "%aI" + UNIT + "%s" + UNIT + "%B" + RECORD));
        if (ref == null) args.add("--branches");
        else {
            String hash = resolveOrUnborn(dir, ref);
            if (hash == null) return List.of();
            args.add(hash);
        }
        String out = run(dir, args.toArray(String[]::new));
        List<Commit> commits = new ArrayList<>();
        for (String record : out.split(String.valueOf(RECORD))) {
            String[] f = record.strip().split(String.valueOf(UNIT), 5);
            if (f.length == 5) commits.add(new Commit(f[0], f[1], instant(f[2]), f[3], f[4].strip()));
        }
        return commits;
    }

    /** The entries of a folder of the tree at {@code ref} ({@code path} empty for the root), folders first. */
    public List<Entry> tree(String folder, String ref, String path) {
        Path dir = dir(folder);
        String clean = cleanPath(path);
        String hash = resolveOrUnborn(dir, ref);
        if (hash == null) return List.of();
        String spec = hash + ":" + clean;
        String out = run(dir, "ls-tree", "-z", "--long", spec);
        List<Entry> entries = new ArrayList<>();
        for (String item : out.split("\0")) {
            int tab = item.indexOf('\t');
            if (tab < 0) continue;
            String[] meta = item.substring(0, tab).trim().split("\\s+");
            if (meta.length < 4) continue;
            String name = item.substring(tab + 1);
            String type = "tree".equals(meta[1]) ? "dir" : "commit".equals(meta[1]) ? "submodule" : "file";
            long size = "-".equals(meta[3]) ? 0 : parseLong(meta[3]);
            entries.add(new Entry(name, clean.isEmpty() ? name : clean + "/" + name, type, size));
        }
        entries.sort((a, b) -> a.type().equals(b.type()) ? a.name().compareToIgnoreCase(b.name()) : "dir".equals(a.type()) ? -1 : 1);
        return entries;
    }

    /** A file at {@code ref}: text up to 512 KiB, or only its size when it is binary. */
    public FileContent file(String folder, String ref, String path) {
        Path dir = dir(folder);
        String clean = cleanPath(path);
        if (clean.isEmpty()) throw new BadRequestException("GIT_PATH_INVALID");
        String spec = resolve(dir, ref) + ":" + clean;
        if (!"blob".equals(run(dir, "cat-file", "-t", spec).strip())) throw new BadRequestException("GIT_PATH_INVALID");
        long size = parseLong(run(dir, "cat-file", "-s", spec).strip());
        byte[] bytes = runBytes(dir, MAX_FILE, "cat-file", "blob", spec);
        boolean binary = false;
        for (byte b : bytes) if (b == 0) { binary = true; break; }
        return new FileContent(clean, binary ? null : new String(bytes, StandardCharsets.UTF_8), size, binary, size > bytes.length);
    }

    /** The commit hash of {@code ref}; 400 when it names no commit. */
    String resolve(Path dir, String ref) {
        String wanted = ref == null || ref.isBlank() ? "HEAD" : ref.strip();
        if (!REF.matcher(wanted).matches() || wanted.startsWith("-")) throw new BadRequestException("GIT_REF_INVALID");
        String hash;
        try {
            hash = run(dir, "rev-parse", "--verify", "--quiet", "--end-of-options", wanted + "^{commit}").strip();
        } catch (ConflictException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new BadRequestException("GIT_REF_INVALID");
        }
        if (!HASH.matcher(hash).matches()) throw new BadRequestException("GIT_REF_INVALID");
        return hash;
    }

    /**
     * The commit of {@code ref}, or null for HEAD in a repository without any commit yet (just made with
     * {@code git init}): an empty history and an empty tree, not a reference that does not exist.
     */
    private String resolveOrUnborn(Path dir, String ref) {
        try {
            return resolve(dir, ref);
        } catch (BadRequestException e) {
            boolean head = ref == null || ref.isBlank() || "HEAD".equals(ref.strip());
            if (head && run(dir, "rev-list", "-n", "1", "--all").isBlank()) return null;
            throw e;
        }
    }

    private static String cleanPath(String path) {
        String clean = path == null ? "" : path.strip().replace('\\', '/').replaceAll("^/+|/+$", "");
        if (!clean.isEmpty()) {
            for (String part : clean.split("/")) {
                if (part.isEmpty() || part.equals(".") || part.equals("..")) throw new BadRequestException("GIT_PATH_INVALID");
            }
        }
        if (clean.indexOf('\0') >= 0 || clean.indexOf('\n') >= 0 || clean.length() > 1000) throw new BadRequestException("GIT_PATH_INVALID");
        return clean;
    }

    private Path dir(String folder) {
        requireRepository(folder);
        return Path.of(folder);
    }

    private String run(Path dir, String... args) {
        return new String(runBytes(dir, MAX_OUTPUT, args), StandardCharsets.UTF_8);
    }

    private byte[] runBytes(Path dir, int limit, String... args) {
        List<String> line = new ArrayList<>(List.of(command, "--no-pager",
                "-c", "core.fsmonitor=false", "-c", "core.hooksPath=" + noHooks(),
                "-c", "log.showSignature=false", "-c", "core.quotePath=false", "-c", "protocol.allow=never"));
        if (dir != null) line.addAll(List.of("-C", dir.toString()));
        line.addAll(Arrays.asList(args));
        ProcessBuilder builder = new ProcessBuilder(line).redirectErrorStream(false).redirectError(ProcessBuilder.Redirect.DISCARD);
        Map<String, String> env = builder.environment();
        env.keySet().removeIf(name -> name.startsWith("GIT_"));
        env.put("GIT_CONFIG_NOSYSTEM", "1");
        env.put("GIT_CONFIG_GLOBAL", noHooks());
        env.put("GIT_TERMINAL_PROMPT", "0");
        env.put("GIT_OPTIONAL_LOCKS", "0");
        env.put("LC_ALL", "C");
        Process process = null;
        ScheduledFuture<?> watchdog = null;
        AtomicBoolean timedOut = new AtomicBoolean();
        try {
            process = builder.start();
            Process started = process;
            // The time limit holds while git works without writing too: past it the process is ended, which also
            // ends the read below.
            watchdog = WATCHDOG.schedule(() -> {
                timedOut.set(true);
                started.destroyForcibly();
            }, TIMEOUT_SECONDS, TimeUnit.SECONDS);
            process.getOutputStream().close();
            byte[] out = readCapped(process.getInputStream(), limit);
            if (timedOut.get()) throw new ConflictException("GIT_TIMEOUT");
            // Enough read: what is left is not wanted (a file past the size shown), so git is stopped.
            if (out.length >= limit) return out;
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS) || timedOut.get()) throw new ConflictException("GIT_TIMEOUT");
            if (process.exitValue() != 0) throw new IllegalStateException("git exited with " + process.exitValue());
            return out;
        } catch (IOException e) {
            if (timedOut.get()) throw new ConflictException("GIT_TIMEOUT");
            throw new IllegalStateException("git could not run", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("git interrupted", e);
        } finally {
            if (watchdog != null) watchdog.cancel(false);
            if (process != null && process.isAlive()) process.destroyForcibly();
        }
    }

    /** Reads at most {@code limit} bytes, then stops reading (the process is ended by the caller). */
    private static byte[] readCapped(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while (out.size() < limit && (read = in.read(buffer, 0, Math.min(buffer.length, limit - out.size()))) != -1) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    /** A path that holds no hooks and no configuration. */
    private static String noHooks() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows") ? "NUL" : "/dev/null";
    }

    private static Instant instant(String value) {
        try {
            return OffsetDateTime.parse(value.strip()).toInstant();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static long parseLong(String value) {
        try {
            return Long.parseLong(value.strip());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
