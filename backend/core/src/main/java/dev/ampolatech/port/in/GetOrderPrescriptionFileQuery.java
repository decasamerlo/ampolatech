package dev.ampolatech.port.in;

import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.OrderId;
import dev.ampolatech.domain.PrescriptionFile;

public interface GetOrderPrescriptionFileQuery {

  /**
   * The file at {@code position} among the files of the prescription the order was registered from,
   * counting from 0, content included. It throws a {@link dev.ampolatech.domain.NotFoundException}
   * when the actor's pharmacy has no order with the id, when the order has no prescription, and
   * when the prescription has no file at the position.
   */
  PrescriptionFile getOrderPrescriptionFile(Actor actor, OrderId orderId, int position);
}
