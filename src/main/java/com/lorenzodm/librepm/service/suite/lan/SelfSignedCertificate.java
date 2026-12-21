package com.lorenzodm.librepm.service.suite.lan;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.ECGenParameterSpec;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;

/**
 * The certificate of this installation on the local network: an EC P-256 key and a self-signed X.509 v3 certificate,
 * written in DER with the JDK alone (no CA, no host name: the other app pins its SHA-256 fingerprint).
 */
public final class SelfSignedCertificate {

    public static final Duration VALIDITY = Duration.ofDays(5 * 365 + 1);
    private static final String ECDSA_SHA256 = "1.2.840.10045.4.3.2";
    private static final String COMMON_NAME = "2.5.4.3";
    private static final String BASIC_CONSTRAINTS = "2.5.29.19";
    private static final String KEY_USAGE = "2.5.29.15";
    private static final DateTimeFormatter UTC_TIME = DateTimeFormatter.ofPattern("yyMMddHHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter GENERALIZED_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss'Z'").withZone(ZoneOffset.UTC);

    public record Issued(PrivateKey key, X509Certificate certificate) {}

    private SelfSignedCertificate() {}

    /** A new key and its certificate for {@code commonName}, valid from a minute ago for five years. */
    public static Issued issue(String commonName, Instant now) {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"), new SecureRandom());
            KeyPair pair = generator.generateKeyPair();
            byte[] serial = new byte[16];
            new SecureRandom().nextBytes(serial);
            serial[0] &= 0x7f;
            byte[] algorithm = sequence(oid(ECDSA_SHA256));
            byte[] name = sequence(set(sequence(oid(COMMON_NAME), tlv(0x0c, commonName.getBytes(StandardCharsets.UTF_8)))));
            Instant from = now.minusSeconds(60);
            byte[] validity = sequence(time(from), time(from.plus(VALIDITY)));
            byte[] extensions = tlv(0xa3, sequence(
                    sequence(oid(BASIC_CONSTRAINTS), tlv(0x01, new byte[]{(byte) 0xff}), tlv(0x04, sequence())),
                    sequence(oid(KEY_USAGE), tlv(0x01, new byte[]{(byte) 0xff}), tlv(0x04, tlv(0x03, new byte[]{0x07, (byte) 0x80})))));
            byte[] tbs = sequence(tlv(0xa0, tlv(0x02, new byte[]{2})), tlv(0x02, new BigInteger(1, serial).toByteArray()), algorithm,
                    name, validity, name, pair.getPublic().getEncoded(), extensions);
            Signature signer = Signature.getInstance("SHA256withECDSA");
            signer.initSign(pair.getPrivate());
            signer.update(tbs);
            byte[] signature = signer.sign();
            byte[] bits = new byte[signature.length + 1];
            System.arraycopy(signature, 0, bits, 1, signature.length);
            byte[] der = sequence(tbs, algorithm, tlv(0x03, bits));
            X509Certificate certificate = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(der));
            certificate.verify(pair.getPublic());
            return new Issued(pair.getPrivate(), certificate);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("The certificate could not be made", e);
        }
    }

    /** SHA-256 of the certificate's DER, 64 upper-case hexadecimal characters. */
    public static String fingerprint(java.security.cert.Certificate certificate) {
        try {
            return HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(certificate.getEncoded()));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The fingerprint as people compare it: groups of four. */
    public static String grouped(String fingerprint) {
        return fingerprint == null ? null : fingerprint.toUpperCase(Locale.ROOT).replaceAll("(.{4})(?!$)", "$1 ");
    }

    private static byte[] time(Instant instant) {
        boolean utc = instant.atZone(ZoneOffset.UTC).getYear() < 2050;
        return tlv(utc ? 0x17 : 0x18, (utc ? UTC_TIME : GENERALIZED_TIME).format(instant).getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] oid(String dotted) {
        String[] parts = dotted.split("\\.");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(Integer.parseInt(parts[0]) * 40 + Integer.parseInt(parts[1]));
        for (int i = 2; i < parts.length; i++) {
            long value = Long.parseLong(parts[i]);
            byte[] chunk = new byte[10];
            int n = 0;
            do {
                chunk[n++] = (byte) (value & 0x7f);
                value >>= 7;
            } while (value > 0);
            for (int j = n - 1; j >= 0; j--) out.write(chunk[j] | (j > 0 ? 0x80 : 0));
        }
        return tlv(0x06, out.toByteArray());
    }

    private static byte[] sequence(byte[]... items) {
        return tlv(0x30, concat(items));
    }

    private static byte[] set(byte[]... items) {
        return tlv(0x31, concat(items));
    }

    private static byte[] concat(byte[]... items) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] item : items) out.writeBytes(item);
        return out.toByteArray();
    }

    private static byte[] tlv(int tag, byte[] value) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(tag);
        int length = value.length;
        if (length < 0x80) {
            out.write(length);
        } else {
            byte[] digits = BigInteger.valueOf(length).toByteArray();
            int start = digits[0] == 0 ? 1 : 0;
            out.write(0x80 | (digits.length - start));
            out.write(digits, start, digits.length - start);
        }
        out.writeBytes(value);
        return out.toByteArray();
    }
}
