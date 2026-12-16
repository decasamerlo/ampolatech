package dev.ampolatech;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.jayway.jsonpath.JsonPath;
import dev.ampolatech.domain.FileContent;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.domain.Role;
import dev.ampolatech.domain.User;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import org.json.JSONException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@DisplayName("POST /api/orders")
class RegisterOrderTest extends HttpSeamTest {

  private static final Instant REGISTERED_AT = Instant.parse("2026-12-07T13:45:00Z");

  @TestBean private Clock clock;

  static Clock clock() {
    return Clock.fixed(REGISTERED_AT, ZoneOffset.UTC);
  }

  @Test
  @DisplayName("should register an order with its prescription, and list it")
  void should_register_an_order_with_its_prescription_and_list_it() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var prescriptionId =
        data.prescription(
            salesAgent,
            REGISTERED_AT,
            List.of(
                new PrescriptionFile(
                    "verso.jpg", "image/jpeg", new FileContent(TestFiles.jpeg(64))),
                new PrescriptionFile(
                    "frente.pdf", "application/pdf", new FileContent(TestFiles.pdf(64)))));
    signIn.signIn(salesAgent);

    ResponseSpec response =
        register(
            Map.of(
                "patientName", "Marina Duarte",
                "doctorName", "Dr. Paulo Reis",
                "prescriptionId", prescriptionId.value().toString()));

