package dev.ampolatech.adapter.out.detection.tika;

import dev.ampolatech.domain.FileContent;
import dev.ampolatech.port.out.MediaTypeDetectionPort;
import org.apache.tika.Tika;
import org.springframework.stereotype.Component;

@Component
class MediaTypeTikaDetector implements MediaTypeDetectionPort {

  private final Tika tika = new Tika();

  // Tika gets the bytes alone. Given a file's name too, it answers from the name where the bytes
  // show nothing.
  @Override
  public String detect(FileContent content) {
    return tika.detect(content.bytes());
  }
}
