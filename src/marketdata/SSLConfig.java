package marketdata;

import java.io.FileInputStream;
import java.security.KeyStore;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.SSLContext;

public class SSLConfig {

    private static final String KEYSTORE_PATH =
            "certificates/server.p12";

    private static final String TRUSTSTORE_PATH =
            "certificates/client-truststore.p12";

    public static SSLContext createServerContext()
            throws Exception {

        char[] password = getPassword("KEYSTORE_PASSWORD");

        KeyStore keyStore = KeyStore.getInstance("PKCS12");

        try (FileInputStream input =
                new FileInputStream(KEYSTORE_PATH)) {

            keyStore.load(input, password);
        }

        KeyManagerFactory kmf =
                KeyManagerFactory.getInstance(
                        KeyManagerFactory.getDefaultAlgorithm());

        kmf.init(keyStore, password);

        SSLContext context =
                SSLContext.getInstance("TLSv1.3");

        context.init(kmf.getKeyManagers(), null, null);

        return context;
    }

    public static SSLContext createClientContext()
            throws Exception {

        char[] password = getPassword("TRUSTSTORE_PASSWORD");

        KeyStore trustStore = KeyStore.getInstance("PKCS12");

        try (FileInputStream input =
                new FileInputStream(TRUSTSTORE_PATH)) {

            trustStore.load(input, password);
        }

        TrustManagerFactory tmf =
                TrustManagerFactory.getInstance(
                        TrustManagerFactory.getDefaultAlgorithm());

        tmf.init(trustStore);

        SSLContext context =
                SSLContext.getInstance("TLSv1.3");

        context.init(null, tmf.getTrustManagers(), null);

        return context;
    }

    private static char[] getPassword(String variable) {

        String password = System.getenv(variable);

        if (password == null || password.isEmpty()) {
            throw new IllegalStateException(
                    "Missing environment variable: " + variable);
        }

        return password.toCharArray();
    }
}