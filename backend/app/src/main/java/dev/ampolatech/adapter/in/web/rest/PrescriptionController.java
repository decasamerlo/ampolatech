package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.api.PrescriptionsApi;
import dev.ampolatech.adapter.in.web.rest.model.PrescriptionDto;
import dev.ampolatech.domain.CurrentActor;
import dev.ampolatech.port.in.RegisterPrescriptionUseCase;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class PrescriptionController implements PrescriptionsApi {

  private final CurrentActor currentActor;
  private final RegisterPrescriptionUseCase registerPrescription;
  private final PrescriptionWebMapper mapper;

  @Override
  public ResponseEntity<PrescriptionDto> registerPrescription(List<MultipartFile> files) {
    RegisterPrescriptionUseCase.Command command = mapper.toCommand(currentActor.get(), files);

    RegisterPrescriptionUseCase.Result registered =
        registerPrescription.registerPrescription(command);

    return ResponseEntity.status(HttpStatus.CREATED)
        .contentType(MediaType.APPLICATION_JSON)
        .body(mapper.toDto(registered.prescription()));
  }
}
