package dev.ampolatech;

import dev.ampolatech.domain.FileContent;
import dev.ampolatech.domain.OrderId;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.domain.Role;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@DisplayName("GET /api/orders")
class ListOrdersTest extends HttpSeamTest {

  private static final Comparator<UUID> BY_TEXT = Comparator.comparing(UUID::toString);

  @Test
  @DisplayName("should answer with the pharmacy's orders, newest first, each with its fields")
  void should_answer_with_the_pharmacys_orders_newest_first_each_with_its_fields() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var pharmacist = data.user(primavera, "Beatriz Lima", Set.of(Role.PHARMACIST));
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var middle =
        data.order(
            salesAgent, "Marina Duarte", "Dr. Paulo Reis", Instant.parse("2026-11-27T14:30:00Z"));
    var newest =
        data.order(
            pharmacist, "Otávio Nunes", "Dra. Helena Prado", Instant.parse("2026-11-28T22:13:00Z"));
    var oldest =
        data.order(
            salesAgent, "Lívia Campos", "Dr. Paulo Reis", Instant.parse("2026-11-26T09:05:00Z"));
    data.order(carlos, "Renato Faria", "Dr. Paulo Reis", Instant.parse("2026-11-28T10:00:00Z"));
    signIn.signIn(pharmacist);

    ResponseSpec response = http.get().uri("/api/orders").exchange();

