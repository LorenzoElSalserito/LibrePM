package com.lorenzodm.librepm.service.webhook;

import com.lorenzodm.librepm.service.suite.lan.SelfSignedCertificate;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import org.junit.jupiter.api.Test;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Host names written as fully qualified, and receivers that answer one byte at a time. */
class PinnedPostLimitsTest {

    @Test
    void aHostNameEndingWithADotIsTheSameNameForTheCertificate() throws Exception {
        SelfSignedCertificate.Issued identity = SelfSignedCertificate.issue("hooks.example.org", Instant.now());
        SSLContext previous = SSLContext.getDefault();
        SSLContext.setDefault(trusting(identity.certificate()));
        HttpsServer server = https(identity);
        try {
            URI target = URI.create("https://hooks.example.org.:" + server.getAddress().getPort() + "/in");
            assertThat(PinnedPost.send(target, InetAddress.getLoopbackAddress(), Map.of(), new byte[0],
                    Duration.ofSeconds(5), Duration.ofSeconds(5))).isEqualTo(204);
        } finally {
            SSLContext.setDefault(previous);
            server.stop(0);
        }
    }

    @Test
    void aReceiverThatDripsItsAnswerIsCutOffAfterTheReadTime() throws Exception {
        try (ServerSocket listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            Thread dripper = new Thread(() -> {
                try (Socket client = listener.accept()) {
                    OutputStream out = client.getOutputStream();
                    // Each byte comes well within the per-read timeout, but the line never ends in time.
                    for (byte b : "HTTP/1.1 204 No Content and then some more words\r\n".getBytes(StandardCharsets.US_ASCII)) {
                        out.write(b);
                        out.flush();
                        Thread.sleep(200);
                    }
                } catch (IOException | InterruptedException ignored) {
                    // The client gave up: that is the point.
                }
            });
            dripper.setDaemon(true);
            dripper.start();

            URI target = URI.create("http://hooks.example.org:" + listener.getLocalPort() + "/in");
            long started = System.nanoTime();
            assertThatThrownBy(() -> PinnedPost.send(target, InetAddress.getLoopbackAddress(), Map.of(), new byte[0],
                    Duration.ofSeconds(5), Duration.ofSeconds(1)))
                    .isInstanceOf(IOException.class)
                    .hasMessageContaining("too slow");
            assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(5));
        }
    }

    private static HttpsServer https(SelfSignedCertificate.Issued identity) throws Exception {
        KeyStore keys = KeyStore.getInstance("PKCS12");
        keys.load(null, null);
        keys.setKeyEntry("server", identity.key(), new char[0], new Certificate[]{identity.certificate()});
        KeyManagerFactory managers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        managers.init(keys, new char[0]);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(managers.getKeyManagers(), null, null);
        HttpsServer server = HttpsServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(context));
        server.createContext("/", exchange -> {
            exchange.getRequestBody().readAllBytes();
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        return server;
    }

    private static SSLContext trusting(Certificate... certificates) throws Exception {
        KeyStore trusted = KeyStore.getInstance("PKCS12");
        trusted.load(null, null);
        for (int i = 0; i < certificates.length; i++) trusted.setCertificateEntry("trusted-" + i, certificates[i]);
        TrustManagerFactory managers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        managers.init(trusted);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, managers.getTrustManagers(), null);
        return context;
    }
}
