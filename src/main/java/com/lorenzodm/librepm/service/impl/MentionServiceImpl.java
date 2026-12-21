package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.core.entity.Notification;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.service.MentionService;
import com.lorenzodm.librepm.service.NotificationService;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional
public class MentionServiceImpl implements MentionService {

    /**
     * An @ that starts a word: "anna@example.org" and "@anna@example.org" name nobody. Markdown emphasis around it still
     * names: "_@anna_", "__@anna__". Usernames are in any alphabet: "@łukasz", "@josé".
     */
    private static final Pattern MENTION = Pattern.compile(
            "(?<![\\p{L}\\p{N}\\p{M}@.])(?<![\\p{L}\\p{N}\\p{M}@.]_{1,2})@([\\p{L}\\p{N}\\p{M}._-]++)(?!@)");
    /** One text cannot warn the whole workspace at once. */
    private static final int MAX_MENTIONS = 20;

    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ProjectAccess access;

    public MentionServiceImpl(UserRepository userRepository, NotificationService notificationService, ProjectAccess access) {
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.access = access;
    }

    @Override
    public Set<String> extractMentions(String text) {
        Set<String> keys = new LinkedHashSet<>();
        for (String name : written(text)) keys.add(MentionService.key(name));
        return keys;
    }

    /** The usernames named in {@code text} as they were written (one Unicode form), at most {@link #MAX_MENTIONS}. */
    private static Set<String> written(String text) {
        Set<String> names = new LinkedHashSet<>();
        if (text == null || text.isBlank()) return names;
        Matcher matcher = MENTION.matcher(text);
        while (matcher.find() && names.size() < MAX_MENTIONS) {
            // A mention at the end of a sentence ("@anna.") or in emphasis ("_@anna_") does not take what follows.
            String name = matcher.group(1).replaceAll("[._-]+$", "");
            if (!name.isEmpty()) names.add(Normalizer.normalize(name, Normalizer.Form.NFC));
        }
        return names;
    }

    @Override
    public void notifyMentioned(String text, String previousText, String authorId, String projectId, String refType,
                                String refId, String subject, Predicate<String> reads) {
        Set<String> before = extractMentions(previousText);
        Set<String> named = new LinkedHashSet<>();
        for (String name : written(text)) if (!before.contains(MentionService.key(name))) named.add(name);
        if (named.isEmpty()) return;
        User author = userRepository.findById(authorId).orElse(null);
        if (author == null) return;
        // Names are matched among the project's readers, in Java: the database's case folding may know only ASCII.
        Map<String, List<User>> readers = new HashMap<>();
        access.readers(projectId).forEach(user ->
                readers.computeIfAbsent(MentionService.key(user.getUsername()), key -> new ArrayList<>()).add(user));
        Set<String> warned = new HashSet<>();
        for (String name : named) {
            for (User user : named(name, readers.getOrDefault(MentionService.key(name), List.of()))) {
                if (!user.getId().equals(authorId) && user.isActive() && reads.test(user.getId()) && warned.add(user.getId())) {
                    notificationService.create(user, author, Notification.NotificationType.MENTION,
                            "@" + author.getUsername() + " mentioned you in \"" + subject + "\"", refType, refId, projectId, subject);
                }
            }
        }
    }

    /**
     * Who a written name names among the readers sharing its key: the one whose username is written exactly, or, when
     * none is, every one of them, as each could be the person meant.
     */
    private static List<User> named(String name, List<User> sharingKey) {
        if (sharingKey.size() < 2) return sharingKey;
        List<User> exact = sharingKey.stream()
                .filter(user -> Normalizer.normalize(user.getUsername(), Normalizer.Form.NFC).equals(name)).toList();
        return exact.isEmpty() ? sharingKey : exact;
    }
}
