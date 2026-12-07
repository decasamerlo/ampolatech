package dev.ampolatech.port.out;

import dev.ampolatech.domain.FileContent;

public interface MediaTypeDetectionPort {

  /**
   * The media type the content shows, such as {@code image/png}, whatever it is: which types an
   * operation takes is the domain's rule. It reads the content alone, so a file's name and the type
   * its sender declared change nothing.
   */
  String detect(FileContent content);
}
