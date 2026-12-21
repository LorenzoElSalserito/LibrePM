package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.core.entity.Notification;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.service.impl.MentionServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * How a written @name becomes the people it names: full case folding and one Unicode form, Markdown emphasis around
 * the mention, an e-mail address after it, and usernames that fold to the same key.
 */
class MentionFoldingTest {

    private final UserRepository users = mock(UserRepository.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private final ProjectAccess access = mock(ProjectAccess.class);
    private final MentionServiceImpl mentions = new MentionServiceImpl(users, notifications, access);

    @Test
    void keysFoldCaseFullyAndInOneUnicodeForm() {
        assertEquals(MentionService.key("strasse"), MentionService.key("STRAßE"));
        assertEquals(MentionService.key("straße"), MentionService.key("STRASSE"));
        assertEquals(MentionService.key("i̇stanbul"), MentionService.key("İstanbul"));
        assertEquals(MentionService.key("josé"), MentionService.key("JOSÉ"));
        assertEquals(MentionService.key("łukasz"), MentionService.key("ŁUKASZ"));
    }

    @Test
    void emphasisNamesAndAnAddressAfterTheNameDoesNot() {
        assertEquals(Set.of(MentionService.key("anna")), mentions.extractMentions("Grazie _@anna_!"));
        assertEquals(Set.of(MentionService.key("anna")), mentions.extractMentions("**__@anna__** lo sa"));
        assertEquals(Set.of(), mentions.extractMentions("scrivi a @anna@example.org"));
        assertEquals(Set.of(), mentions.extractMentions("scrivi a anna@example.org"));
        assertEquals(Set.of(), mentions.extractMentions("snake_@anna"));
        assertEquals(Set.of(MentionService.key("bruno")), mentions.extractMentions("@anna@example.org e @bruno."));
    }

    @Test
    void namesSharingAKeyWarnTheOneWrittenExactlyOrAllOfThem() {
        User author = user("author", "autore");
        User lower = user("lower", "łukasz");
        User upper = user("upper", "Łukasz");
        when(users.findById("author")).thenReturn(Optional.of(author));
        when(access.readers("p")).thenReturn(List.of(author, lower, upper));

        mentions.notifyMentioned("ciao @Łukasz", null, "author", "p", "NOTE", "n1", "Verbale", id -> true);
        verify(notifications, times(1)).create(eq(upper), eq(author), eq(Notification.NotificationType.MENTION),
                anyString(), eq("NOTE"), eq("n1"), eq("p"), eq("Verbale"));
        verify(notifications, never()).create(eq(lower), any(), any(), anyString(), anyString(), anyString(), anyString(), anyString());

        mentions.notifyMentioned("ciao @ŁUKASZ", null, "author", "p", "NOTE", "n2", "Verbale", id -> true);
        verify(notifications).create(eq(lower), eq(author), eq(Notification.NotificationType.MENTION),
                anyString(), eq("NOTE"), eq("n2"), eq("p"), eq("Verbale"));
        verify(notifications).create(eq(upper), eq(author), eq(Notification.NotificationType.MENTION),
                anyString(), eq("NOTE"), eq("n2"), eq("p"), eq("Verbale"));
    }

    @Test
    void anEditWarnsOnlyWhoIsNewlyNamedWhateverTheCase() {
        User author = user("author", "autore");
        User anna = user("anna", "Anna");
        when(users.findById("author")).thenReturn(Optional.of(author));
        when(access.readers("p")).thenReturn(List.of(author, anna));

        mentions.notifyMentioned("@ANNA vedi qui", "@anna vedi", "author", "p", "NOTE", "n", "Verbale", id -> true);
        verify(notifications, never()).create(any(), any(), any(), anyString(), anyString(), anyString(), anyString(), anyString());
    }

    private static User user(String id, String username) {
        User user = new User(username, username + "@example.org", "hash");
        user.setId(id);
        return user;
    }
}
