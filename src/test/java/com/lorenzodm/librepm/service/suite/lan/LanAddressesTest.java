package com.lorenzodm.librepm.service.suite.lan;

import com.lorenzodm.librepm.service.suite.SuiteException;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The addresses the suite accepts on the local network, and the certificate of the installation. */
class LanAddressesTest {

    /** A resolver that answers from a table, as a local network would. */
    static LanAddresses with(Map<String, String> names) {
        return new LanAddresses(false, host -> {
            String address = names.getOrDefault(host, host.matches("^[0-9.:a-fA-F]+$") ? host : null);
            if (address == null) throw new UnknownHostException(host);
            return new InetAddress[]{InetAddress.getByName(address)};
        });
    }

    @Test
    void onlyPrivateRangesAreOnTheLocalNetwork() throws Exception {
        for (String inside : new String[]{"10.0.0.1", "10.255.255.255", "172.16.0.1", "172.31.255.254", "192.168.1.20",
                "169.254.10.1", "fc00::1", "fd12:3456::1", "fe80::1"}) {
            assertTrue(LanAddresses.isPrivate(InetAddress.getByName(inside)), inside);
        }
        for (String outside : new String[]{"8.8.8.8", "172.15.0.1", "172.32.0.1", "192.169.0.1", "100.64.0.1", "100.127.255.254",
                "127.0.0.1", "::1", "2001:db8::1", "0.0.0.0"}) {
            assertFalse(LanAddresses.isPrivate(InetAddress.getByName(outside)), outside);
        }
    }

    @Test
    void theAddressOfTheOtherAppIsHttpsToAPrivateHostAndTheSuitePath() {
        LanAddresses lan = with(Map.of("circolo.local", "192.168.1.30"));
        assertEquals("https://192.168.1.30:47811/api/suite/v1", lan.requireLan("https://192.168.1.30:47811/api/suite/v1/"));
        assertEquals("https://circolo.local:47811/api/suite/v1", lan.requireLan(" https://circolo.local:47811/api/suite/v1 "));
        assertEquals("https://[fd12::5]:47811/api/suite/v1", lan.requireLan("https://[fd12::5]:47811/api/suite/v1"));
        for (String refused : new String[]{"http://192.168.1.30:47811/api/suite/v1", "https://8.8.8.8:47811/api/suite/v1",
                "https://100.64.0.7:47811/api/suite/v1", "https://192.168.1.30/api/suite/v1", "https://192.168.1.30:47811/api/other",
                "https://u:p@192.168.1.30:47811/api/suite/v1", "https://192.168.1.30:47811/api/suite/v1?x=1",
                "https://circolo.example.org:47811/api/suite/v1", "https://127.0.0.1:47811/api/suite/v1", "", "not a url"}) {
            SuiteException e = assertThrows(SuiteException.class, () -> lan.requireLan(refused), refused);
            assertEquals("SUITE_ADDRESS", e.code(), refused);
            assertEquals(400, e.status(), refused);
        }
    }

    @Test
    void aLocalNameIsResolvedAtEveryConnectionAndMustStayPrivate() {
        Map<String, String> names = new java.util.HashMap<>(Map.of("circolo.local", "192.168.1.30"));
        LanAddresses lan = with(names);
        assertEquals("192.168.1.30", LanAddresses.literal(lan.resolve("circolo.local").get(0)));
        names.put("circolo.local", "8.8.8.8");
        assertEquals("SUITE_ADDRESS", assertThrows(SuiteException.class, () -> lan.resolve("circolo.local")).code());
        assertEquals("SUITE_ADDRESS", assertThrows(SuiteException.class, () -> lan.resolve("sparito.local")).code());
    }

    @Test
    void loopbackIsAcceptedOnlyByTheTestsOfTheChannel() throws Exception {
        assertFalse(with(Map.of()).allowed(InetAddress.getByName("127.0.0.1")));
        LanAddresses tests = new LanAddresses(true, InetAddress::getAllByName);
        assertTrue(tests.allowed(InetAddress.getByName("127.0.0.1")));
        assertEquals("127.0.0.1", tests.candidates().get(0));
        assertFalse(tests.allowed(InetAddress.getByName("8.8.8.8")));
    }

    @Test
    void theCertificateIsAnEcP256SelfSignedForFiveYearsWithAStableFingerprint() throws Exception {
        Instant now = Instant.parse("2026-12-19T10:00:00Z");
        SelfSignedCertificate.Issued issued = SelfSignedCertificate.issue("librepm-0b6d", now);
        X509Certificate certificate = issued.certificate();
        certificate.checkValidity(java.util.Date.from(now));
        certificate.verify(certificate.getPublicKey());
        assertEquals("EC", certificate.getPublicKey().getAlgorithm());
        assertEquals("SHA256withECDSA", certificate.getSigAlgName());
        assertEquals(3, certificate.getVersion());
        assertEquals("CN=librepm-0b6d", certificate.getSubjectX500Principal().getName());
        assertEquals(certificate.getSubjectX500Principal(), certificate.getIssuerX500Principal());
        assertEquals(-1, certificate.getBasicConstraints());
        assertTrue(certificate.getKeyUsage()[0]);
        Duration validity = Duration.between(certificate.getNotBefore().toInstant(), certificate.getNotAfter().toInstant());
        assertTrue(validity.toDays() >= 5 * 365, validity.toString());
        assertTrue(certificate.getNotAfter().toInstant().isAfter(Instant.parse("2031-12-18T00:00:00Z")));
        assertTrue(certificate.getPublicKey().toString().contains("secp256r1") || certificate.getPublicKey().toString().contains("1.2.840.10045.3.1.7"),
                certificate.getPublicKey().toString());
        String fingerprint = SelfSignedCertificate.fingerprint(certificate);
        assertTrue(fingerprint.matches("^[0-9A-F]{64}$"), fingerprint);
        assertEquals(fingerprint, SelfSignedCertificate.fingerprint(certificate));
        assertNotEquals(fingerprint, SelfSignedCertificate.fingerprint(SelfSignedCertificate.issue("librepm-0b6d", now).certificate()));
        String grouped = SelfSignedCertificate.grouped(fingerprint);
        assertEquals(79, grouped.length());
        assertEquals(fingerprint, grouped.replace(" ", ""));
        assertTrue(grouped.matches("^([0-9A-F]{4} ){15}[0-9A-F]{4}$"), grouped);
    }
}
