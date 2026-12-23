package com.example;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AppWebTest {

    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = App.start(0); // 0 means "pick any free port"
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void homePageSaysHello() throws Exception {
        assertEquals("Hello from my CI/CD pipeline! 2 + 3 = 5", get("/"));
    }

    @Test
    void healthPageSaysOk() throws Exception {
        assertEquals("OK", get("/health"));
    }

    @Test
    void mainStartsTheApp() {
        assertDoesNotThrow(() -> App.main(new String[] {"0"}));
    }

    private String get(String path) throws Exception {
        URI uri = URI.create("http://localhost:" + server.getAddress().getPort() + path);
        HttpRequest request = HttpRequest.newBuilder(uri).build();
        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return response.body();
    }
}
