package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.ConflictException;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** How code names a task, and the secret store that keeps webhook secrets and tokens. */
class CodeReferencesTest {

    @Test
    void commitMessagesNameTasksByNumber() {
        assertEquals(List.of(12, 7, 3), List.copyOf(CodeReferences.numbers("Fix #12 and LP#7, see lp-3 and #12 again")));
        assertEquals(Set.of(), CodeReferences.numbers("issue abc#12, https://x.org/#4, &#38; nothing"));
        assertEquals(Set.of(42), CodeReferences.numbers("(#42)"));
        assertEquals(Set.of(7), CodeReferences.numbers("color #123abc, #7."), "a colour is not a task");
        assertEquals(Set.of(), CodeReferences.numbers(null));
        assertEquals(20, CodeReferences.numbers("#1 #2 #3 #4 #5 #6 #7 #8 #9 #10 #11 #12 #13 #14 #15 #16 #17 #18 #19 #20 #21 #22").size());
    }

    @Test
    void branchNamesAreMadeFromTheTaskAndReadBack() {
        assertEquals("lp-12-preparare-la-sala-grande", CodeReferences.branchName(12, "Preparare la sala grande!"));
        assertEquals("lp-5-ubersicht-citta", CodeReferences.branchName(5, "Übersicht Città"));
        assertEquals("lp-9", CodeReferences.branchName(9, "???"));
        String longName = CodeReferences.branchName(123, "Una descrizione molto lunga di un'attività che non finisce mai davvero");
        assertTrue(longName.length() <= 50, longName);
        assertFalse(longName.endsWith("-"), longName);
        assertTrue(longName.startsWith("lp-123-"), longName);
        assertEquals(12, CodeReferences.branchNumber("lp-12-preparare"));
        assertEquals(12, CodeReferences.branchNumber("feature/LP-12"));
        assertNull(CodeReferences.branchNumber("help-12-x"));
        assertNull(CodeReferences.branchNumber("main"));
    }

    @Test
    void secretsAreSealedUnderTheInstallationKeyOnly() {
        String key = Base64.getEncoder().encodeToString(new byte[32]);
        SecretStore store = new SecretStore(key);
        String sealed = store.seal("ghp_secret");
        assertTrue(sealed.startsWith("v1:"));
        assertFalse(sealed.contains("ghp_secret"));
        assertNotEquals(sealed, store.seal("ghp_secret"), "a fresh nonce each time");
        assertEquals("ghp_secret", store.open(sealed));

        byte[] other = new byte[32];
        other[0] = 1;
        assertNull(new SecretStore(Base64.getEncoder().encodeToString(other)).open(sealed), "another key opens nothing");
        assertNull(store.open("v1:" + sealed.substring(3, sealed.length() - 4) + "AAAA"), "tampered text opens nothing");

        SecretStore none = new SecretStore("");
        assertFalse(none.available());
        assertThrows(ConflictException.class, () -> none.seal("x"));
        assertNull(none.open(sealed));
        assertFalse(new SecretStore("too-short").available());
    }
}
