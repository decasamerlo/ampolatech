package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import dev.ampolatech.domain.InvalidInputException.Code;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FileContentTest {

  @Test
  @DisplayName("should refuse content with no bytes")
  void should_refuse_content_with_no_bytes() {
    InvalidInputException refused =
        catchThrowableOfType(InvalidInputException.class, () -> new FileContent(new byte[0]));

    assertThat(refused.field()).isEqualTo("bytes");
    assertThat(refused.code()).isEqualTo(Code.EMPTY);
  }

  @Test
  @DisplayName("should accept content of a single byte")
  void should_accept_content_of_a_single_byte() {
    var content = new FileContent(new byte[] {7});

    assertThat(content.bytes()).containsExactly(7);
  }

  @Test
  @DisplayName("should reject null bytes")
  void should_reject_null_bytes() {
    assertThatNullPointerException().isThrownBy(() -> new FileContent(null));
  }

  @Test
  @DisplayName("should give its size as the number of its bytes")
  void should_give_its_size_as_the_number_of_its_bytes() {
    var content = new FileContent(new byte[] {1, 2, 3});

    assertThat(content.size()).isEqualTo(3);
  }

  @Test
  @DisplayName("should keep its bytes when the array it was given changes")
  void should_keep_its_bytes_when_the_array_it_was_given_changes() {
    byte[] given = {1, 2, 3};
    var content = new FileContent(given);

    given[0] = 9;

    assertThat(content.bytes()).containsExactly(1, 2, 3);
  }

  @Test
  @DisplayName("should keep its bytes when the array it gave out changes")
  void should_keep_its_bytes_when_the_array_it_gave_out_changes() {
    var content = new FileContent(new byte[] {1, 2, 3});

    content.bytes()[0] = 9;

    assertThat(content.bytes()).containsExactly(1, 2, 3);
  }

  @Test
  @DisplayName("should equal another content of the same bytes")
  void should_equal_another_content_of_the_same_bytes() {
    var content = new FileContent(new byte[] {1, 2, 3});
    var same = new FileContent(new byte[] {1, 2, 3});

    assertThat(content).isEqualTo(same).hasSameHashCodeAs(same);
  }

  @Test
  @DisplayName("should differ from a content of other bytes")
  void should_differ_from_a_content_of_other_bytes() {
    var content = new FileContent(new byte[] {1, 2, 3});

    assertThat(content).isNotEqualTo(new FileContent(new byte[] {1, 2, 4}));
  }
}
