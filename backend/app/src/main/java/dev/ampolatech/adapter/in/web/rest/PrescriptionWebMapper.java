package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.model.PrescriptionDto;
import dev.ampolatech.adapter.in.web.rest.model.PrescriptionFileDto;
import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.Prescription;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.domain.PrescriptionId;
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

  PrescriptionDto toDto(Prescription prescription) {
    return toDto(
        prescription.id(), prescription.files().stream().map(PrescriptionFile::name).toList());
  }

  /** A prescription by its id and its files' names, in their order. */
  PrescriptionDto toDto(PrescriptionId id, List<String> fileNames) {
    return new PrescriptionDto(
        id.value(), fileNames.stream().map(PrescriptionFileDto::new).toList());
  }
}
