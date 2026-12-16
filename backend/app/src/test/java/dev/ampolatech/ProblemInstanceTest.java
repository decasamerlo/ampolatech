package dev.ampolatech;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

/** The request's id every problem body carries in {@code instance} (ADR 0015). */
@DisplayName("A problem's instance")
class ProblemInstanceTest extends HttpSeamTest {

  @Test
  @DisplayName("should differ between two requests")
  void should_differ_between_two_requests() {
    signIn.signIn(data.user(data.pharmacy("Farmácia Primavera"), "Diego Alves", Set.of()));

    UUID first = refusedRequestId();
    UUID second = refusedRequestId();

    assertThat(first).isNotEqualTo(second);
  }

  @Test
  @DisplayName("should be none of the ids the request's headers carry")
  void should_be_none_of_the_ids_the_requests_headers_carry() {
    signIn.signIn(data.user(data.pharmacy("Farmácia Primavera"), "Diego Alves", Set.of()));
    UUID sent = UUID.randomUUID();
    String traceId = "4bf92f3577b34da6a3ce929d0e0e4736";

    String body =
        bodyOf(
            http.get()
                .uri("/api/orders")
                .header("X-Request-Id", sent.toString())
                .header("traceparent", "00-" + traceId + "-00f067aa0ba902b7-01")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.FORBIDDEN));

    UUID requestId = requestIdOf(body);
    assertThat(requestId).isNotEqualTo(sent);
    assertThat(requestId.toString().replace("-", "")).isNotEqualTo(traceId);
  }

  @Test
  @DisplayName("should be carried by the 404 of a path nothing maps")
  void should_be_carried_by_the_404_of_a_path_nothing_maps() throws Exception {
    HttpResponse<String> response = requestUnvalidated("GET", "/api/nothing-here");

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.headers().firstValue("Content-Type"))
        .hasValue(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    assertProblem(
        """
        {"title": "Not Found", "status": 404, "detail": "No static resource api/nothing-here."}
        """,
        response.body());
  }

  @Test
  @DisplayName("should be carried by the 405 of a method not allowed")
  void should_be_carried_by_the_405_of_a_method_not_allowed() throws Exception {
    signIn.signIn(data.user(data.pharmacy("Farmácia Primavera"), "Diego Alves", Set.of()));

    HttpResponse<String> response = requestUnvalidated("DELETE", "/api/orders");

    assertThat(response.statusCode()).isEqualTo(405);
    assertThat(response.headers().firstValue("Content-Type"))
        .hasValue(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    assertProblem(
        """
        {
          "title": "Method Not Allowed",
          "status": 405,
          "detail": "Method 'DELETE' is not supported."
        }
        """,
        response.body());
  }

  private UUID refusedRequestId() {
    return requestIdOf(
        bodyOf(
            http.get()
                .uri("/api/orders")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.FORBIDDEN)));
  }
}
