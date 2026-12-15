package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RoleTest {

  @Test
  @DisplayName("should grant a pharmacist every permission")
  void should_grant_a_pharmacist_every_permission() {
    assertThat(Role.PHARMACIST.permissions())
        .containsExactlyInAnyOrder(
            Permission.LIST_ORDERS,
            Permission.OPEN_PRESCRIPTION_FILE,
            Permission.REGISTER_ORDER,
            Permission.REGISTER_PRESCRIPTION);
  }

  @Test
  @DisplayName("should grant a sales agent every permission")
  void should_grant_a_sales_agent_every_permission() {
    assertThat(Role.SALES_AGENT.permissions())
        .containsExactlyInAnyOrder(
            Permission.LIST_ORDERS,
            Permission.OPEN_PRESCRIPTION_FILE,
            Permission.REGISTER_ORDER,
            Permission.REGISTER_PRESCRIPTION);
  }
}
