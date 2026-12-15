package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PermissionDeniedExceptionTest {

  @Test
  @DisplayName("should carry the permission refused")
  void should_carry_the_permission_refused() {
    var denied = new PermissionDeniedException(Permission.REGISTER_ORDER);

    assertThat(denied.permission()).isEqualTo(Permission.REGISTER_ORDER);
  }

  @Test
  @DisplayName("should reject a null permission")
  void should_reject_a_null_permission() {
    assertThatNullPointerException().isThrownBy(() -> new PermissionDeniedException(null));
  }
}
