package dev.ampolatech;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import dev.ampolatech.TestMultipart.FilePart;
import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.Pharmacy;
import dev.ampolatech.domain.Role;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@DisplayName("POST /api/prescriptions")
class RegisterPrescriptionTest extends HttpSeamTest {

  private static final int MEBIBYTE = 1024 * 1024;
  private static final Instant REGISTERED_AT = Instant.parse("2026-12-07T13:45:00Z");

  // No endpoint shows a stored prescription, so the tests read the rows as the database's owner.
  private final JdbcClient owner = TestDatabase.owner();

  @TestBean private Clock clock;

  @LocalServerPort private int port;

  static Clock clock() {
    return Clock.fixed(REGISTERED_AT, ZoneOffset.UTC);
  }

  @Test
  @DisplayName("should store the files in the order sent, with who registered them and when")
  void should_store_the_files_in_the_order_sent_with_who_registered_them_and_when() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    byte[] scan = TestFiles.pdf(2_000);
    byte[] photo = TestFiles.jpeg(3_000);
    signIn.signIn(salesAgent);

    ResponseSpec response =
        register(
            new FilePart("receita.pdf", "application/pdf", scan),
            new FilePart("verso.jpg", "image/jpeg", photo));

    Registered registered = registered(response);
    UUID id = registered.id();
    assertThat(registered.files())
        .containsExactly(new RegisteredFile("receita.pdf"), new RegisteredFile("verso.jpg"));
    assertThat(prescriptionsOf(primavera))
        .containsExactly(new StoredPrescription(id, REGISTERED_AT, salesAgent.id().value()));
    assertThat(filesOf(id))
        .containsExactly(
            new StoredFile(primavera.id().value(), "receita.pdf", "application/pdf", scan),
            new StoredFile(primavera.id().value(), "verso.jpg", "image/jpeg", photo));
    assertThat(prescriptionsOf(horizonte)).isEmpty();
  }

  @Test
  @DisplayName("should store who registered the prescription and when as the row's audit trail")
  void should_store_who_registered_the_prescription_and_when_as_the_rows_audit_trail() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(salesAgent);

    ResponseSpec response =
        register(new FilePart("receita.pdf", "application/pdf", TestFiles.pdf(2_000)));

    assertThat(StoredAuditTrail.of("prescription", registeredId(response)))
        .isEqualTo(StoredAuditTrail.writtenBy(salesAgent.id().value(), REGISTERED_AT));
  }

  @Test
  @DisplayName("should store two files of 6 MB each")
  void should_store_two_files_of_6_mb_each() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    byte[] scan = TestFiles.pdf(6 * MEBIBYTE);
    byte[] photo = TestFiles.jpeg(6 * MEBIBYTE);

    ResponseSpec response =
        register(
            new FilePart("receita.pdf", "application/pdf", scan),
            new FilePart("verso.jpg", "image/jpeg", photo));

    assertThat(filesOf(registeredId(response)))
        .containsExactly(
            new StoredFile(primavera.id().value(), "receita.pdf", "application/pdf", scan),
            new StoredFile(primavera.id().value(), "verso.jpg", "image/jpeg", photo));
  }

  @Test
  @DisplayName("should refuse a signed-in user who holds no role, and store nothing")
  void should_refuse_a_signed_in_user_who_holds_no_role_and_store_nothing() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var ana = data.user(primavera, "Ana Costa", Set.of());
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(ana);

    ResponseSpec response =
        register(new FilePart("receita.pdf", "application/pdf", TestFiles.pdf(2_000)));

    expectPermissionDenied(response);
    assertThat(prescriptionsOf(primavera)).isEmpty();
    assertThat(prescriptionsOf(horizonte)).isEmpty();
  }

  @Test
  @DisplayName("should refuse an empty file from a user who holds no role as a refused permission")
  void should_refuse_an_empty_file_from_a_user_who_holds_no_role_as_a_refused_permission() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var ana = data.user(primavera, "Ana Costa", Set.of());
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(ana);

    ResponseSpec response = register(new FilePart("receita.pdf", "application/pdf", new byte[0]));

    expectPermissionDenied(response);
    assertThat(prescriptionsOf(primavera)).isEmpty();
  }

  @Test
  @DisplayName("should store a file with the type its content shows, whatever its part declares")
  void should_store_a_file_with_the_type_its_content_shows_whatever_its_part_declares() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    byte[] png = TestFiles.png(2_000);
    byte[] jpeg = TestFiles.jpeg(3_000);
    signIn.signIn(salesAgent);

    ResponseSpec response =
        register(
            new FilePart("receita.jpg", "image/jpeg", png), new FilePart("verso.jpg", null, jpeg));

    assertThat(filesOf(registeredId(response)))
        .containsExactly(
            new StoredFile(primavera.id().value(), "receita.jpg", "image/png", png),
            new StoredFile(primavera.id().value(), "verso.jpg", "image/jpeg", jpeg));
  }

  @Test
  @DisplayName("should store a PDF that a byte-order mark precedes as a PDF")
  void should_store_a_pdf_that_a_byte_order_mark_precedes_as_a_pdf() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    var salesAgent = data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    byte[] pdf = TestFiles.text("\uFEFF%PDF-1.7\n1 0 obj\n<< >>\nendobj\n");
    signIn.signIn(salesAgent);

    ResponseSpec response = register(new FilePart("receita.pdf", "application/pdf", pdf));

    assertThat(filesOf(registeredId(response)))
        .containsExactly(
            new StoredFile(primavera.id().value(), "receita.pdf", "application/pdf", pdf));
  }

  @Test
  @DisplayName("should refuse a request with no file")
  void should_refuse_a_request_with_no_file() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));

    ResponseSpec response = register();

    expectRefusal(response, "files", "REQUIRED");
    assertThat(prescriptionsOf(primavera)).isEmpty();
    assertThat(prescriptionsOf(horizonte)).isEmpty();
  }

  @Test
  @DisplayName("should refuse an empty file, named by its position among the files")
  void should_refuse_an_empty_file_named_by_its_position_among_the_files() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));

    ResponseSpec response =
        register(
            new FilePart("receita.pdf", "application/pdf", TestFiles.pdf(2_000)),
            new FilePart("verso.jpg", "image/jpeg", new byte[0]));

    expectRefusal(response, "files[1]", "EMPTY");
    assertThat(prescriptionsOf(primavera)).isEmpty();
    assertThat(prescriptionsOf(horizonte)).isEmpty();
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("refusedFiles")
  @DisplayName("should refuse a file that breaks a rule")
  void should_refuse_a_file_that_breaks_a_rule(FilePart file, String code) {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));

    ResponseSpec response = register(file);

    expectRefusal(response, "files[0]", code);
    assertThat(prescriptionsOf(primavera)).isEmpty();
    assertThat(prescriptionsOf(horizonte)).isEmpty();
  }

  static Stream<Arguments> refusedFiles() {
    byte[] text = TestFiles.text("Dipirona 500 mg, uma ampola a cada 6 horas.");
    // Tika finds a PDF's header only at the start of a file, so this one is no PDF to it.
    byte[] latePdf = TestFiles.text("x".repeat(1_000) + "%PDF-1.7\n1 0 obj\n<< >>\nendobj\n");
    return Stream.of(
        argumentSet(
            "an empty file with no name, for its content before its name",
            new FilePart("", "application/octet-stream", new byte[0]),
            "EMPTY"),
        argumentSet(
            "a file with a blank name",
            new FilePart("   ", "image/jpeg", TestFiles.jpeg(3_000)),
            "BLANK_NAME"),
        argumentSet(
            "a file one byte over 10 MB",
            new FilePart("receita.pdf", "application/pdf", TestFiles.pdf(10 * MEBIBYTE + 1)),
            "TOO_LARGE"),
        argumentSet(
            "a file that is not a JPEG, a PNG or a PDF",
            new FilePart("receita.gif", "image/gif", TestFiles.gif(3_000)),
            "UNSUPPORTED_TYPE"),
        argumentSet(
            "a text file, whatever its name and its part's type say",
            new FilePart("receita.png", "image/png", text),
            "UNSUPPORTED_TYPE"),
        argumentSet(
            "a PDF whose header follows 1,000 bytes of text",
            new FilePart("receita.pdf", "application/pdf", latePdf),
            "UNSUPPORTED_TYPE"));
  }

  @Test
  @DisplayName("should answer a multipart body cut short with a 400 that carries no entry")
  void should_answer_a_multipart_body_cut_short_with_a_400_that_carries_no_entry()
      throws Exception {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    byte[] whole =
        TestMultipart.ofFiles(
            List.of(new FilePart("receita.pdf", "application/pdf", TestFiles.pdf(2_000))));
    byte[] cutShort = Arrays.copyOf(whole, whole.length - 500);

    // Sent past the spec's validator, which fails this answer: the spec's 400 declares the refused
    // input's problem alone, and this 400 is a plain Problem (docs/conventions/api.md).
    HttpResponse<String> response =
        sendUnvalidated(TestMultipart.CONTENT_TYPE.toString(), cutShort);

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.headers().firstValue("Content-Type"))
        .contains(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    JSONAssert.assertEquals(
        """
        {"title": "Bad Request", "status": 400}
        """,
        response.body(),
        JSONCompareMode.STRICT);
    assertThat(prescriptionsOf(primavera)).isEmpty();
    assertThat(prescriptionsOf(horizonte)).isEmpty();
  }

  @Test
  @DisplayName("should answer a multipart body with no boundary with a 400 that carries no entry")
  void should_answer_a_multipart_body_with_no_boundary_with_a_400_that_carries_no_entry()
      throws Exception {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    signIn.signIn(data.user(primavera, "Diego Alves", Set.of(Role.SALES_AGENT)));
    data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    byte[] body =
        TestMultipart.ofFiles(
            List.of(new FilePart("receita.pdf", "application/pdf", TestFiles.pdf(2_000))));

    HttpResponse<String> response = sendUnvalidated("multipart/form-data", body);

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.headers().firstValue("Content-Type"))
        .contains(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    JSONAssert.assertEquals(
        """
        {"title": "Bad Request", "status": 400}
        """,
        response.body(),
        JSONCompareMode.STRICT);
    assertThat(prescriptionsOf(primavera)).isEmpty();
    assertThat(prescriptionsOf(horizonte)).isEmpty();
  }

  @Test
  @DisplayName("should store nothing for a user signed in for a pharmacy they don't work for")
  void should_store_nothing_for_a_user_signed_in_for_a_pharmacy_they_dont_work_for() {
    var primavera = data.pharmacy("Farmácia Primavera");
    var horizonte = data.pharmacy("Farmácia Horizonte");
    data.user(primavera, "Beatriz Lima", Set.of(Role.PHARMACIST));
    var salesAgent = data.user(horizonte, "Carlos Souza", Set.of(Role.SALES_AGENT));
    signIn.signIn(new Actor(salesAgent.id(), primavera.id(), salesAgent.roles()));

    ResponseSpec response =
        register(new FilePart("receita.pdf", "application/pdf", TestFiles.pdf(2_000)));

    response
        .expectStatus()
        .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
        .expectBody()
        .json(
            """
            {"title": "Internal Server Error", "status": 500}
            """,
            JsonCompareMode.STRICT);
    assertThat(prescriptionsOf(primavera)).isEmpty();
    assertThat(prescriptionsOf(horizonte)).isEmpty();
  }

  private ResponseSpec register(FilePart... files) {
    return http.post()
        .uri("/api/prescriptions")
        .contentType(TestMultipart.CONTENT_TYPE)
        .body(TestMultipart.ofFiles(List.of(files)))
        .exchange();
  }

  private static UUID registeredId(ResponseSpec response) {
    return registered(response).id();
  }

  private static Registered registered(ResponseSpec response) {
    Registered registered =
        response
            .expectStatus()
            .isCreated()
            .expectBody(Registered.class)
            .returnResult()
            .getResponseBody();
    assertThat(registered).isNotNull();
    return registered;
  }

  private List<StoredPrescription> prescriptionsOf(Pharmacy pharmacy) {
    return owner
        .sql(
            """
            SELECT id, created_at, created_by
            FROM prescription
            WHERE pharmacy_id = ?
            ORDER BY id
            """)
        .param(pharmacy.id().value())
        .query((row, rowNumber) ->
            new StoredPrescription(
                row.getObject("id", UUID.class),
                row.getObject("created_at", OffsetDateTime.class).toInstant(),
                row.getObject("created_by", UUID.class)))
        .list();
  }

  private List<StoredFile> filesOf(UUID prescriptionId) {
    return owner
        .sql(
            """
            SELECT pharmacy_id, name, media_type, content
            FROM prescription_file
            WHERE prescription_id = ?
            ORDER BY position
            """)
        .param(prescriptionId)
        .query((row, rowNumber) ->
            new StoredFile(
                row.getObject("pharmacy_id", UUID.class),
                row.getString("name"),
                row.getString("media_type"),
                row.getBytes("content")))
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

  private HttpResponse<String> sendUnvalidated(String contentType, byte[] body)
      throws IOException, InterruptedException {
    HttpRequest request =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/prescriptions"))
            .header("Content-Type", contentType)
            .POST(HttpRequest.BodyPublishers.ofByteArray(body))
            .build();
    try (HttpClient client = HttpClient.newHttpClient()) {
      return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
  }

  private record Registered(UUID id, List<RegisteredFile> files) {}

  private record RegisteredFile(String name) {}

  private record StoredPrescription(UUID id, Instant createdAt, UUID createdBy) {}

  private record StoredFile(UUID pharmacyId, String name, String mediaType, byte[] content) {

    @Override
    public boolean equals(Object other) {
      return other instanceof StoredFile file
          && pharmacyId.equals(file.pharmacyId)
          && name.equals(file.name)
          && mediaType.equals(file.mediaType)
          && Arrays.equals(content, file.content);
    }

    @Override
    public int hashCode() {
      return Objects.hash(pharmacyId, name, mediaType, Arrays.hashCode(content));
    }

    @Override
    public String toString() {
      return "StoredFile[%s, %s, %s, %d bytes]"
          .formatted(pharmacyId, name, mediaType, content.length);
    }
  }
}
