package com.lorenzodm.librepm.service.suite.lan;

import com.lorenzodm.librepm.service.suite.SuiteClient;
import com.lorenzodm.librepm.service.suite.SuiteException;
import org.apache.catalina.LifecycleState;
import org.apache.catalina.connector.Connector;
import org.apache.catalina.startup.Tomcat;
import org.apache.coyote.http11.Http11NioProtocol;
import org.apache.tomcat.util.net.SSLHostConfig;
import org.apache.tomcat.util.net.SSLHostConfigCertificate;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.security.KeyStore;

/**
 * The second connector of the embedded Tomcat, for the suite on the local network: HTTPS with TLS 1.3 only, on one
 * chosen address and port, started when the switch is turned on and removed when it is turned off. The loopback
 * connector of the app does not change.
 */
@Component
public class LanConnector {

    public static final String ALIAS = "suite";
    private Tomcat tomcat;
    private volatile Connector connector;
    private volatile InetAddress address;

    /**
     * Whether a request came through this connector: its local port and address, as another connector of the app may
     * use the same port number on another address (the app's own port is chosen at random on loopback).
     */
    public boolean receives(String localAddress, int localPort) {
        InetAddress bound = address;
        if (bound == null || localPort != localPort()) return false;
        try {
            return InetAddress.getByName(localAddress).equals(bound);
        } catch (UnknownHostException notAnAddress) {
            return true;
        }
    }

    synchronized void attach(Tomcat tomcat) {
        this.tomcat = tomcat;
    }

    /** The port the connector listens on, or -1 while it is off. */
    public int localPort() {
        Connector running = connector;
        return running == null ? -1 : running.getLocalPort();
    }

    synchronized void start(String address, int port, KeyStore keys, String password) {
        stop();
        if (tomcat == null) throw new SuiteException(409, "SUITE_LAN_UNAVAILABLE", "The local network needs the app's web server");
        Connector next = new Connector(Http11NioProtocol.class.getName());
        next.setPort(port);
        next.setScheme("https");
        next.setSecure(true);
        next.setProperty("address", address);
        next.setProperty("SSLEnabled", "true");
        next.setProperty("maxThreads", "8");
        next.setProperty("connectionTimeout", "10000");
        SSLHostConfig tls = new SSLHostConfig();
        tls.setProtocols(SuiteClient.TLS);
        SSLHostConfigCertificate certificate = new SSLHostConfigCertificate(tls, SSLHostConfigCertificate.Type.EC);
        certificate.setCertificateKeystore(keys);
        certificate.setCertificateKeystorePassword(password);
        certificate.setCertificateKeyAlias(ALIAS);
        tls.addCertificate(certificate);
        next.addSslHostConfig(tls);
        try {
            tomcat.getService().addConnector(next);
        } catch (RuntimeException e) {
            remove(next);
            throw notListening();
        }
        if (next.getState() != LifecycleState.STARTED || next.getLocalPort() < 1) {
            remove(next);
            throw notListening();
        }
        try {
            this.address = InetAddress.getByName(address);
        } catch (UnknownHostException e) {
            remove(next);
            throw notListening();
        }
        connector = next;
    }

    synchronized void stop() {
        Connector running = connector;
        connector = null;
        address = null;
        if (running != null) remove(running);
    }

    private void remove(Connector target) {
        try {
            target.stop();
        } catch (Exception ignored) {
            // Already stopped or never started: removing it is enough.
        }
        tomcat.getService().removeConnector(target);
        try {
            target.destroy();
        } catch (Exception ignored) {
            // Nothing left to release.
        }
    }

    private static SuiteException notListening() {
        return new SuiteException(409, "SUITE_LAN_PORT", "LibrePM cannot listen at that address and port: choose another");
    }
}
