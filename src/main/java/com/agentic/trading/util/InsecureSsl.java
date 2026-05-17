package com.agentic.trading.util;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;

/**
 * Dev convenience: tolerate MITM / self-signed certs when scraping or fetching
 * RSS so a local dry-run on a corporate network with TLS inspection doesn't
 * lose all external HTTP. Production deployments behind a proper trust store
 * should not rely on this — use the JDK default factory there.
 */
public final class InsecureSsl {

    private InsecureSsl() {}

    private static volatile SSLSocketFactory cached;

    public static SSLSocketFactory factory() {
        SSLSocketFactory f = cached;
        if (f != null) return f;
        synchronized (InsecureSsl.class) {
            if (cached != null) return cached;
            try {
                TrustManager[] trustAll = new TrustManager[]{
                    new X509TrustManager() {
                        @Override public void checkClientTrusted(X509Certificate[] chain, String authType) {}
                        @Override public void checkServerTrusted(X509Certificate[] chain, String authType) {}
                        @Override public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                    }
                };
                SSLContext ctx = SSLContext.getInstance("TLS");
                ctx.init(null, trustAll, new SecureRandom());
                cached = ctx.getSocketFactory();
                return cached;
            } catch (Exception e) {
                throw new IllegalStateException("init insecure SSL", e);
            }
        }
    }
}
