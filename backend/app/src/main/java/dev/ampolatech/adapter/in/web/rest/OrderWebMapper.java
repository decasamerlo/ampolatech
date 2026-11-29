package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.model.OrderDto;
import dev.ampolatech.domain.Order;
import dev.ampolatech.port.in.ListOrdersQuery;
import java.time.ZoneOffset;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class OrderWebMapper {

  private final UserWebMapper userMapper;

  OrderDto toDto(ListOrdersQuery.Result result) {
    Order order = result.order();
    return new OrderDto(
        order.id().value(),
        order.patientName(),
        order.doctorName(),
        order.registeredAt().atOffset(ZoneOffset.UTC),
        userMapper.toDto(result.registeredBy()));
  }
}
