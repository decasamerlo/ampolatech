package dev.ampolatech;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import dev.ampolatech.domain.Role;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Checks an instant on the composition root's {@code Clock} bean (docs/conventions/hexagonal.md).
 */
@DisplayName("POST /api/orders on the app's clock")
class RegisterOrderOnTheAppsClockTest extends HttpSeamTest {

  @Test
  @DisplayName("should answer the createdAt the order list answers for the new order")
  void should_answer_the_created_at_the_order_list_answers_for_the_new_order() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);

    String registered =
        body(
            http.post()
                .uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("patientName", "Marina Duarte", "doctorName", "Dr. Paulo Reis"))
                .exchange()
                .expectStatus()
                .isCreated()
                .expectBody()
                .returnResult()
                .getResponseBodyContent());

    String listed =
        body(
            http.get()
                .uri("/api/orders")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .returnResult()
                .getResponseBodyContent());

    assertThat(JsonPath.<List<String>>read(listed, "$[*].id"))
        .containsExactly(JsonPath.<String>read(registered, "$.id"));
    assertThat(JsonPath.<String>read(listed, "$[0].createdAt"))
        .isEqualTo(JsonPath.<String>read(registered, "$.createdAt"));
  }

  private static String body(byte[] content) {
    return new String(content, StandardCharsets.UTF_8);
  }
}
