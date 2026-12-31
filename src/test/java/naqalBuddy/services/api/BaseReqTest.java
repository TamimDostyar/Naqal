package naqalBuddy.services.api;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import naqalBuddy.configuration.Config;
import org.junit.Test;
import static org.junit.Assert.*;

public class BaseReqTest {
    @Test public void validatesBeforeInferenceAndHandlesSseAndFailures() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var requests = new AtomicInteger();
        var bodies = List.of(
                """
                data: {"choices":[{"delta":{"content":"Hi"}}]}

                data: {"choices":[{"delta":{"content":" there"},"finish_reason":"stop"}]}

                data: [DONE]
                """,
                """
                {"choices":[{"message":{"content":"unfinished"},"finish_reason":"length"}]}
                """, "secret", "not JSON", "exceeds the available context size", "data: {}");
        int[] codes = {200,200,401,200,400,200};
        server.createContext("/model", e -> {
            int n = requests.getAndIncrement();
            e.getRequestBody().readAllBytes();
            e.getResponseHeaders().add("Content-Type", n == 0 || n == 5 ? "text/event-stream" : "application/json");
            byte[] bytes = bodies.get(n).getBytes(StandardCharsets.UTF_8);
            e.sendResponseHeaders(codes[n], bytes.length);
            try (var stream = e.getResponseBody()) { stream.write(bytes); }
        });
        server.start();
        try {
            var pieces = new ArrayList<String>();
            var config = new Config(Map.of("NaqalSettings", Map.of("modelName","test",
                    "url","http://localhost:" + server.getAddress().getPort() + "/model")));
            var request = new BaseReq(config, "test", List.of(), pieces::add, false);
            assertEquals("Hi there", request.getResponseFromLLM("test").get("success"));
            assertFalse(pieces.isEmpty());
            for (String reason : List.of("TRUNCATED","AUTH","INVALID","LIMIT","INVALID"))
                assertEquals(reason, request.getResponseFromLLM("test").get("failure"));
            var external = new Config(Map.of("NaqalSettings", Map.of("modelName","test","url","http://example.invalid")));
            assertEquals("CONFIG", new BaseReq(external,"test",List.of(),pieces::add,false)
                    .getResponseFromLLM("test").get("failure"));
        } finally { server.stop(0); }
    }
}
