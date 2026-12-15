package dev.ampolatech.application;

import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.AuditTrail;
import dev.ampolatech.domain.FileContent;
import dev.ampolatech.domain.InvalidInputException;
import dev.ampolatech.domain.Permission;
import dev.ampolatech.domain.Prescription;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.domain.PrescriptionId;
import dev.ampolatech.port.in.RegisterPrescriptionUseCase;
import dev.ampolatech.port.out.MediaTypeDetectionPort;
import dev.ampolatech.port.out.PrescriptionRepositoryPort;
import java.time.Clock;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PrescriptionApplicationService implements RegisterPrescriptionUseCase {

  private final PrescriptionRepositoryPort prescriptions;
  private final MediaTypeDetectionPort mediaTypes;
  private final Clock clock;
  private final Supplier<PrescriptionId> ids;

  @Override
  public RegisterPrescriptionUseCase.Result registerPrescription(
      RegisterPrescriptionUseCase.Command command) {
    command.actor().requirePermission(Permission.REGISTER_PRESCRIPTION);

    Actor actor = command.actor();
    List<PrescriptionFile> files = filesOf(command);

    Prescription prescription =
        Prescription.create(
            ids.get(),
            actor.pharmacyId(),
            files,
            AuditTrail.created(clock.instant(), actor.userId()));
    prescriptions.save(prescription, actor.pharmacyId());

    return new RegisterPrescriptionUseCase.Result(prescription);
  }

  private List<PrescriptionFile> filesOf(RegisterPrescriptionUseCase.Command command) {
    List<RegisterPrescriptionUseCase.Command.File> files = command.files();
    return IntStream.range(0, files.size())
        .mapToObj(position -> fileAt(position, files.get(position)))
        .toList();
  }

  // A file's own types refuse it without knowing where it sits among the files, each naming the
  // component it refused. The refusal that leaves here names the file as the request does.
  private PrescriptionFile fileAt(int position, RegisterPrescriptionUseCase.Command.File file) {
    try {
      var content = new FileContent(file.bytes());
      return new PrescriptionFile(file.name(), mediaTypes.detect(content), content);
    } catch (InvalidInputException refused) {
      throw new InvalidInputException(Prescription.fileField(position), refused.code());
    }
  }
}
