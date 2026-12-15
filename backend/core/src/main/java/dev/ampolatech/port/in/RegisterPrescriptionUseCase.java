package dev.ampolatech.port.in;

import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.Prescription;
import java.util.List;
import java.util.Objects;

public interface RegisterPrescriptionUseCase {

  /**
   * Registers a prescription for the actor's pharmacy, with its files in the order given. It
   * refuses an actor whose roles don't grant {@link
   * dev.ampolatech.domain.Permission#REGISTER_PRESCRIPTION} with a {@link
   * dev.ampolatech.domain.PermissionDeniedException}, before it reads the files. It refuses the
   * first file that breaks a rule with an {@link dev.ampolatech.domain.InvalidInputException} that
   * names the file by its position among {@link Command#files()}. Refused, it registers nothing.
   */
  Result registerPrescription(Command command);

  /** {@code files} is an unmodifiable copy of the list given. */
  record Command(Actor actor, List<File> files) {

    public Command {
      Objects.requireNonNull(actor, "actor must not be null");
      Objects.requireNonNull(files, "files must not be null");
      // List.copyOf also refuses a null file.
      files = List.copyOf(files);
    }

    /**
     * A file as it arrived: its name and its bytes, whatever they are. The array isn't copied here:
     * the domain copies it when it takes the file.
     */
    public record File(String name, byte[] bytes) {

      public File {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(bytes, "bytes must not be null");
      }
    }
  }

  record Result(Prescription prescription) {}
}
