package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import dev.ampolatech.domain.NotFoundException.Code;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NotFoundExceptionTest {

  @Test
  @DisplayName("should carry the code of what isn't there")
  void should_carry_the_code_of_what_isnt_there() {
    var notFound = new NotFoundException(Code.FILE_NOT_FOUND);

    assertThat(notFound.code()).isEqualTo(Code.FILE_NOT_FOUND);
  }

  @Test
  @DisplayName("should reject a null code")
  void should_reject_a_null_code() {
    assertThatNullPointerException().isThrownBy(() -> new NotFoundException(null));
  }
}
