package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import dev.ampolatech.domain.InvalidInputException.Code;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InvalidInputExceptionTest {

  @Test
  @DisplayName("should carry the field it refused and the code of the rule the field broke")
  void should_carry_the_field_it_refused_and_the_code_of_the_rule_the_field_broke() {
    var refused = new InvalidInputException("name", Code.BLANK_NAME);

    assertThat(refused.field()).isEqualTo("name");
    assertThat(refused.code()).isEqualTo(Code.BLANK_NAME);
  }

  @Test
  @DisplayName("should reject a null field")
  void should_reject_a_null_field() {
    assertThatNullPointerException()
        .isThrownBy(() -> new InvalidInputException(null, Code.BLANK_NAME));
  }

  @Test
  @DisplayName("should reject a null code")
  void should_reject_a_null_code() {
    assertThatNullPointerException().isThrownBy(() -> new InvalidInputException("name", null));
  }
}
