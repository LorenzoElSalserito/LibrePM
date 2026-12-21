package com.lorenzodm.librepm.service.suite;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.DataReviewItem;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.ProjectMember;
import com.lorenzodm.librepm.core.entity.SuiteLink;
import com.lorenzodm.librepm.core.entity.SuitePeer;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.DataReviewItemRepository;
import com.lorenzodm.librepm.repository.ProjectMemberRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.SuiteLinkRepository;
import com.lorenzodm.librepm.repository.SuitePeerRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/**
 * The adoption with the other app of the suite (owner decision of 19 December 2026): who used AssociaGo before LibrePM,
 * or the other way round, pairs the two apps and reads the references AssociaGo exports. For each type the profile that
 * paired chooses whether its references become proposals of projects, of people, or stay references; each proposal is
 * a case of "Complete the data" ({@link #KIND}) with the project or person whose name matches, when just one does
 * (normalized as AssociaGo does; a person also with the words reversed).
 * Nothing is linked, merged or created on its own.
 */
@Service
public class SuiteAdoption {

    public static final String KIND = "SUITE_LINK_PROPOSAL";
    public static final String ENTITY = "SuiteLink";
    static final int MAX_PAGES = 100;
    private static final Pattern REF_ID = Pattern.compile("^[A-Za-z0-9_-]{1,191}$");
    private static final Pattern CURSOR = Pattern.compile("^[A-Za-z0-9_=-]{1,512}$");
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Set<String> PROJECT_TYPES = Set.of("event", "activity", "project");
    private static final Set<String> PERSON_TYPES = Set.of("member", "volunteer", "person");

    /** What the references of a type become: proposals of projects, of people, or references only. */
    public enum Target { PROJECT, PERSON, REFERENCE }

    /** A project or a profile a reference can be linked to. */
    public record Choice(String id, String name) {}

    private final SuitePeerRepository peers;
    private final SuitePairing pairing;
    private final SuiteClient client;
    private final SuiteLinks cache;
    private final SuiteLinkRepository links;
    private final DataReviewItemRepository items;
    private final ProjectRepository projects;
    private final ProjectMemberRepository members;
    private final UserRepository users;
    private final ProjectAccess access;

    public SuiteAdoption(SuitePeerRepository peers, SuitePairing pairing, SuiteClient client, SuiteLinks cache, SuiteLinkRepository links,
                         DataReviewItemRepository items, ProjectRepository projects, ProjectMemberRepository members,
                         UserRepository users, ProjectAccess access) {
        this.peers = peers;
        this.pairing = pairing;
        this.client = client;
        this.cache = cache;
        this.links = links;
        this.items = items;
        this.projects = projects;
        this.members = members;
        this.users = users;
        this.access = access;
    }

    /** The active pairing, when the actor made it: only that profile adopts. */
    private SuitePeer mine(String actor) {
        SuitePeer peer = peers.findByRevokedAtIsNull().stream().findFirst()
                .orElseThrow(() -> new SuiteException(404, "SUITE_NOT_PAIRED", "LibrePM is not paired"));
        if (!peer.getOwnerUserId().equals(actor)) throw new SuiteException(403, "SUITE_FORBIDDEN", "Only the profile that paired adopts");
        return peer;
    }

