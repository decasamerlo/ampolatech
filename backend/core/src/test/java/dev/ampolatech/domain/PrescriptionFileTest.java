package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import dev.ampolatech.domain.InvalidInputException.Code;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PrescriptionFileTest {

  private static final String NAME = "receita.pdf";
  private static final String MEDIA_TYPE = "application/pdf";
  private static final FileContent CONTENT = new FileContent(new byte[] {1, 2, 3});

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "\t\n"})
  @DisplayName("should refuse a blank name")
  void should_refuse_a_blank_name(String name) {
    InvalidInputException refused =
        catchThrowableOfType(
            InvalidInputException.class, () -> new PrescriptionFile(name, MEDIA_TYPE, CONTENT));

    assertThat(refused.field()).isEqualTo("name");
    assertThat(refused.code()).isEqualTo(Code.BLANK_NAME);
  }

  @Test
  @DisplayName("should accept a name of a single character")
  void should_accept_a_name_of_a_single_character() {
    var file = new PrescriptionFile("A", MEDIA_TYPE, CONTENT);

    assertThat(file.name()).isEqualTo("A");
  }

  @Test
  @DisplayName("should reject a null name")
  void should_reject_a_null_name() {
    assertThatNullPointerException()
        .isThrownBy(() -> new PrescriptionFile(null, MEDIA_TYPE, CONTENT));
  }

  @Test
  @DisplayName("should reject a null media type")
  void should_reject_a_null_media_type() {
    assertThatNullPointerException().isThrownBy(() -> new PrescriptionFile(NAME, null, CONTENT));
  }

  @Test
  @DisplayName("should reject a null content")
  void should_reject_a_null_content() {
    assertThatNullPointerException().isThrownBy(() -> new PrescriptionFile(NAME, MEDIA_TYPE, null));
  }
}
