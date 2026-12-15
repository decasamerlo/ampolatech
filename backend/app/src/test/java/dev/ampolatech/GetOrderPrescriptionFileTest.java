package dev.ampolatech;

import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import dev.ampolatech.domain.FileContent;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.domain.Role;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@DisplayName("GET /api/orders/{orderId}/prescription/files/{position}")
class GetOrderPrescriptionFileTest extends HttpSeamTest {

  private static final Instant REGISTERED_AT = Instant.parse("2026-12-07T13:45:00Z");

  private static final byte[] JPEG = TestFiles.jpeg(100);
  private static final byte[] PNG = TestFiles.png(200);
  private static final byte[] PDF = TestFiles.pdf(300);

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("files")
  @DisplayName("should answer the file at the position, to be shown inline under its name")
  void should_answer_the_file_at_the_position_to_be_shown_inline_under_its_name(
      int position, MediaType mediaType, String contentDisposition, byte[] content) {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var prescriptionId =
        data.prescription(
            salesAgent,
            REGISTERED_AT,
            List.of(
                new PrescriptionFile("frente.jpg", "image/jpeg", new FileContent(JPEG)),
                new PrescriptionFile("meio.png", "image/png", new FileContent(PNG)),
                new PrescriptionFile("verso ção.pdf", "application/pdf", new FileContent(PDF))));
    var order =
        data.order(salesAgent, "Marina Duarte", "Dr. Paulo Reis", prescriptionId, REGISTERED_AT);
    signIn.signIn(salesAgent);

    ResponseSpec response = fileOf(order.id().value(), position);

    response
        .expectStatus()
        .isOk()
        .expectHeader()
        .contentType(mediaType)
        .expectHeader()
        .valueEquals(HttpHeaders.CONTENT_DISPOSITION, contentDisposition)
        .expectBody(byte[].class)
        .isEqualTo(content);
  }

  static Stream<Arguments> files() {
    return Stream.of(
        argumentSet(
            "the first file, a JPEG",
            0,
            MediaType.IMAGE_JPEG,
            "inline; filename=\"frente.jpg\"; filename*=UTF-8''frente.jpg",
            JPEG),
        argumentSet(
            "the second file, a PNG",
            1,
            MediaType.IMAGE_PNG,
            "inline; filename=\"meio.png\"; filename*=UTF-8''meio.png",
            PNG),
        argumentSet(
            "the last file, a PDF whose name isn't ASCII",
            2,
            MediaType.APPLICATION_PDF,
            "inline; filename=\"verso cao.pdf\"; filename*=UTF-8''verso%20%C3%A7%C3%A3o.pdf",
            PDF));
  }

  @Test
  @DisplayName("should answer another pharmacy's order as not found")
  void should_answer_another_pharmacys_order_as_not_found() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var horizonteOrder =
        data.order(
            carlos,
            "Renato Faria",
            "Dra. Helena Prado",
            data.prescription(carlos, REGISTERED_AT),
            REGISTERED_AT);

    ResponseSpec response = fileOf(horizonteOrder.id().value(), 0);

    expectNotFound(response, "ORDER_NOT_FOUND");
  }

  @Test
  @DisplayName("should answer an order that doesn't exist as not found")
  void should_answer_an_order_that_doesnt_exist_as_not_found() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));

    ResponseSpec response = fileOf(UUID.randomUUID(), 0);

    expectNotFound(response, "ORDER_NOT_FOUND");
  }

  @Test
  @DisplayName("should answer an order with no prescription as its prescription not found")
  void should_answer_an_order_with_no_prescription_as_its_prescription_not_found() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var order = data.order(salesAgent, "Marina Duarte", "Dr. Paulo Reis", REGISTERED_AT);
    signIn.signIn(salesAgent);

    ResponseSpec response = fileOf(order.id().value(), 0);

    expectNotFound(response, "PRESCRIPTION_NOT_FOUND");
  }

  @Test
  @DisplayName("should answer a position past the prescription's last file as the file not found")
  void should_answer_a_position_past_the_prescriptions_last_file_as_the_file_not_found() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var prescriptionId =
        data.prescription(
            salesAgent,
            REGISTERED_AT,
            List.of(
                new PrescriptionFile("frente.jpg", "image/jpeg", new FileContent(JPEG)),
                new PrescriptionFile("verso.jpg", "image/jpeg", new FileContent(JPEG))));
    var order =
        data.order(salesAgent, "Marina Duarte", "Dr. Paulo Reis", prescriptionId, REGISTERED_AT);
    signIn.signIn(salesAgent);

    ResponseSpec response = fileOf(order.id().value(), 2);

    expectNotFound(response, "FILE_NOT_FOUND");
  }

  @Test
  @DisplayName("should refuse a signed-in user who holds no role, before it reads the order")
  void should_refuse_a_signed_in_user_who_holds_no_role_before_it_reads_the_order() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var ana = data.user(primavera, "Ana Costa", Set.of());
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var order =
        data.order(
            salesAgent,
            "Marina Duarte",
            "Dr. Paulo Reis",
            data.prescription(salesAgent, REGISTERED_AT),
            REGISTERED_AT);
    signIn.signIn(ana);

    ResponseSpec existing = fileOf(order.id().value(), 0);
    ResponseSpec missing = fileOf(UUID.randomUUID(), 0);

    expectPermissionDenied(existing);
    expectPermissionDenied(missing);
  }

  private ResponseSpec fileOf(UUID orderId, int position) {
    return http.get()
        .uri("/api/orders/{orderId}/prescription/files/{position}", orderId, position)
        .exchange();
  }

  private static void expectNotFound(ResponseSpec response, String code) {
    response
        .expectStatus()
        .isNotFound()
        .expectHeader()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .json(
            """
            {
              "type": "/problems/not-found",
              "title": "Not Found",
              "status": 404,
              "code": "%s"
            }
            """
                .formatted(code),
            JsonCompareMode.STRICT);
  }
}
