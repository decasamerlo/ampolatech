package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CurrentActorTest {

  @Test
  @DisplayName("should get the actor it finds")
  void should_get_the_actor_it_finds() {
    var actor = new Actor(UserId.of(UUID.randomUUID()), PharmacyId.of(UUID.randomUUID()), Set.of());
    CurrentActor currentActor = () -> Optional.of(actor);

    assertThat(currentActor.get()).isEqualTo(actor);
  }

  @Test
  @DisplayName("should throw on get when it finds nobody signed in")
  void should_throw_on_get_when_it_finds_nobody_signed_in() {
    CurrentActor currentActor = Optional::empty;

    assertThatIllegalStateException().isThrownBy(currentActor::get);
  }
}
