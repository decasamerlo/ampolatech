package dev.ampolatech;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ampolatech.domain.Role;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

/**
 * What the app's output holds for a request: the line the advice logs for each problem body, and
 * the request's id and actor that the log pattern prints on every line written while serving it
 * (docs/conventions/logging.md).
 */
@DisplayName("The app's log lines")
@ExtendWith(OutputCaptureExtension.class)
class ProblemLogTest extends HttpSeamTest {

  private static final Pattern REQUEST_ID = Pattern.compile("requestId=(\\S*)");

  @Test
  @DisplayName("should log a refused input's line with the request's id and actor, not the value")
  void should_log_a_refused_inputs_line_with_the_requests_id_and_actor_not_the_value(
      CapturedOutput output) {
    var primavera = data.pharmacy("Farmácia Primavera");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);
    UUID unknownPrescription = UUID.randomUUID();

    String body =
        bodyOf(
            http.post()
                .uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(
                    """
                    {"patientName": "Marina Duarte", "doctorName": "Dr. Paulo Reis",
                     "prescriptionId": "%s"}
                    """
                        .formatted(unknownPrescription))
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.BAD_REQUEST));

    String line = problemLine(output);
    assertThat(line)
        .contains("WARN")
        .contains("status=400 type=/problems/invalid-input errors=[prescriptionId UNKNOWN]")
        .contains("userId=" + salesAgent.id().value())
        .contains("pharmacyId=" + primavera.id().value())
        .doesNotContain(unknownPrescription.toString())
        .doesNotContain("Marina Duarte");
    assertThat(requestIdOfLine(line)).isEqualTo(requestIdOf(body));
  }

  @Test
  @DisplayName("should log a refused permission's line naming the permission, not the input")
  void should_log_a_refused_permissions_line_naming_the_permission_not_the_input(
      CapturedOutput output) {
    var primavera = data.pharmacy("Farmácia Primavera");
    var noRole = data.user(primavera, "Diego Alves", Set.of());
    signIn.signIn(noRole);

    String body = bodyOf(registerOrder("Marina Duarte").expectStatus().isForbidden());

    String line = problemLine(output);
    assertThat(line)
        .contains("WARN")
        .contains("status=403 type=/problems/permission-denied permission=REGISTER_ORDER")
        .contains("userId=" + noRole.id().value())
        .contains("pharmacyId=" + primavera.id().value())
        .doesNotContain("Marina Duarte");
    assertThat(requestIdOfLine(line)).isEqualTo(requestIdOf(body));
  }

  @Test
  @DisplayName("should log a not-found's line with its code, not the id the client named")
  void should_log_a_not_founds_line_with_its_code_not_the_id_the_client_named(
      CapturedOutput output) {
    var primavera = data.pharmacy("Farmácia Primavera");
    var pharmacist = data.user(primavera, "Beatriz Lima", Set.of(Role.PHARMACIST));
    signIn.signIn(pharmacist);
    UUID missingOrder = UUID.randomUUID();

    String body =
        bodyOf(
            http.get()
                .uri("/api/orders/{orderId}/prescription/files/0", missingOrder)
                .exchange()
                .expectStatus()
                .isNotFound());

    String line = problemLine(output);
    assertThat(line)
        .contains("WARN")
        .contains("status=404 type=/problems/not-found code=ORDER_NOT_FOUND")
        .contains("userId=" + pharmacist.id().value())
        .contains("pharmacyId=" + primavera.id().value())
        .doesNotContain(missingOrder.toString());
    assertThat(requestIdOfLine(line)).isEqualTo(requestIdOf(body));
  }

  @Test
  @DisplayName("should log a 500 once, with its stack trace and no value of the row refused")
  void should_log_a_500_once_with_its_stack_trace_and_no_value_of_the_row_refused(
      CapturedOutput output) {
    var primavera = data.pharmacy("Farmácia Primavera");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);
    TestDatabase.owner()
        .sql(
            "ALTER TABLE app_order ADD CONSTRAINT problem_log_test_check"
                + " CHECK (patient_name <> 'Refused Patient')")
        .update();

    String body;
    try {
      body =
          bodyOf(
              registerOrder("Refused Patient")
                  .expectStatus()
                  .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR));
    } finally {
      TestDatabase.owner()
          .sql("ALTER TABLE app_order DROP CONSTRAINT problem_log_test_check")
          .update();
    }

    List<String> errorLines =
        output.getOut().lines().filter(line -> line.contains("Unexpected error")).toList();
    assertThat(errorLines).hasSize(1);
    String line = errorLines.getFirst();
    assertThat(line)
        .contains("ERROR")
        .contains("answered with a 500")
        .contains("userId=" + salesAgent.id().value())
        .contains("pharmacyId=" + primavera.id().value());
    assertThat(requestIdOfLine(line)).isEqualTo(requestIdOf(body));
    assertThat(output.getOut())
        .contains("problem_log_test_check")
        .doesNotContain("Refused Patient")
        .doesNotContain("Problem answered");
  }

  @Test
  @DisplayName("should print the request's ids on the framework's own line for a 405")
  void should_print_the_requests_ids_on_the_frameworks_own_line_for_a_405(CapturedOutput output)
      throws Exception {
    var primavera = data.pharmacy("Farmácia Primavera");
    var pharmacist = data.user(primavera, "Beatriz Lima", Set.of(Role.PHARMACIST));
    signIn.signIn(pharmacist);

    HttpResponse<String> response = requestUnvalidated("DELETE", "/api/orders");

    assertThat(response.statusCode()).isEqualTo(405);
    String problem = problemLine(output);
    assertThat(problem).contains("status=405 type=about:blank");
    UUID requestId = requestIdOfLine(problem);
    assertThat(requestId).isEqualTo(requestIdOf(response.body()));
    List<String> frameworkLines =
        output.getOut().lines().filter(line -> line.contains("'DELETE' is not supported")).toList();
    assertThat(frameworkLines)
        .singleElement()
        .asString()
        .contains("WARN")
        .contains("requestId=" + requestId)
        .contains("userId=" + pharmacist.id().value())
        .contains("pharmacyId=" + primavera.id().value());
  }

  @Test
  @DisplayName("should leave no line of its own for a request that succeeds")
  void should_leave_no_line_of_its_own_for_a_request_that_succeeds(CapturedOutput output) {
    var primavera = data.pharmacy("Farmácia Primavera");
    var pharmacist = data.user(primavera, "Beatriz Lima", Set.of(Role.PHARMACIST));
    signIn.signIn(pharmacist);

    http.get().uri("/api/orders").exchange().expectStatus().isOk();

    assertThat(output.getOut()).doesNotContain(pharmacist.id().value().toString());
  }

  @Test
  @DisplayName("should answer a path nothing maps with nobody signed in, its line naming no actor")
  void should_answer_a_path_nothing_maps_with_nobody_signed_in_its_line_naming_no_actor(
      CapturedOutput output) throws Exception {
    HttpResponse<String> response = requestUnvalidated("GET", "/api/nothing-here");

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.headers().firstValue("Content-Type"))
        .hasValue(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    String line = problemLine(output);
    assertThat(line).contains("status=404 type=about:blank").contains("userId= pharmacyId=]");
    assertThat(requestIdOfLine(line)).isEqualTo(requestIdOf(response.body()));
  }

  private ResponseSpec registerOrder(String patientName) {
    return http.post()
        .uri("/api/orders")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            """
            {"patientName": "%s", "doctorName": "Dr. Paulo Reis"}
            """
                .formatted(patientName))
        .exchange();
  }

  // The one line the advice logged for the test's problem, whose first line it is.
  private static String problemLine(CapturedOutput output) {
    List<String> lines =
        output.getOut().lines().filter(line -> line.contains("Problem answered")).toList();
    assertThat(lines).hasSize(1);
    return lines.getFirst();
  }

  // The request's id the line prints, after checking that the line starts with its timestamp.
  private static UUID requestIdOfLine(String line) {
    assertThat(line).matches("^\\d{4}-\\d{2}-\\d{2}T.*");
    Matcher requestId = REQUEST_ID.matcher(line);
    assertThat(requestId.find()).as("a requestId in %s", line).isTrue();
    return UUID.fromString(requestId.group(1));
  }
}
