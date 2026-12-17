package dev.ampolatech.domain;

import java.util.Optional;

/**
 * The actor of the current request (ADR 0004). The pharmacy a request acts for is the actor's,
 * never one the request names (ADR 0003). Application code never asks for it: a driving port
 * receives the actor as a parameter, or inside its command.
 */
public interface CurrentActor {

  /** The actor, or an empty {@code Optional} with nobody signed in. It never throws for that. */
  Optional<Actor> find();

  /** The actor. It never returns null: with nobody signed in, it throws. */
  default Actor get() {
    return find().orElseThrow(() -> new IllegalStateException("Nobody is signed in"));
  }
}
