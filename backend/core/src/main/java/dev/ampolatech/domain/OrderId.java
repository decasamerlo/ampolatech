package dev.ampolatech.domain;

import java.util.Objects;
import java.util.UUID;

public record OrderId(UUID value) {

  public OrderId {
    Objects.requireNonNull(value, "OrderId must not be null");
  }

  public static OrderId of(UUID value) {
    return new OrderId(value);
  }
}
