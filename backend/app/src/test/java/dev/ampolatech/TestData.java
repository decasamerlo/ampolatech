package dev.ampolatech;

import dev.ampolatech.domain.FileContent;
import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.OrderId;
import dev.ampolatech.domain.Pharmacy;
import dev.ampolatech.domain.PharmacyId;
import dev.ampolatech.domain.Prescription;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.domain.PrescriptionId;
import dev.ampolatech.domain.Role;
import dev.ampolatech.domain.User;
import dev.ampolatech.domain.UserId;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Inserts rows directly, as the owner, since the app may only read them. Each test creates the
 * pharmacies it writes to, so the tests share one database without cleaning it: another test's rows
 * are only more pharmacies the signed-in user must not see. A test that touches data has at least
 * two pharmacies.
 */
public class TestData {

  private final JdbcClient owner = TestDatabase.owner();

  public Pharmacy pharmacy(String name) {
    var pharmacy = new Pharmacy(PharmacyId.of(UUID.randomUUID()), name);
    owner
        .sql("INSERT INTO pharmacy (id, name) VALUES (?, ?)")
        .params(pharmacy.id().value(), pharmacy.name())
        .update();
    return pharmacy;
  }

  public User user(Pharmacy pharmacy, String name, Set<Role> roles) {
    var user = new User(UserId.of(UUID.randomUUID()), pharmacy.id(), name, roles);

    owner
        .sql("INSERT INTO app_user (id, pharmacy_id, name) VALUES (?, ?, ?)")
        .params(user.id().value(), user.pharmacyId().value(), user.name())
        .update();

    for (Role role : user.roles()) {
      owner
          .sql("INSERT INTO app_user_role (pharmacy_id, user_id, role) VALUES (?, ?, ?)")
          .params(user.pharmacyId().value(), user.id().value(), role.name())
          .update();
    }

    return user;
  }

  /** A prescription with one PNG, of the pharmacy {@code registeredBy} works for. */
  public PrescriptionId prescription(User registeredBy, Instant registeredAt) {
    return prescription(
        registeredBy,
        registeredAt,
        List.of(
            new PrescriptionFile("receita.png", "image/png", new FileContent(TestFiles.png(64)))));
  }

  /**
   * A prescription of the pharmacy {@code registeredBy} works for, each file at its place in {@code
   * files}, counting from 0.
   */
  public PrescriptionId prescription(
      User registeredBy, Instant registeredAt, List<PrescriptionFile> files) {
    var prescription =
        new Prescription(
            PrescriptionId.of(UUID.randomUUID()),
            registeredBy.pharmacyId(),
            files,
            registeredAt,
            registeredBy.id());

    owner
        .sql(
            """
            INSERT INTO prescription (id, pharmacy_id, registered_at, registered_by)
            VALUES (?, ?, ?, ?)
            """)
        .params(
            prescription.id().value(),
            prescription.pharmacyId().value(),
            prescription.registeredAt().atOffset(ZoneOffset.UTC),
            prescription.registeredBy().value())
        .update();
    for (int position = 0; position < prescription.files().size(); position++) {
      PrescriptionFile file = prescription.files().get(position);
      owner
          .sql(
              """
              INSERT INTO prescription_file
                (pharmacy_id, prescription_id, position, name, media_type, content)
              VALUES (?, ?, ?, ?, ?, ?)
              """)
          .params(
              prescription.pharmacyId().value(),
              prescription.id().value(),
              position,
              file.name(),
              file.mediaType(),
              file.content().bytes())
          .update();
    }

    return prescription.id();
  }

  /** An order with no prescription, of the pharmacy {@code registeredBy} works for. */
  public Order order(
      User registeredBy, String patientName, String doctorName, Instant registeredAt) {
    return order(
        OrderId.of(UUID.randomUUID()), registeredBy, patientName, doctorName, registeredAt);
  }

  public Order order(
      OrderId id, User registeredBy, String patientName, String doctorName, Instant registeredAt) {
    return insert(
        new Order(
            id,
            registeredBy.pharmacyId(),
            patientName,
            doctorName,
            Optional.empty(),
            registeredAt,
            registeredBy.id()));
  }

  /**
   * An order registered from {@code prescriptionId}, of the pharmacy {@code registeredBy} works
   * for.
   */
  public Order order(
      User registeredBy,
      String patientName,
      String doctorName,
      PrescriptionId prescriptionId,
      Instant registeredAt) {
    return insert(
        new Order(
            OrderId.of(UUID.randomUUID()),
            registeredBy.pharmacyId(),
            patientName,
            doctorName,
            Optional.of(prescriptionId),
            registeredAt,
            registeredBy.id()));
  }

  private Order insert(Order order) {
    owner
        .sql(
            """
            INSERT INTO app_order
              (id, pharmacy_id, patient_name, doctor_name, prescription_id, registered_at,
               registered_by)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """)
        .params(
            order.id().value(),
            order.pharmacyId().value(),
            order.patientName(),
            order.doctorName(),
            order.prescriptionId().map(PrescriptionId::value).orElse(null),
            // The driver infers no SQL type for an Instant.
            order.registeredAt().atOffset(ZoneOffset.UTC),
            order.registeredBy().value())
        .update();
    return order;
  }
}
