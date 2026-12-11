package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.OrderId;
import dev.ampolatech.domain.PharmacyId;
import dev.ampolatech.domain.PrescriptionId;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class OrderPersistenceMapper {

  private final AuditTrailPersistenceMapper auditTrails;

  Order toDomain(OrderEntity entity) {
    return new Order(
        OrderId.of(entity.getId()),
        PharmacyId.of(entity.getPharmacyId()),
        entity.getPatientName(),
        entity.getDoctorName(),
        Optional.ofNullable(entity.getPrescriptionId()).map(PrescriptionId::of),
        auditTrails.toDomain(entity.getAuditTrail()));
  }

  OrderEntity toEntity(Order order) {
    return new OrderEntity(
        order.id().value(),
        order.pharmacyId().value(),
        order.patientName(),
        order.doctorName(),
        order.prescriptionId().map(PrescriptionId::value).orElse(null),
        auditTrails.toColumns(order.auditTrail()));
  }
}
