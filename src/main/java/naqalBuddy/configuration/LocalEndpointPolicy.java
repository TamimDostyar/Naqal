package naqalBuddy.configuration;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import com.fasterxml.jackson.databind.ObjectMapper;

/** The only transport for inference and router discovery. Never resolve an outside host. */
public final class LocalEndpointPolicy {
    public static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .proxy(HttpClient.Builder.NO_PROXY).followRedirects(HttpClient.Redirect.NEVER).build();
    public static final ObjectMapper JSON = new ObjectMapper();

    private LocalEndpointPolicy() {}

    public static URI validate(String value) {
        try {
            URI uri = URI.create(value);
            String host = uri.getHost();
            int port = uri.getPort();
            if ("http".equalsIgnoreCase(uri.getScheme()) && host != null
                    && uri.getRawUserInfo() == null && uri.getRawQuery() == null
                    && uri.getRawFragment() == null && port != 0 && port <= 65535
                    && !uri.getRawAuthority().endsWith(":")
                    && (host.equals("127.0.0.1") || host.equalsIgnoreCase("localhost") || host.equals("[::1]"))) {
                String address = host.equals("[::1]") ? "[::1]" : "127.0.0.1";
                return URI.create("http://" + address + (port < 0 ? "" : ":" + port) + uri.getRawPath());
            }
        } catch (IllegalArgumentException | NullPointerException ignored) {
            // Never echo a rejected URL, which could contain a credential.
        }
        throw new IllegalArgumentException("Choose a local HTTP server on 127.0.0.1 or [::1].");
    }
}
