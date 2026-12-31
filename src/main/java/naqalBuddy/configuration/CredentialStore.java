package naqalBuddy.configuration;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/** Read the generic password for this exact local server. No secrets in process arguments. */
public final class CredentialStore {
    private CredentialStore() {}

    private static String account;
    private static String cached;
    public static synchronized void clear() {
        account = null;
        cached = null;
    }

    public static synchronized void authorize(HttpRequest.Builder request, URI endpoint) throws IOException, InterruptedException {
        LocalEndpointPolicy.validate(endpoint.toString());
        if (!System.getProperty("os.name").startsWith("Mac")) return;
        if (Thread.interrupted()) throw new InterruptedException();
        if (endpoint.getAuthority().equals(account) && cached != null) {
            request.header("Authorization", "Bearer " + cached);
            return;
        }
        Process lookup = new ProcessBuilder("/usr/bin/security", "find-generic-password",
                "-s", "com.naqal.desktop.router", "-a", endpoint.getAuthority(), "-w")
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try {
            if (!lookup.waitFor(45, TimeUnit.SECONDS)) throw new IOException("Keychain timed out.");
            if (lookup.exitValue() == 44) return; // errSecItemNotFound
            if (lookup.exitValue() != 0) throw new IOException("Check macOS Keychain access.");
            String key = new String(lookup.getInputStream().readNBytes(8192), StandardCharsets.UTF_8).strip();
            if (!key.isBlank()) {
                request.header("Authorization", "Bearer " + key);
                account = endpoint.getAuthority();
                cached = key;
            }
        } finally {
            lookup.destroy();
            lookup.getInputStream().close();
        }
    }
}
