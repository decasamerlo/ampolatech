package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import dev.ampolatech.domain.InvalidInputException.Code;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PrescriptionTest {

  private static final int TEN_MEBIBYTES = 10_485_760;
  private static final PrescriptionId ID = PrescriptionId.of(UUID.randomUUID());
  private static final PharmacyId PHARMACY_ID = PharmacyId.of(UUID.randomUUID());
  private static final Instant REGISTERED_AT = Instant.parse("2026-12-07T13:45:00Z");
  private static final UserId REGISTERED_BY = UserId.of(UUID.randomUUID());
  private static final PrescriptionFile PHOTO = file("receita.jpg", "image/jpeg", 3);
  private static final PrescriptionFile SCAN = file("receita.pdf", "application/pdf", 5);

  @Test
  @DisplayName("should register a prescription with its files in the order given")
  void should_register_a_prescription_with_its_files_in_the_order_given() {
    Prescription prescription =
        Prescription.create(ID, PHARMACY_ID, List.of(SCAN, PHOTO), REGISTERED_AT, REGISTERED_BY);

    assertThat(prescription)
        .isEqualTo(
            new Prescription(ID, PHARMACY_ID, List.of(SCAN, PHOTO), REGISTERED_AT, REGISTERED_BY));
    assertThat(prescription.files()).containsExactly(SCAN, PHOTO);
  }

  @ParameterizedTest
  @ValueSource(strings = {"image/jpeg", "image/png", "application/pdf"})
  @DisplayName("should register a file that is a JPEG, a PNG or a PDF")
  void should_register_a_file_that_is_a_jpeg_a_png_or_a_pdf(String mediaType) {
    PrescriptionFile file = file("receita", mediaType, 3);

    Prescription prescription = register(List.of(file));

    assertThat(prescription.files()).containsExactly(file);
  }

  @ParameterizedTest
  @ValueSource(strings = {"image/gif", "image/webp", "text/plain", "application/octet-stream"})
  @DisplayName("should refuse to register a file of another type")
  void should_refuse_to_register_a_file_of_another_type(String mediaType) {
    InvalidInputException refused = refusalOf(List.of(file("receita.png", mediaType, 3)));

    assertThat(refused.field()).isEqualTo("files[0]");
    assertThat(refused.code()).isEqualTo(Code.UNSUPPORTED_TYPE);
  }

  @Test
  @DisplayName("should register a file of exactly 10 MB")
  void should_register_a_file_of_exactly_10_mb() {
    PrescriptionFile file = file("receita.pdf", "application/pdf", TEN_MEBIBYTES);

    Prescription prescription = register(List.of(file));

    assertThat(prescription.files().getFirst().content().size()).isEqualTo(TEN_MEBIBYTES);
  }

  @Test
  @DisplayName("should refuse to register a file one byte over 10 MB")
  void should_refuse_to_register_a_file_one_byte_over_10_mb() {
    InvalidInputException refused =
        refusalOf(List.of(file("receita.pdf", "application/pdf", TEN_MEBIBYTES + 1)));

    assertThat(refused.field()).isEqualTo("files[0]");
    assertThat(refused.code()).isEqualTo(Code.TOO_LARGE);
  }

  @Test
  @DisplayName("should refuse a file over 10 MB for its size when its type is another too")
  void should_refuse_a_file_over_10_mb_for_its_size_when_its_type_is_another_too() {
    InvalidInputException refused =
        refusalOf(List.of(file("receita.txt", "text/plain", TEN_MEBIBYTES + 1)));

    assertThat(refused.code()).isEqualTo(Code.TOO_LARGE);
  }

  @Test
  @DisplayName("should name the file it refuses by its position among the files")
  void should_name_the_file_it_refuses_by_its_position_among_the_files() {
    InvalidInputException refused =
        refusalOf(List.of(PHOTO, SCAN, file("receita.gif", "image/gif", 3)));

    assertThat(refused.field()).isEqualTo("files[2]");
  }

  @Test
  @DisplayName("should hold a stored file that registering would refuse")
  void should_hold_a_stored_file_that_registering_would_refuse() {
    PrescriptionFile stored = file("receita.gif", "image/gif", TEN_MEBIBYTES + 1);

    var prescription =
        new Prescription(ID, PHARMACY_ID, List.of(stored), REGISTERED_AT, REGISTERED_BY);

    assertThat(prescription.files()).containsExactly(stored);
  }

  @Test
  @DisplayName("should reject a prescription with no file")
  void should_reject_a_prescription_with_no_file() {
    assertThatIllegalArgumentException()
        .isThrownBy(
            () -> new Prescription(ID, PHARMACY_ID, List.of(), REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should keep its files when the list it was given changes")
  void should_keep_its_files_when_the_list_it_was_given_changes() {
    var files = new ArrayList<>(List.of(PHOTO));
    var prescription = new Prescription(ID, PHARMACY_ID, files, REGISTERED_AT, REGISTERED_BY);

    files.add(SCAN);

    assertThat(prescription.files()).containsExactly(PHOTO);
  }

  @Test
  @DisplayName("should refuse a change to its files")
  void should_refuse_a_change_to_its_files() {
    var prescription =
        new Prescription(ID, PHARMACY_ID, List.of(PHOTO), REGISTERED_AT, REGISTERED_BY);

    assertThatExceptionOfType(UnsupportedOperationException.class)
        .isThrownBy(() -> prescription.files().add(SCAN));
  }

  @Test
  @DisplayName("should reject a null id")
  void should_reject_a_null_id() {
    assertThatNullPointerException()
        .isThrownBy(() ->
            new Prescription(null, PHARMACY_ID, List.of(PHOTO), REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null pharmacy id")
  void should_reject_a_null_pharmacy_id() {
    assertThatNullPointerException()
        .isThrownBy(() -> new Prescription(ID, null, List.of(PHOTO), REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject null files")
  void should_reject_null_files() {
    assertThatNullPointerException()
        .isThrownBy(() -> new Prescription(ID, PHARMACY_ID, null, REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null file")
  void should_reject_a_null_file() {
    List<PrescriptionFile> files = new ArrayList<>();
    files.add(null);

    assertThatNullPointerException()
        .isThrownBy(() -> new Prescription(ID, PHARMACY_ID, files, REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null instant of registration")
  void should_reject_a_null_instant_of_registration() {
    assertThatNullPointerException()
        .isThrownBy(() -> new Prescription(ID, PHARMACY_ID, List.of(PHOTO), null, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null registering user")
  void should_reject_a_null_registering_user() {
    assertThatNullPointerException()
        .isThrownBy(() -> new Prescription(ID, PHARMACY_ID, List.of(PHOTO), REGISTERED_AT, null));
  }

  private static PrescriptionFile file(String name, String mediaType, int size) {
    return new PrescriptionFile(name, mediaType, new FileContent(new byte[size]));
  }

  private static Prescription register(List<PrescriptionFile> files) {
    return Prescription.create(ID, PHARMACY_ID, files, REGISTERED_AT, REGISTERED_BY);
  }

  private static InvalidInputException refusalOf(List<PrescriptionFile> files) {
    return catchThrowableOfType(InvalidInputException.class, () -> register(files));
  }
}
