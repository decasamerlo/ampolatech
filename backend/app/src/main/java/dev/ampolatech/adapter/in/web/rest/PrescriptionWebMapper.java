package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.model.PrescriptionDto;
import dev.ampolatech.domain.Actor;
import dev.ampolatech.port.in.RegisterPrescriptionUseCase;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
class PrescriptionWebMapper {

  /** Each file keeps the name it was sent with. The type its part declares is left unread. */
  RegisterPrescriptionUseCase.Command toCommand(Actor actor, List<MultipartFile> files) {
    return new RegisterPrescriptionUseCase.Command(
        actor, files.stream().map(PrescriptionWebMapper::toFile).toList());
  }

  private static RegisterPrescriptionUseCase.Command.File toFile(MultipartFile file) {
    try {
      return new RegisterPrescriptionUseCase.Command.File(
          file.getOriginalFilename(), file.getBytes());
    } catch (IOException exception) {
      throw new UncheckedIOException("Could not read an uploaded file", exception);
    }
  }

  PrescriptionDto toDto(RegisterPrescriptionUseCase.Result registered) {
    return new PrescriptionDto(registered.id().value());
  }
}
