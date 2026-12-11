package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.model.OrderDto;
import dev.ampolatech.adapter.in.web.rest.model.RegisterOrderRequestDto;
import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.PrescriptionId;
import dev.ampolatech.domain.User;
import dev.ampolatech.port.in.RegisterOrderUseCase;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class OrderWebMapper {

  private final UserWebMapper userMapper;
  private final PrescriptionWebMapper prescriptionMapper;

  RegisterOrderUseCase.Command toCommand(Actor actor, RegisterOrderRequestDto request) {
    return new RegisterOrderUseCase.Command(
        actor,
        request.patientName(),
        request.doctorName(),
        Optional.ofNullable(request.prescriptionId()).map(PrescriptionId::of));
  }

  /**
   * {@code prescriptionFileNames} names the files of the order's prescription, in their order. The
   * prescription is left out when the order has none.
   */
  OrderDto toDto(Order order, User createdBy, List<String> prescriptionFileNames) {
    return new OrderDto(
        order.id().value(),
        order.patientName(),
        order.doctorName(),
        order.auditTrail().createdAt().atOffset(ZoneOffset.UTC),
        userMapper.toDto(createdBy),
        order
            .prescriptionId()
            .map(id -> prescriptionMapper.toDto(id, prescriptionFileNames))
            .orElse(null));
  }
}
