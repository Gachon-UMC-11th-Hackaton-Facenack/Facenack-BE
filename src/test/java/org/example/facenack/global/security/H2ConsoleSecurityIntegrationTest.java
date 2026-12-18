package org.example.facenack.global.security;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
@ActiveProfiles({"local", "test"})
class H2ConsoleSecurityIntegrationTest {

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @LocalServerPort
    private int port;

    @Autowired
    private ServletContext servletContext;

    @AfterAll
    static void closeHttpClient() {
        HTTP_CLIENT.close();
    }

    @Test
    void consoleServletIsAccessibleWithoutJwtAndHasSameOriginHeader() throws Exception {
        ServletRegistration console = servletContext.getServletRegistrations().values().stream()
                .filter(servlet -> servlet.getClassName().equals("org.h2.server.web.JakartaWebServlet"))
                .findFirst().orElseThrow();
        assertThat(console.getMappings()).contains("/h2-console/*");
        assertThat(console.getInitParameter("webAllowOthers")).isNotEqualTo("true");

        HttpResponse<String> response = HTTP_CLIENT.send(request("/h2-console/").GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("H2 Console");
        assertThat(response.headers().firstValue("X-Frame-Options")).contains("SAMEORIGIN");
    }

    @Test
    void consoleRequestsBypassJwtAndDoNotRequireCsrfToken() throws Exception {
        HttpResponse<String> jwtResponse = HTTP_CLIENT.send(request("/h2-console/")
                        .header("Authorization", "Bearer invalid-token").GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(jwtResponse.statusCode()).isEqualTo(200);
        assertThat(jwtResponse.body()).contains("H2 Console");

        HttpResponse<String> postResponse = HTTP_CLIENT.send(request("/h2-console/")
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(postResponse.statusCode()).isEqualTo(200);
        assertThat(postResponse.headers().firstValue("X-Frame-Options")).contains("SAMEORIGIN");
    }

    @Test
    void protectedApiStillRequiresJwtAndRetainsDenyFrameHeader() throws Exception {
        HttpResponse<String> response = HTTP_CLIENT.send(request("/api/members/me").GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).contains("COMMON401");
        assertThat(response.headers().firstValue("X-Frame-Options")).contains("DENY");
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10));
    }
}
