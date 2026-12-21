package com.lorenzodm.librepm.service.webhook;

import javax.net.ssl.SNIHostName;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * One HTTP/1.1 POST to the address {@link WebhookTargets#check} approved, not to whatever the host name resolves to a
 * moment later: the connection goes to that address, while TLS still checks the certificate against the host name
 * (SNI and endpoint identification). Only the status code of the answer is read, and it must arrive within
 * {@code read} of the request being sent, however slowly the receiver drips it.
 */
final class PinnedPost {

    private static final int STATUS_LINE_MAX = 8192;

    private PinnedPost() {}

    static int send(URI target, InetAddress address, Map<String, String> headers, byte[] body, Duration connect, Duration read)
            throws IOException {
        boolean https = "https".equalsIgnoreCase(target.getScheme());
        int port = target.getPort() > 0 ? target.getPort() : https ? 443 : 80;
        String host = target.getHost();
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(address, port), (int) connect.toMillis());
            socket.setSoTimeout((int) read.toMillis());
            if (https) socket = tls(socket, host, port);
            OutputStream out = socket.getOutputStream();
            out.write(head(target, host, port, https, headers, body.length).getBytes(StandardCharsets.US_ASCII));
            out.write(body);
            out.flush();
            return status(new BufferedInputStream(socket.getInputStream()), System.nanoTime() + read.toNanos());
        } finally {
            socket.close();
        }
    }

    private static Socket tls(Socket plain, String host, int port) throws IOException {
        SSLContext context;
        try {
            context = SSLContext.getDefault();
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
        String name = host.startsWith("[") ? host.substring(1, host.length() - 1) : host;
        // "hooks.example.org." is the same name written as fully qualified; certificates and SNI carry it without the dot.
        if (name.endsWith(".")) name = name.substring(0, name.length() - 1);
        SSLSocket socket = (SSLSocket) context.getSocketFactory().createSocket(plain, name, port, true);
        SSLParameters parameters = socket.getSSLParameters();
        parameters.setEndpointIdentificationAlgorithm("HTTPS");
        if (!literal(name)) parameters.setServerNames(List.of(new SNIHostName(name)));
        socket.setSSLParameters(parameters);
        socket.startHandshake();
        return socket;
    }

    static String head(URI target, String host, int port, boolean https, Map<String, String> headers, int length) {
        String path = target.getRawPath() == null || target.getRawPath().isEmpty() ? "/" : target.getRawPath();
        if (target.getRawQuery() != null) path += "?" + target.getRawQuery();
        boolean defaultPort = port == (https ? 443 : 80);
        StringBuilder head = new StringBuilder("POST ").append(path).append(" HTTP/1.1\r\n")
                .append("Host: ").append(host).append(defaultPort ? "" : ":" + port).append("\r\n");
        for (Map.Entry<String, String> header : headers.entrySet()) {
            String value = header.getValue();
            if (value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0) throw new IllegalArgumentException("Header " + header.getKey() + " spans lines");
            head.append(header.getKey()).append(": ").append(value).append("\r\n");
        }
        return head.append("Content-Length: ").append(length).append("\r\nConnection: close\r\n\r\n").toString();
    }

    /** The status of the answer's first line, {@code HTTP/1.x NNN reason}. */
    static int status(InputStream in) throws IOException {
        return status(in, Long.MAX_VALUE);
    }

    static int status(InputStream in, long deadlineNanos) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        for (int b = in.read(); b != '\n'; b = in.read()) {
            if (b < 0 || line.size() >= STATUS_LINE_MAX) throw new IOException("No status line in the answer");
            if (deadlineNanos != Long.MAX_VALUE && System.nanoTime() - deadlineNanos > 0) throw new IOException("The answer is too slow");
            line.write(b);
        }
        String[] parts = line.toString(StandardCharsets.US_ASCII).strip().split(" ", 3);
        if (parts.length < 2 || !parts[0].startsWith("HTTP/1.") || !parts[1].matches("\\d{3}")) throw new IOException("Not an HTTP answer");
        return Integer.parseInt(parts[1]);
    }

    private static boolean literal(String host) {
        return host.indexOf(':') >= 0 || host.matches("[0-9.]+");
    }
}
