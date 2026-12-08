package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.OrderId;
import dev.ampolatech.domain.PharmacyId;
import dev.ampolatech.domain.PrescriptionId;
import dev.ampolatech.domain.UserId;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class OrderPersistenceMapper {

  Order toDomain(OrderEntity entity) {
    return new Order(
        OrderId.of(entity.getId()),
        PharmacyId.of(entity.getPharmacyId()),
        entity.getPatientName(),
        entity.getDoctorName(),
        Optional.ofNullable(entity.getPrescriptionId()).map(PrescriptionId::of),
        entity.getRegisteredAt(),
        UserId.of(entity.getRegisteredBy()));
  }

  OrderEntity toEntity(Order order) {
    return new OrderEntity(
        order.id().value(),
        order.pharmacyId().value(),
        order.patientName(),
        order.doctorName(),
        order.prescriptionId().map(PrescriptionId::value).orElse(null),
        order.registeredAt(),
        order.registeredBy().value());
  }
}