    /**
     * Reads every page of the other app's references into the cache, then counts them by type. Outside a transaction:
     * the other app may take its time, and each reference is kept as it comes.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public List<Map<String, Object>> fetch(String actor) {
        SuitePeer peer = mine(actor);
        String token = pairing.outboundToken(peer);
        String cursor = null;
        for (int page = 0; page < MAX_PAGES; page++) {
            SuiteClient.Answer answer = client.send(peer, "GET", "/export/refs?limit=200" + (cursor == null ? "" : "&cursor=" + cursor), token, null);
            if (answer.status() == 401) throw new SuiteException(502, "SUITE_REFUSED", "The other app refused the pairing");
            if (answer.status() != 200 || answer.body() == null || !answer.body().path("items").isArray()) {
                throw new SuiteException(502, "SUITE_ANSWER", "The other app answered something unexpected");
            }
            for (JsonNode item : answer.body().path("items")) {
                String id = item.path("id").asText("");
                String label = item.path("label").asText("").strip();
                if (REF_ID.matcher(id).matches() && !label.isEmpty()) {
                    cache.remember(peer.getApp(), item.path("type").asText(""), id, text(item, "code"), label, text(item, "state"), null);
                }
            }
            JsonNode next = answer.body().path("next_cursor");
            if (!next.isTextual() || !CURSOR.matcher(next.asText()).matches()) break;
            cursor = next.asText();
        }
        return types(actor);
    }

    /** The other app's references in the cache by type: how many, how many linked and proposed, and the suggested target. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> types(String actor) {
        SuitePeer peer = mine(actor);
        Map<String, Map<String, Object>> byType = new TreeMap<>();
        for (SuiteLink link : links.findByAppOrderByLabelAsc(peer.getApp())) {
            Map<String, Object> row = byType.computeIfAbsent(link.getRefType(), type -> {
                Map<String, Object> fresh = new LinkedHashMap<>();
                fresh.put("type", type);
                fresh.put("count", 0);
                fresh.put("linked", 0);
                fresh.put("proposed", 0);
                fresh.put("suggested", suggested(type).name());
                return fresh;
            });
            row.merge("count", 1, (a, b) -> (Integer) a + (Integer) b);
            if (link.getLocalId() != null) row.merge("linked", 1, (a, b) -> (Integer) a + (Integer) b);
            else if (items.existsByKindAndEntityId(KIND, link.getId())) row.merge("proposed", 1, (a, b) -> (Integer) a + (Integer) b);
        }
        return new ArrayList<>(byType.values());
    }

    static Target suggested(String type) {
        if (PROJECT_TYPES.contains(type)) return Target.PROJECT;
        if (PERSON_TYPES.contains(type)) return Target.PERSON;
        return Target.REFERENCE;
    }

    /**
     * A case of "Complete the data" for each reference of the types chosen as projects or people that is neither linked
     * nor proposed yet, with the match by name when there is just one. Types left out, or chosen as references, stay
     * references.
     */
    @Transactional
    public Map<String, Object> propose(String actor, Map<String, String> choices) {
        SuitePeer peer = mine(actor);
        Map<String, Target> wanted = new HashMap<>();
        for (Map.Entry<String, String> choice : (choices == null ? Map.<String, String>of() : choices).entrySet()) {
            try {
                wanted.put(choice.getKey(), Target.valueOf(String.valueOf(choice.getValue())));
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Each type becomes PROJECT, PERSON or REFERENCE");
            }
        }
        wanted.values().removeIf(target -> target == Target.REFERENCE);
        if (wanted.isEmpty()) throw new BadRequestException("Choose at least one type to propose as projects or people");
        Map<Target, Map<String, List<String>>> byName = Map.of(Target.PROJECT, byName(projectChoices(actor), false),
                Target.PERSON, byName(personChoices(actor), true));
        int proposals = 0, matched = 0;
        for (SuiteLink link : links.findByAppOrderByLabelAsc(peer.getApp())) {
            Target target = wanted.get(link.getRefType());
            if (target == null || link.getLocalId() != null || items.existsByKindAndEntityId(KIND, link.getId())) continue;
            List<String> candidates = byName.get(target).getOrDefault(normalize(link.getLabel()), List.of());
            String match = candidates.size() == 1 ? candidates.get(0) : null;
            DataReviewItem item = new DataReviewItem();
            item.setId("suite-" + link.getId());
            item.setKind(KIND);
            item.setEntityType(ENTITY);
            item.setEntityId(link.getId());
            item.setRelatedId(match);
            item.setDetails(link.getLabel());
            item.setSource("suite");
            item.setOwnerUserId(actor);
            item.setSuggestionJson("{\"target\":\"" + target.name() + "\"}");
            items.save(item);
            proposals++;
            if (match != null) matched++;
        }
        return Map.of("proposals", proposals, "matched", matched);
    }

