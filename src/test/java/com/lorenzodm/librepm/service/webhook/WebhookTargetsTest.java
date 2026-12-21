package com.lorenzodm.librepm.service.webhook;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;

/** Where a webhook may go: public addresses over https only, internal ones only when the destination allows them. */
class WebhookTargetsTest {

    @Test
    void anAddressIsHttpOrHttpsWithAHostAndNothingHidden() {
        assertEquals("https://hooks.example.org/in", WebhookTargets.parse("  https://hooks.example.org/in ").toString());
        for (String bad : new String[]{null, "", "ftp://example.org/x", "file:///etc/passwd", "https:///nohost",
                "https://user:pass@example.org/x", "https://example.org/x#part", "not a url", "https://example.org/" + "a".repeat(500)}) {
            assertThrows(BadRequestException.class, () -> WebhookTargets.parse(bad), String.valueOf(bad));
        }
    }

    @Test
    void internalAddressesAreRecognised() throws Exception {
        for (String inside : new String[]{"127.0.0.1", "10.1.2.3", "172.16.0.9", "192.168.1.20", "169.254.1.1", "100.64.0.1",
                "100.127.255.254", "::1", "fe80::1", "fd12:3456::1"}) {
            assertTrue(WebhookTargets.internal(InetAddress.getByName(inside)), inside);
        }
        for (String outside : new String[]{"93.184.216.34", "100.128.0.1", "8.8.8.8", "2001:4860:4860::8888"}) {
            assertFalse(WebhookTargets.internal(InetAddress.getByName(outside)), outside);
        }
    }

    @Test
    void theNetworkRulesFollowTheDestinationsChoice() {
        URI loopback = URI.create("http://127.0.0.1:9000/hook");
        BadRequestException refused = assertThrows(BadRequestException.class, () -> WebhookTargets.check(loopback, false));
        assertTrue(refused.getMessage().contains("private network"));
        assertDoesNotThrow(() -> WebhookTargets.check(loopback, true));
        assertDoesNotThrow(() -> WebhookTargets.check(URI.create("http://192.168.1.20/hook"), true));

        assertThrows(BadRequestException.class, () -> WebhookTargets.check(URI.create("http://93.184.216.34/hook"), false));
        assertThrows(BadRequestException.class, () -> WebhookTargets.check(URI.create("http://93.184.216.34/hook"), true));
        assertDoesNotThrow(() -> WebhookTargets.check(URI.create("https://93.184.216.34/hook"), false));

        assertThrows(BadRequestException.class, () -> WebhookTargets.check(URI.create("https://224.0.0.1/hook"), true));
        assertThrows(BadRequestException.class, () -> WebhookTargets.check(URI.create("https://0.0.0.0/hook"), true));
        assertThrows(BadRequestException.class, () -> WebhookTargets.check(URI.create("https://[::]/hook"), true));
    }
}
