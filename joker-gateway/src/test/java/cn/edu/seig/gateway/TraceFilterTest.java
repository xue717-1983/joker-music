package cn.edu.seig.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TraceFilterTest {
    @Test
    void replacesIncomingTraceAndReturnsOneCorrelatedHeader() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/song/getSongDetail/1")
                .header("X-Trace-Id", "client"));
        new TraceFilter().filter(exchange, next -> {
            var id = next.getRequest().getHeaders().getFirst("X-Trace-Id");
            assertNotNull(UUID.fromString(id));
            next.getResponse().getHeaders().add("X-Trace-Id", id);
            return next.getResponse().setComplete().doOnSuccess(ignored ->
                    assertEquals(List.of(id), exchange.getResponse().getHeaders().get("X-Trace-Id")));
        }).block();
    }
}
