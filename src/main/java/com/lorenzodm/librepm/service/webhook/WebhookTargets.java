package com.lorenzodm.librepm.service.webhook;

import com.lorenzodm.librepm.api.exception.BadRequestException;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;

/**
 * Where a webhook may go. Public addresses only over https. An address of this computer, of a private network, link
 * local or shared (100.64/10) is an internal address: accepted, over http or https, only when the destination allows
 * the private network. Multicast and unspecified addresses never. The name is resolved again before every delivery,
 * so a name that later points inside is refused then.
 */
public final class WebhookTargets {

    static final int URL_MAX_LENGTH = 500;

    private WebhookTargets() {}

    /** The address as stored, after the checks of {@link #check}. */
    public static URI parse(String url) {
        if (url == null || url.isBlank() || url.strip().length() > URL_MAX_LENGTH) throw new BadRequestException("Give an address of up to " + URL_MAX_LENGTH + " characters");
        URI uri;
        try {
            uri = new URI(url.strip());
        } catch (URISyntaxException e) {
            throw new BadRequestException("The address is not valid");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("https") && !scheme.equals("http")) throw new BadRequestException("The address must start with https://");
        if (uri.getHost() == null || uri.getHost().isBlank()) throw new BadRequestException("The address has no host");
        if (uri.getRawUserInfo() != null) throw new BadRequestException("The address must not carry a user name or password");
        if (uri.getRawFragment() != null) throw new BadRequestException("The address must not carry a fragment");
        return uri;
    }

    /**
     * Refuses an address the destination may not reach; resolves its host, so call it before every delivery too, and
     * send to the address it returns (one of those it checked) rather than resolving the host again.
     */
    public static InetAddress check(URI uri, boolean allowPrivateNetwork) {
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(uri.getHost());
        } catch (UnknownHostException e) {
            throw new BadRequestException("The host of the address is unknown");
        }
        boolean internal = false;
        for (InetAddress address : addresses) {
            if (address.isMulticastAddress() || address.isAnyLocalAddress()) throw new BadRequestException("The address cannot receive webhooks");
            internal |= internal(address);
        }
        if (internal && !allowPrivateNetwork) {
            throw new BadRequestException("The address is on this computer or a private network: allow the private network for this destination");
        }
        if (!internal && !"https".equalsIgnoreCase(uri.getScheme())) throw new BadRequestException("Public addresses need https://");
        return addresses[0];
    }

    static boolean internal(InetAddress address) {
        if (address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress()) return true;
        byte[] b = address.getAddress();
        if (address instanceof Inet4Address) return (b[0] & 0xff) == 100 && (b[1] & 0xc0) == 64; // 100.64.0.0/10
        if (address instanceof Inet6Address) return (b[0] & 0xfe) == 0xfc; // fc00::/7
        return false;
    }
}