    response
        .expectStatus()
        .isOk()
        .expectBody()
        .json(
            """
            [
              {
                "id": "%s",
                "patientName": "Otávio Nunes",
                "doctorName": "Dra. Helena Prado",
                "registeredAt": "2026-11-28T22:13:00Z",
                "registeredBy": {"name": "Beatriz Lima"}
              },
              {
                "id": "%s",
                "patientName": "Marina Duarte",
                "doctorName": "Dr. Paulo Reis",
                "registeredAt": "2026-11-27T14:30:00Z",
                "registeredBy": {"name": "Diego Alves"}
              },
              {
                "id": "%s",
                "patientName": "Lívia Campos",
                "doctorName": "Dr. Paulo Reis",
                "registeredAt": "2026-11-26T09:05:00Z",
                "registeredBy": {"name": "Diego Alves"}
              }
            ]
            """
                .formatted(newest.id().value(), middle.id().value(), oldest.id().value()),
            JsonCompareMode.STRICT);
  }

  @Test
  @DisplayName("should answer each order's prescription with its files' names, in their order")
  void should_answer_each_orders_prescription_with_its_files_names_in_their_order() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var twoFiles =
        data.prescription(
            salesAgent,
            Instant.parse("2026-11-27T14:00:00Z"),
            List.of(
                new PrescriptionFile(
                    "verso.jpg", "image/jpeg", new FileContent(TestFiles.jpeg(64))),
                new PrescriptionFile(
                    "frente.pdf", "application/pdf", new FileContent(TestFiles.pdf(64)))));
    var oneFile =
        data.prescription(
            salesAgent,
            Instant.parse("2026-11-28T14:00:00Z"),
            List.of(
                new PrescriptionFile(
                    "receita.png", "image/png", new FileContent(TestFiles.png(64)))));
    var withTwoFiles =
        data.order(
            salesAgent,
            "Marina Duarte",
            "Dr. Paulo Reis",
            twoFiles,
            Instant.parse("2026-11-27T14:30:00Z"));
    var withOneFile =
        data.order(
            salesAgent,
            "Otávio Nunes",
            "Dra. Helena Prado",
            oneFile,
            Instant.parse("2026-11-28T14:30:00Z"));
    var withNone =
        data.order(
            salesAgent, "Lívia Campos", "Dr. Paulo Reis", Instant.parse("2026-11-26T09:05:00Z"));
    signIn.signIn(salesAgent);

    ResponseSpec response = http.get().uri("/api/orders").exchange();

    response
        .expectStatus()
        .isOk()
        .expectBody()
        .json(
            """
            [
              {
                "id": "%s",
                "patientName": "Otávio Nunes",
                "doctorName": "Dra. Helena Prado",
                "registeredAt": "2026-11-28T14:30:00Z",
                "registeredBy": {"name": "Diego Alves"},
                "prescription": {"id": "%s", "files": [{"name": "receita.png"}]}
              },
              {
                "id": "%s",
                "patientName": "Marina Duarte",
                "doctorName": "Dr. Paulo Reis",
                "registeredAt": "2026-11-27T14:30:00Z",
                "registeredBy": {"name": "Diego Alves"},
                "prescription": {
                  "id": "%s",
                  "files": [{"name": "verso.jpg"}, {"name": "frente.pdf"}]
                }
              },
              {
                "id": "%s",
                "patientName": "Lívia Campos",
                "doctorName": "Dr. Paulo Reis",
                "registeredAt": "2026-11-26T09:05:00Z",
                "registeredBy": {"name": "Diego Alves"}
              }
            ]
            """
                .formatted(
                    withOneFile.id().value(),
                    oneFile.value(),
                    withTwoFiles.id().value(),
                    twoFiles.value(),
                    withNone.id().value()),
            JsonCompareMode.STRICT);
  }

  @Test
  @DisplayName("should answer orders registered at the same instant by id, the highest first")
  void should_answer_orders_registered_at_the_same_instant_by_id_the_highest_first() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var beatriz = data.user(primavera, "Beatriz Lima", Set.of(Role.PHARMACIST));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    // PostgreSQL orders uuids by their bytes, the order of their text. The lower id goes in
    // first, so a list left in the order of insertion fails.
    List<UUID> ids = Stream.of(UUID.randomUUID(), UUID.randomUUID()).sorted(BY_TEXT).toList();
    Instant registeredAt = Instant.parse("2026-11-27T14:30:00Z");
    data.order(OrderId.of(ids.get(0)), beatriz, "Marina Duarte", "Dr. Paulo Reis", registeredAt);
    data.order(OrderId.of(ids.get(1)), beatriz, "Otávio Nunes", "Dr. Paulo Reis", registeredAt);
    signIn.signIn(beatriz);

    ResponseSpec response = http.get().uri("/api/orders").exchange();

    response
        .expectStatus()
        .isOk()
        .expectBody()
        .json(
            """
            [
              {
                "id": "%s",
                "patientName": "Otávio Nunes",
                "doctorName": "Dr. Paulo Reis",
                "registeredAt": "2026-11-27T14:30:00Z",
                "registeredBy": {"name": "Beatriz Lima"}
              },
              {
                "id": "%s",
                "patientName": "Marina Duarte",
                "doctorName": "Dr. Paulo Reis",
                "registeredAt": "2026-11-27T14:30:00Z",
                "registeredBy": {"name": "Beatriz Lima"}
              }
            ]
            """
                .formatted(ids.get(1), ids.get(0)),
            JsonCompareMode.STRICT);
  }

  @Test
  @DisplayName("should answer each pharmacy's user with the orders of their pharmacy alone")
  void should_answer_each_pharmacys_user_with_the_orders_of_their_pharmacy_alone() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var beatriz = data.user(primavera, "Beatriz Lima", Set.of(Role.PHARMACIST));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var primaveraOrder =
        data.order(
            beatriz, "Marina Duarte", "Dr. Paulo Reis", Instant.parse("2026-11-27T14:30:00Z"));
    var horizonteOrder =
        data.order(
            carlos, "Renato Faria", "Dra. Helena Prado", Instant.parse("2026-11-28T10:00:00Z"));

    signIn.signIn(beatriz);
    ResponseSpec primaveraResponse = http.get().uri("/api/orders").exchange();
    signIn.signIn(carlos);
    ResponseSpec horizonteResponse = http.get().uri("/api/orders").exchange();

    primaveraResponse
        .expectStatus()
        .isOk()
        .expectBody()
        .json(
            """
            [
              {
                "id": "%s",
                "patientName": "Marina Duarte",
                "doctorName": "Dr. Paulo Reis",
                "registeredAt": "2026-11-27T14:30:00Z",
                "registeredBy": {"name": "Beatriz Lima"}
              }
            ]
            """
                .formatted(primaveraOrder.id().value()),
            JsonCompareMode.STRICT);
    horizonteResponse
        .expectStatus()
        .isOk()
        .expectBody()
        .json(
            """
            [
              {
                "id": "%s",
                "patientName": "Renato Faria",
                "doctorName": "Dra. Helena Prado",
                "registeredAt": "2026-11-28T10:00:00Z",
                "registeredBy": {"name": "Carlos Souza"}
              }
            ]
            """
                .formatted(horizonteOrder.id().value()),
            JsonCompareMode.STRICT);
  }

  @Test
  @DisplayName("should answer with no orders for a pharmacy that has none")
  void should_answer_with_no_orders_for_a_pharmacy_that_has_none() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var beatriz = data.user(primavera, "Beatriz Lima", Set.of(Role.PHARMACIST));
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    data.order(carlos, "Renato Faria", "Dra. Helena Prado", Instant.parse("2026-11-28T10:00:00Z"));
    signIn.signIn(beatriz);

    ResponseSpec response = http.get().uri("/api/orders").exchange();

    response.expectStatus().isOk().expectBody().json("[]", JsonCompareMode.STRICT);
  }

  @Test
  @DisplayName("should answer a signed-in user who holds no role")
  void should_answer_a_signed_in_user_who_holds_no_role() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var ana = data.user(primavera, "Ana Costa", Set.of());
    var carlos = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    var order =
        data.order(ana, "Marina Duarte", "Dr. Paulo Reis", Instant.parse("2026-11-27T14:30:00Z"));
    data.order(carlos, "Renato Faria", "Dra. Helena Prado", Instant.parse("2026-11-28T10:00:00Z"));
    signIn.signIn(ana);

    ResponseSpec response = http.get().uri("/api/orders").exchange();

    response
        .expectStatus()
        .isOk()
        .expectBody()
        .json(
            """
            [
              {
                "id": "%s",
                "patientName": "Marina Duarte",
                "doctorName": "Dr. Paulo Reis",
                "registeredAt": "2026-11-27T14:30:00Z",
                "registeredBy": {"name": "Ana Costa"}
              }
            ]
            """
                .formatted(order.id().value()),
            JsonCompareMode.STRICT);
  }
}
