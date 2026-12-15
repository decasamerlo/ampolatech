package dev.ampolatech.port.in;

import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.PrescriptionId;
import dev.ampolatech.domain.User;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public interface RegisterOrderUseCase {

  /**
   * Registers an order for the actor's pharmacy. It refuses an actor whose roles don't grant {@link
   * dev.ampolatech.domain.Permission#REGISTER_ORDER} with a {@link
   * dev.ampolatech.domain.PermissionDeniedException}, before it reads the command's other inputs.
   * It refuses a blank name, and a prescription the pharmacy doesn't have, with an {@link
   * dev.ampolatech.domain.InvalidInputException}. Refused, it registers nothing.
   */
  Result registerOrder(Command command);

  record Command(
      Actor actor, String patientName, String doctorName, Optional<PrescriptionId> prescriptionId) {

    public Command {
      Objects.requireNonNull(actor, "actor must not be null");
      Objects.requireNonNull(patientName, "patientName must not be null");
      Objects.requireNonNull(doctorName, "doctorName must not be null");
      Objects.requireNonNull(prescriptionId, "prescriptionId must not be null");
    }
  }

  /**
   * {@code prescriptionFileNames} names the files of the prescription the order was registered
   * from, in their order, and is empty when the order has none.
   */
  record Result(Order order, User createdBy, List<String> prescriptionFileNames) {}
}
