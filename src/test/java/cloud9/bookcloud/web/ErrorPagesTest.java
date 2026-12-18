package cloud9.bookcloud.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import cloud9.bookcloud.support.PostgresTestSupport;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Error rendering needs a real servlet container (MockMvc does not forward to /error), so these
 * run against the embedded server on a random port.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ErrorPagesTest extends PostgresTestSupport {

    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    private HttpResponse<String> fetch(String path, String accept) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Accept", accept)
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void missingBookShowsTheBranded404Page() throws Exception {
        HttpResponse<String> response = fetch("/books/987654", "text/html");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("This page is not on the shelf").contains("Back to your shelf");
    }

    @Test
    void malformedIdShowsTheGenericErrorPageWithoutInternals() throws Exception {
        HttpResponse<String> response = fetch("/books/not-a-number", "text/html");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("That request did not work")
                .doesNotContain("Exception")
                .doesNotContain("at cloud9.");
    }

    @Test
    void apiErrorsStayJson() throws Exception {
        HttpResponse<String> response = fetch("/api/books/987654", "application/json");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(
                type -> assertThat(type).startsWith("application/problem+json"));
        assertThat(response.body()).contains("\"title\":\"Book not found\"").doesNotContain("trace");
    }

    @Test
    void healthEndpointIsUpAndNothingElseFromActuatorIsExposed() throws Exception {
        assertThat(fetch("/actuator/health", "application/json").body()).contains("\"status\":\"UP\"");
        assertThat(fetch("/actuator/env", "application/json").statusCode()).isEqualTo(404);
        assertThat(fetch("/actuator/beans", "application/json").statusCode()).isEqualTo(404);
    }

    @Test
    void staticAssetsAreFingerprintedAndCacheable() throws Exception {
        String page = fetch("/books", "text/html").body();
        assertThat(page).containsPattern("/css/app-[0-9a-f]{32}\\.css");

        String css = page.replaceAll("(?s).*(/css/app-[0-9a-f]{32}\\.css).*", "$1");
        HttpResponse<String> response = fetch(css, "text/css");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Cache-Control")).hasValueSatisfying(
                value -> assertThat(value).contains("max-age=31536000"));
    }
}
