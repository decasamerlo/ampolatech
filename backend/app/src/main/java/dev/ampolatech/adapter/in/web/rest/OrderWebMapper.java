package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.model.OrderDto;
import dev.ampolatech.adapter.in.web.rest.model.RegisterOrderRequestDto;
import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.PrescriptionId;
import dev.ampolatech.domain.User;
import dev.ampolatech.port.in.RegisterOrderUseCase;
import java.time.ZoneOffset;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class OrderWebMapper {

  private final UserWebMapper userMapper;

  RegisterOrderUseCase.Command toCommand(Actor actor, RegisterOrderRequestDto request) {
    return new RegisterOrderUseCase.Command(
        actor,
        request.patientName(),
        request.doctorName(),
        Optional.ofNullable(request.prescriptionId()).map(PrescriptionId::of));
  }

  OrderDto toDto(Order order, User registeredBy) {
    return new OrderDto(
        order.id().value(),
        order.patientName(),
        order.doctorName(),
        order.registeredAt().atOffset(ZoneOffset.UTC),
        userMapper.toDto(registeredBy));
  }
}
