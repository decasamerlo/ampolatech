package dev.ampolatech;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.jayway.jsonpath.JsonPath;
import dev.ampolatech.domain.Pharmacy;
import dev.ampolatech.domain.Role;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@DisplayName("POST /api/orders")
class RegisterOrderTest extends HttpSeamTest {

  private static final Instant REGISTERED_AT = Instant.parse("2026-12-07T13:45:00Z");

  // No endpoint shows an order's prescription, so the tests read the rows as the database's owner.
  private final JdbcClient owner = TestDatabase.owner();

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
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var prescriptionId = data.prescription(salesAgent, REGISTERED_AT);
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
          "registeredAt": "2026-12-07T13:45:00Z",
          "registeredBy": {"name": "Diego Alves"}
        }
        """;
    UUID id = registeredId(response, expected);
    assertThat(ordersOf(primavera))
        .containsExactly(new StoredOrder(id, prescriptionId.value(), salesAgent.id().value()));
    assertThat(ordersOf(horizonte)).isEmpty();
    http.get()
        .uri("/api/orders")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .json("[" + expected.formatted(id) + "]", JsonCompareMode.STRICT);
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
        register(Map.of("patientName", " Marina Duarte ", "doctorName", "\tDr. Paulo Reis "));

    String expected =
        """
        {
          "id": "%s",
          "patientName": "Marina Duarte",
          "doctorName": "Dr. Paulo Reis",
          "registeredAt": "2026-12-07T13:45:00Z",
          "registeredBy": {"name": "Diego Alves"}
        }
        """;
    UUID id = registeredId(response, expected);
    assertThat(ordersOf(primavera))
        .containsExactly(new StoredOrder(id, null, salesAgent.id().value()));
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
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));

    ResponseSpec response = register(body);

    expectRefusal(response, field, "BLANK");
    assertThat(ordersOf(primavera)).isEmpty();
    assertThat(ordersOf(horizonte)).isEmpty();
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
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));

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
    assertThat(ordersOf(primavera)).isEmpty();
    assertThat(ordersOf(horizonte)).isEmpty();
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
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var horizontePrescription = data.prescription(carlos, REGISTERED_AT);

    ResponseSpec response =
        register(
            Map.of(
                "patientName", "Marina Duarte",
                "doctorName", "Dr. Paulo Reis",
                "prescriptionId", horizontePrescription.value().toString()));

    expectRefusal(response, "prescriptionId", "UNKNOWN");
    assertThat(ordersOf(primavera)).isEmpty();
    assertThat(ordersOf(horizonte)).isEmpty();
  }

  @Test
  @DisplayName("should refuse a prescription that doesn't exist as unknown")
  void should_refuse_a_prescription_that_doesnt_exist_as_unknown() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));

    ResponseSpec response =
        register(
            Map.of(
                "patientName", "Marina Duarte",
                "doctorName", "Dr. Paulo Reis",
                "prescriptionId", UUID.randomUUID().toString()));

    expectRefusal(response, "prescriptionId", "UNKNOWN");
    assertThat(ordersOf(primavera)).isEmpty();
    assertThat(ordersOf(horizonte)).isEmpty();
  }

  @Test
  @DisplayName("should answer a malformed prescription id with a 400 that carries no entry")
  void should_answer_a_malformed_prescription_id_with_a_400_that_carries_no_entry()
      throws Exception {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));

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
    assertThat(ordersOf(primavera)).isEmpty();
  }

  private ResponseSpec register(Map<String, String> body) {
    return http.post()
        .uri("/api/orders")
        .contentType(MediaType.APPLICATION_JSON)
        .body(body)
        .exchange();
  }

  // The id is the one value the test can't know before the answer, so it is read from it first.
  private static UUID registeredId(ResponseSpec response, String expected) {
    byte[] body =
        response.expectStatus().isCreated().expectBody().returnResult().getResponseBodyContent();
    String json = new String(body, StandardCharsets.UTF_8);

    UUID id = UUID.fromString(JsonPath.read(json, "$.id"));
    try {
      JSONAssert.assertEquals(expected.formatted(id), json, JSONCompareMode.STRICT);
    } catch (JSONException malformed) {
      throw new AssertionError("The answer isn't JSON: " + json, malformed);
    }
    return id;
  }

  private List<StoredOrder> ordersOf(Pharmacy pharmacy) {
    return owner
        .sql(
            """
            SELECT id, prescription_id, registered_by
            FROM app_order
            WHERE pharmacy_id = ?
            ORDER BY id
            """)
        .param(pharmacy.id().value())
        .query((row, rowNumber) ->
            new StoredOrder(
                row.getObject("id", UUID.class),
                row.getObject("prescription_id", UUID.class),
                row.getObject("registered_by", UUID.class)))
        .list();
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

  private record StoredOrder(UUID id, UUID prescriptionId, UUID registeredBy) {}
}
