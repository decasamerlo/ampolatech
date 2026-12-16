package dev.ampolatech;

import com.atlassian.oai.validator.model.Request;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

/**
 * Tests at the backend's HTTP API: the whole app on a real port, against PostgreSQL, with the
 * signed-in user set per test by {@link TestSignIn}, and every exchange checked against the API's
 * spec by {@link ApiSpecValidation}.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import({TestSignIn.class, TestData.class, ApiSpecValidation.class})
public abstract class HttpSeamTest {

  @Autowired protected RestTestClient http;

  @Autowired protected TestSignIn signIn;

  @Autowired protected TestData data;

  @LocalServerPort private int port;

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    TestDatabase.register(registry);
  }

  @AfterEach
  void signOut() {
    signIn.signOut();
  }

  /** Expects the 403 a user whose roles don't grant the operation's permission gets (ADR 0014). */
  protected static void expectPermissionDenied(ResponseSpec response) {
    response
        .expectStatus()
        .isEqualTo(HttpStatus.FORBIDDEN)
        .expectHeader()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .json(
            """
            {"type": "/problems/permission-denied", "title": "Forbidden", "status": 403}
            """,
            JsonCompareMode.STRICT);
  }

  /**
   * POSTs a JSON body past the spec's check of requests, and holds the answer alone to the spec:
   * for a request the spec refuses, such as one that lacks a required property, whose answer the
   * spec declares (docs/conventions/api.md).
   */
  protected HttpResponse<String> postPastTheRequestCheck(String path, String json)
      throws IOException, InterruptedException {
    HttpResponse<String> response = postUnvalidated(path, json);

    ApiSpecValidation.assertDeclared(Request.Method.POST, path, response);
    return response;
  }

  /**
   * POSTs a JSON body with no check against the spec, of the request or of its answer: for an
   * answer the spec doesn't declare, which the test checks whole itself (docs/conventions/api.md).
   */
  protected HttpResponse<String> postUnvalidated(String path, String json)
      throws IOException, InterruptedException {
    return send(
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json))
            .build());
  }

  /**
   * Sends a request with no body and no check against the spec, of the request or of its answer:
   * for a path or a method the spec doesn't declare, such as a path nothing maps, whose answer the
   * test checks itself.
   */
  protected HttpResponse<String> requestUnvalidated(String method, String path)
      throws IOException, InterruptedException {
    return send(
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .method(method, HttpRequest.BodyPublishers.noBody())
            .build());
  }

  private static HttpResponse<String> send(HttpRequest request)
      throws IOException, InterruptedException {
    try (HttpClient client = HttpClient.newHttpClient()) {
      return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
  }
}