    String expected =
        """
        {
          "id": "%s",
          "patientName": "Marina Duarte",
          "doctorName": "Dr. Paulo Reis",
          "createdAt": "2026-12-07T13:45:00Z",
          "createdBy": {"name": "Diego Alves"},
          "prescription": {"id": "%s", "files": [{"name": "verso.jpg"}, {"name": "frente.pdf"}]}
        }
        """;
    UUID id =
        registeredId(response, orderId -> expected.formatted(orderId, prescriptionId.value()));
    http.get()
        .uri("/api/orders")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .json("[" + expected.formatted(id, prescriptionId.value()) + "]", JsonCompareMode.STRICT);
    expectNoOrdersFor(carlos);
  }

  @Test
  @DisplayName("should store who registered the order and when as the row's audit trail")
  void should_store_who_registered_the_order_and_when_as_the_rows_audit_trail() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);

    ResponseSpec response =
        register(Map.of("patientName", "Marina Duarte", "doctorName", "Dr. Paulo Reis"));

    UUID id =
        registeredId(
            response,
            orderId ->
                """
                {
                  "id": "%s",
                  "patientName": "Marina Duarte",
                  "doctorName": "Dr. Paulo Reis",
                  "createdAt": "2026-12-07T13:45:00Z",
                  "createdBy": {"name": "Diego Alves"}
                }
                """
                    .formatted(orderId));
    assertThat(StoredAuditTrail.of("app_order", id))
        .isEqualTo(StoredAuditTrail.writtenBy(salesAgent.id().value(), REGISTERED_AT));
  }

  @Test
  @DisplayName("should register an order with no prescription, its names stripped, and list it")
  void should_register_an_order_with_no_prescription_its_names_stripped_and_list_it() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);

    ResponseSpec response =
        register(Map.of("patientName", " Marina Duarte\u2003", "doctorName", "\tDr. Paulo Reis "));

    String expected =
        """
        {
          "id": "%s",
          "patientName": "Marina Duarte",
          "doctorName": "Dr. Paulo Reis",
          "createdAt": "2026-12-07T13:45:00Z",
          "createdBy": {"name": "Diego Alves"}
        }
        """;
    UUID id = registeredId(response, expected::formatted);
    http.get()
        .uri("/api/orders")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .json("[" + expected.formatted(id) + "]", JsonCompareMode.STRICT);
  }

  @Test
  @DisplayName("should show the new order to no user of another pharmacy")
  void should_show_the_new_order_to_no_user_of_another_pharmacy() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);
    register(Map.of("patientName", "Marina Duarte", "doctorName", "Dr. Paulo Reis"))
        .expectStatus()
        .isCreated();

    signIn.signIn(carlos);
    ResponseSpec response = http.get().uri("/api/orders").exchange();

    response.expectStatus().isOk().expectBody().json("[]", JsonCompareMode.STRICT);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("blankNames")
  @DisplayName("should refuse a blank name")
  void should_refuse_a_blank_name(Map<String, String> body, String field) {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);

    ResponseSpec response = register(body);

    expectRefusal(response, field, "BLANK");
    expectNoOrdersFor(salesAgent, carlos);
  }

  static Stream<Arguments> blankNames() {
    return Stream.of(
        argumentSet(
            "an empty patient's name",
            Map.of("patientName", "", "doctorName", "Dr. Paulo Reis"),
            "patientName"),
        argumentSet(
            "a patient's name of spaces alone",
            Map.of("patientName", "   ", "doctorName", "Dr. Paulo Reis"),
            "patientName"),
        argumentSet(
            "an empty doctor's name",
            Map.of("patientName", "Marina Duarte", "doctorName", ""),
            "doctorName"),
        argumentSet(
            "a doctor's name of spaces alone",
            Map.of("patientName", "Marina Duarte", "doctorName", "   "),
            "doctorName"));
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("missingNames")
  @DisplayName("should refuse a missing name")
  void should_refuse_a_missing_name(String body, String errors) throws Exception {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);

    // The spec's check of requests fails a body that lacks a required property.
    HttpResponse<String> response = postPastTheRequestCheck("/api/orders", body);

    assertThat(response.statusCode()).isEqualTo(400);
    JSONAssert.assertEquals(
        """
        {
          "type": "/problems/invalid-input",
          "title": "Bad Request",
          "status": 400,
          "errors": %s
        }
        """
            .formatted(errors),
        response.body(),
        JSONCompareMode.STRICT);
    expectNoOrdersFor(salesAgent, carlos);
  }

  static Stream<Arguments> missingNames() {
    return Stream.of(
        argumentSet(
            "a missing patient's name",
            """
            {"doctorName": "Dr. Paulo Reis"}
            """,
            """
            [{"field": "patientName", "code": "REQUIRED"}]
            """),
        argumentSet(
            "a missing doctor's name",
            """
            {"patientName": "Marina Duarte"}
            """,
            """
            [{"field": "doctorName", "code": "REQUIRED"}]
            """),
        argumentSet(
            "both names missing, in the order the spec lists them",
            """
            {}
            """,
            """
            [
              {"field": "patientName", "code": "REQUIRED"},
              {"field": "doctorName", "code": "REQUIRED"}
            ]
            """));
  }

  @Test
  @DisplayName("should refuse another pharmacy's prescription as unknown")
  void should_refuse_another_pharmacys_prescription_as_unknown() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);
    var horizontePrescription = data.prescription(carlos, REGISTERED_AT);

    ResponseSpec response =
        register(
            Map.of(
                "patientName", "Marina Duarte",
                "doctorName", "Dr. Paulo Reis",
                "prescriptionId", horizontePrescription.value().toString()));

    expectRefusal(response, "prescriptionId", "UNKNOWN");
    expectNoOrdersFor(salesAgent, carlos);
  }

  @Test
  @DisplayName("should refuse a prescription that doesn't exist as unknown")
  void should_refuse_a_prescription_that_doesnt_exist_as_unknown() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);

    ResponseSpec response =
        register(
            Map.of(
                "patientName", "Marina Duarte",
                "doctorName", "Dr. Paulo Reis",
                "prescriptionId", UUID.randomUUID().toString()));

    expectRefusal(response, "prescriptionId", "UNKNOWN");
    expectNoOrdersFor(salesAgent, carlos);
  }

  @Test
  @DisplayName("should answer a malformed prescription id with a 400 that carries no entry")
  void should_answer_a_malformed_prescription_id_with_a_400_that_carries_no_entry()
      throws Exception {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);

    // Sent past the spec's validator, which fails this answer: the spec's 400 declares the refused
    // input's problem alone, and this 400 is a plain Problem (docs/conventions/api.md).
    HttpResponse<String> response =
        postUnvalidated(
            "/api/orders",
            """
            {"patientName": "Marina Duarte", "doctorName": "Dr. Paulo Reis",
             "prescriptionId": "not-a-uuid"}
            """);

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.headers().firstValue("Content-Type"))
        .contains(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    JSONAssert.assertEquals(
        """
        {"title": "Bad Request", "status": 400, "detail": "Failed to read request"}
        """,
        response.body(),
        JSONCompareMode.STRICT);
    expectNoOrdersFor(salesAgent, carlos);
  }

  @Test
  @DisplayName("should refuse a signed-in user who holds no role, and store nothing")
  void should_refuse_a_signed_in_user_who_holds_no_role_and_store_nothing() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var ana = data.user(primavera, "Ana Costa", Set.of());
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(ana);

    ResponseSpec response =
        register(Map.of("patientName", "Marina Duarte", "doctorName", "Dr. Paulo Reis"));

    expectPermissionDenied(response);
    expectNoOrdersFor(salesAgent, carlos);
  }

  @Test
  @DisplayName("should refuse a blank name from a user who holds no role as a refused permission")
  void should_refuse_a_blank_name_from_a_user_who_holds_no_role_as_a_refused_permission() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var ana = data.user(primavera, "Ana Costa", Set.of());
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(ana);

    ResponseSpec response = register(Map.of("patientName", "   ", "doctorName", "Dr. Paulo Reis"));

    expectPermissionDenied(response);
    expectNoOrdersFor(salesAgent, carlos);
  }

  // The spec's check of a request runs in the web adapter, before the service asks for the
  // permission (ADR 0014).
  @Test
  @DisplayName("should refuse a missing name from a user who holds no role as a refused input")
  void should_refuse_a_missing_name_from_a_user_who_holds_no_role_as_a_refused_input()
      throws Exception {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var ana = data.user(primavera, "Ana Costa", Set.of());
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(ana);

    // The spec's check of requests fails a body that lacks a required property.
    HttpResponse<String> response =
        postPastTheRequestCheck(
            "/api/orders",
            """
            {"doctorName": "Dr. Paulo Reis"}
            """);

    assertThat(response.statusCode()).isEqualTo(400);
    JSONAssert.assertEquals(
        """
        {
          "type": "/problems/invalid-input",
          "title": "Bad Request",
          "status": 400,
          "errors": [{"field": "patientName", "code": "REQUIRED"}]
        }
        """,
        response.body(),
        JSONCompareMode.STRICT);
    expectNoOrdersFor(salesAgent, carlos);
  }

  private ResponseSpec register(Map<String, String> body) {
    return http.post()
        .uri("/api/orders")
        .contentType(MediaType.APPLICATION_JSON)
        .body(body)
        .exchange();
  }

  // The id is the one value the test can't know before the answer, so it is read from it first.
  private static UUID registeredId(ResponseSpec response, Function<UUID, String> expected) {
    byte[] body =
        response.expectStatus().isCreated().expectBody().returnResult().getResponseBodyContent();
    String json = new String(body, StandardCharsets.UTF_8);

    UUID id = UUID.fromString(JsonPath.read(json, "$.id"));
    try {
      JSONAssert.assertEquals(expected.apply(id), json, JSONCompareMode.STRICT);
    } catch (JSONException malformed) {
      throw new AssertionError("The answer isn't JSON: " + json, malformed);
    }
    return id;
  }

  // Signs in each user in turn, so the user a test signed in before is signed out after.
  private void expectNoOrdersFor(User... users) {
    for (User user : users) {
      signIn.signIn(user);
      http.get()
          .uri("/api/orders")
          .exchange()
          .expectStatus()
          .isOk()
          .expectBody()
          .json("[]", JsonCompareMode.STRICT);
    }
  }

  private static void expectRefusal(ResponseSpec response, String field, String code) {
    response
        .expectStatus()
        .isBadRequest()
        .expectHeader()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .json(
            """
            {
              "type": "/problems/invalid-input",
              "title": "Bad Request",
              "status": 400,
              "errors": [{"field": "%s", "code": "%s"}]
            }
            """
                .formatted(field, code),
            JsonCompareMode.STRICT);
  }
}
