package com.lorenzodm.librepm.service.suite.lan;

import com.lorenzodm.librepm.service.suite.SuiteException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.*;
import java.util.*;

/**
 * The addresses the suite accepts on the local network: private ranges only (10/8, 172.16/12, 192.168/16, 169.254/16,
 * fc00::/7, fe80::/10), never public ones nor 100.64/10. A {@code .local} name is resolved at every connection and every
 * address it gives must be private. The tests of the channel also accept this computer's loopback
 * ({@code librepm.suite.lan.loopback-for-tests}), which is never set in use.
 */
@Component
public class LanAddresses {

    public static final String SUITE_PATH = "/api/suite/v1";

    /** How a host name becomes addresses; the tests replace it. */
    public interface Resolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    private final boolean loopback;
    private final Resolver resolver;

    @Autowired
    public LanAddresses(@Value("${librepm.suite.lan.loopback-for-tests:false}") boolean loopback) {
        this(loopback, InetAddress::getAllByName);
    }

    LanAddresses(boolean loopback, Resolver resolver) {
        this.loopback = loopback;
        this.resolver = resolver;
    }

    public boolean allowed(InetAddress address) {
        return isPrivate(address) || (loopback && address.isLoopbackAddress());
    }

    public static boolean isPrivate(InetAddress address) {
        byte[] b = address.getAddress();
        if (address instanceof Inet4Address) {
            int first = b[0] & 0xff, second = b[1] & 0xff;
            return first == 10 || (first == 172 && second >= 16 && second <= 31) || (first == 192 && second == 168)
                    || (first == 169 && second == 254);
        }
        if (address instanceof Inet6Address) {
            int first = b[0] & 0xff, second = b[1] & 0xff;
            return (first & 0xfe) == 0xfc || (first == 0xfe && (second & 0xc0) == 0x80);
        }
        return false;
    }

    /**
     * The other app's address on the local network, {@code https://<host>:<port>/api/suite/v1}, checked now; 400
     * {@code SUITE_ADDRESS} otherwise. Returned without a trailing slash.
     */
    public String requireLan(String url) {
        URI uri;
        try {
            uri = new URI(url == null ? "" : url.strip());
        } catch (URISyntaxException e) {
            throw refused();
        }
        String path = uri.getPath() == null ? "" : uri.getPath().replaceAll("/+$", "");
        if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getPort() < 1 || uri.getRawUserInfo() != null
                || uri.getRawQuery() != null || uri.getRawFragment() != null || !SUITE_PATH.equals(path)) {
            throw refused();
        }
        resolve(uri.getHost());
        return "https://" + uri.getRawAuthority() + SUITE_PATH;
    }

    /** The addresses of a host the suite may reach: a private literal, or a {@code .local} name whose addresses are all private. */
    public List<InetAddress> resolve(String host) {
        String bare = host.startsWith("[") && host.endsWith("]") ? host.substring(1, host.length() - 1) : host;
        boolean literal = bare.contains(":") || bare.matches("^[0-9.]+$");
        if (!literal && !bare.toLowerCase(Locale.ROOT).endsWith(".local")) throw refused();
        try {
            List<InetAddress> addresses = List.of(resolver.resolve(bare));
            if (addresses.isEmpty() || !addresses.stream().allMatch(this::allowed)) throw refused();
            return addresses;
        } catch (UnknownHostException e) {
            throw new SuiteException(400, "SUITE_ADDRESS", "The name does not resolve on this network");
        }
    }

    /** The private addresses of this computer's network interfaces that are up, to listen on. */
    public List<String> candidates() {
        List<String> out = new ArrayList<>();
        try {
            for (NetworkInterface face : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!face.isUp() || face.isLoopback()) continue;
                for (InetAddress address : Collections.list(face.getInetAddresses())) {
                    if (isPrivate(address)) out.add(literal(address));
                }
            }
        } catch (SocketException e) {
            return List.of();
        }
        Collections.sort(out);
        // First whatever the others are: sorted as text it would come after 10.x.
        if (loopback) out.add(0, "127.0.0.1");
        return out;
    }

    /** The text of an address as written in a URL host, without the scope of a link-local IPv6 address. */
    public static String literal(InetAddress address) {
        String text = address.getHostAddress();
        int scope = text.indexOf('%');
        return scope < 0 ? text : text.substring(0, scope);
    }

    public static String host(String literal) {
        return literal.contains(":") ? "[" + literal + "]" : literal;
    }

    private static SuiteException refused() {
        return new SuiteException(400, "SUITE_ADDRESS", "The address must be https://<address on the local network>:<port>/api/suite/v1");
    }
}
