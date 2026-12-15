package mk.ukim.finki.testing.booking;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

public class HttpMembershipGatewayIT {

    private HttpServer server;
    private int port;

    private final Map<String, StubResponse> responses =
            new ConcurrentHashMap<>();

    private record StubResponse(
            int status, String body, long delayMs) {
    }

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        server.createContext("/members/", exchange -> {
            try {
                StubResponse response = responses.getOrDefault(
                        exchange.getRequestURI().getPath(),
                        new StubResponse(500, "{}", 0)
                );

                if (response.delayMs() > 0) {
                    Thread.sleep(response.delayMs());
                }

                byte[] body = response.body()
                        .getBytes(StandardCharsets.UTF_8);

                exchange.getResponseHeaders().set(
                        "Content-Type", "application/json"
                );

                exchange.sendResponseHeaders(
                        response.status(), body.length
                );

                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                // Client may disconnect after a timeout.
            } finally {
                exchange.close();
            }
        });

        server.start();
        port = server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
        responses.clear();
    }

    private void stub(String memberId, int status,
                      String body, long delayMs) {
        responses.put(
                "/members/" + memberId,
                new StubResponse(status, body, delayMs)
        );
    }

    private HttpMembershipGateway gateway(long readTimeout) {
        return new HttpMembershipGateway(
                "http://127.0.0.1:" + port,
                500,
                readTimeout
        );
    }

    private void assertFailure(
            String memberId, int status, String code) {

        BookingFailure error = assertThrows(
                BookingFailure.class,
                () -> gateway(1000).isEligible(memberId)
        );

        assertEquals(status, error.getStatus());
        assertEquals(code, error.getCode());
    }

    // Verifies HTTP eligibility checks for eligible and ineligible members.
    @Test
    void shouldHandleEligibleAndIneligibleMembers() {

        // konfiguracija na simuliraniot http server da vrati odgovor za clenot C-01, C-02
        // Arrange
        stub("C-01", 200,
                """
                {"memberId":"C-01","eligible":true,"extra":"ok"}
                """, 0);

        stub("C-02", 200,
                """
                {"memberId":"C-02","eligible":false}
                """, 0);

        // Act
        HttpMembershipGateway client = gateway(1000);

        // Assert
        assertTrue(client.isEligible("C-01"));
        assertFalse(client.isEligible("C-02"));
    }

    // Verifies correct handling and mapping of Registry HTTP 404 and 500 errors.
    @Test
    void shouldMapRegistryHttpErrors() {

        // Arrange
        stub("UNKNOWN", 404,
                """
                {"code":"MEMBER_NOT_FOUND"}
                """, 0);

        stub("C-01", 500,
                """
                {"error":"Internal Server Error"}
                """, 0);

        // Act and Assert
        assertFailure(
                "UNKNOWN", 422, "MEMBER_NOT_FOUND"
        );

        assertFailure(
                "C-01", 502, "REGISTRY_CONTRACT_ERROR"
        );
    }

    // Verifies rejection of malformed JSON and incompatible Registry response fields.
    @Test
    void shouldRejectInvalidRegistryContracts() {

        // Missing eligible field
        stub("C-01", 200,
                """
                {"memberId":"C-01"}
                """, 0);

        // eligible is String instead of Boolean
        stub("C-02", 200,
                """
                {"memberId":"C-02","eligible":"true"}
                """, 0);

        // Returned member ID does not match request
        stub("C-03", 200,
                """
                {"memberId":"OTHER","eligible":true}
                """, 0);

        // Malformed JSON
        stub("C-04", 200,
                "{invalid-json", 0);

        // Missing memberId field
        stub("C-05", 200,
                """
                {"eligible":true}
                """, 0);

        // Assert every invalid response
        for (String memberId : List.of(
                "C-01", "C-02", "C-03", "C-04", "C-05")) {

            assertFailure(
                    memberId, 502, "REGISTRY_CONTRACT_ERROR"
            );
        }
    }

    // Verifies handling of timeouts and unavailable Registry servers with HTTP 503.
    @Test
    void shouldHandleTimeoutAndUnavailableRegistry() {

        // Arrange: delayed HTTP response
        stub("C-01", 200,
                """
                {"memberId":"C-01","eligible":true}
                """, 1000);

        // Read timeout
        BookingFailure timeout = assertThrows(
                BookingFailure.class,
                () -> gateway(100).isEligible("C-01")
        );

        assertEquals(503, timeout.getStatus());
        assertEquals(
                "REGISTRY_UNAVAILABLE", timeout.getCode()
        );

        // Stop the server to simulate connection failure
        server.stop(0);
        server = null;

        BookingFailure unavailable = assertThrows(
                BookingFailure.class,
                () -> gateway(200).isEligible("C-01")
        );

        assertEquals(503, unavailable.getStatus());
        assertEquals(
                "REGISTRY_UNAVAILABLE", unavailable.getCode()
        );
    }


}
