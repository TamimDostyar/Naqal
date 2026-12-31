package naqalBuddy.configuration;

import static org.junit.Assert.*;
import java.net.Proxy;
import java.net.http.HttpClient;
import org.junit.Test;

public class LocalEndpointPolicyTest {
    @Test public void pinsLocalhostAndRejectsNonlocalOrAmbiguousDestinations() {
        var local = LocalEndpointPolicy.validate("http://localhost:8080/v1/chat/completions");
        assertEquals("http://127.0.0.1:8080/v1/chat/completions", local.toString());
        assertEquals("[::1]", LocalEndpointPolicy.validate("http://[::1]:8080/models").getHost());
        assertEquals(HttpClient.Redirect.NEVER, LocalEndpointPolicy.CLIENT.followRedirects());
        assertEquals(Proxy.NO_PROXY, LocalEndpointPolicy.CLIENT.proxy().orElseThrow().select(local).get(0));
        for (String url : new String[]{"http://example.com", "http://192.168.1.7", "http://localhost.evil",
                "http://localhost@outside.test", "http://user@localhost", "file:///tmp", "https://localhost",
                "http://127.0.0.1:0", "http://localhost:99999", "http://localhost?key=abc", ""}) {
            try {
                LocalEndpointPolicy.validate(url);
                fail("Accepted invalid endpoint");
            } catch (IllegalArgumentException expected) {
                assertFalse(expected.getMessage().contains("abc"));
            }
        }
    }
}