    /** The projects and the people a reference can be linked to by the actor. */
    @Transactional(readOnly = true)
    public List<Choice> choices(String actor, Target target) {
        return target == Target.PROJECT ? projectChoices(actor) : target == Target.PERSON ? personChoices(actor) : List.of();
    }

    /** Links a proposed reference: to a project the actor changes, or to a person of the actor's projects. */
    @Transactional
    public void link(String actor, String linkId, Target target, String targetId) {
        if (targetId == null || targetId.isBlank()) throw new BadRequestException("targetId is required");
        SuiteLink link = links.findById(linkId).orElseThrow(() -> new BadRequestException("The reference is no longer here"));
        if (target == Target.PROJECT) access.require(actor, targetId, "PROJECT_WRITE");
        else if (target != Target.PERSON || personChoices(actor).stream().noneMatch(c -> c.id().equals(targetId))) {
            throw new BadRequestException("Choose one of the people of your projects");
        }
        link.link(target.name(), targetId, actor);
        links.save(link);
    }

    /** The references of the other app linked to a project. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> projectLinks(String actor, String projectId) {
        access.require(actor, projectId, "PROJECT_READ");
        List<Map<String, Object>> out = new ArrayList<>();
        for (SuiteLink link : links.findByLocalTypeAndLocalIdOrderByLabelAsc(Target.PROJECT.name(), projectId)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("app", link.getApp());
            row.put("type", link.getRefType());
            row.put("code", link.getCode());
            row.put("label", link.getLabel());
            row.put("state", link.getState());
            out.add(row);
        }
        return out;
    }

    private List<Choice> projectChoices(String actor) {
        return projects.findAllByMemberId(actor).stream()
                .filter(p -> !p.isArchived())
                .sorted(Comparator.comparing(Project::getName, String.CASE_INSENSITIVE_ORDER))
                .map(p -> new Choice(p.getId(), p.getName())).toList();
    }

    /** The actor and the people of the actor's projects: owners and members. */
    private List<Choice> personChoices(String actor) {
        Map<String, User> people = new LinkedHashMap<>();
        users.findById(actor).ifPresent(u -> people.put(u.getId(), u));
        for (Project project : projects.findAllByMemberId(actor)) {
            if (project.getOwner() != null) people.putIfAbsent(project.getOwner().getId(), project.getOwner());
            for (ProjectMember member : members.findByProjectId(project.getId())) {
                if (member.getUser() != null) people.putIfAbsent(member.getUser().getId(), member.getUser());
            }
        }
        return people.values().stream().filter(User::isActive)
                .map(u -> new Choice(u.getId(), u.getDisplayName() == null || u.getDisplayName().isBlank() ? u.getUsername() : u.getDisplayName()))
                .sorted(Comparator.comparing(Choice::name, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    /** Choices by normalized name; a person also by the words in reverse order, as AssociaGo writes "last first". */
    private static Map<String, List<String>> byName(List<Choice> choices, boolean reversed) {
        Map<String, List<String>> out = new HashMap<>();
        for (Choice choice : choices) {
            String key = normalize(choice.name());
            if (key.isEmpty()) continue;
            Set<String> keys = new LinkedHashSet<>(List.of(key));
            if (reversed) {
                List<String> words = new ArrayList<>(List.of(key.split(" ")));
                Collections.reverse(words);
                keys.add(String.join(" ", words));
            }
            for (String name : keys) out.computeIfAbsent(name, k -> new ArrayList<>()).add(choice.id());
        }
        return out;
    }

    /** The same normalization as AssociaGo: no accents, lower case, any run of other characters as one space. */
    static String normalize(String text) {
        if (text == null) return "";
        String plain = MARKS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("");
        return plain.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isTextual() && !value.asText().isBlank() ? value.asText() : null;
    }
}
