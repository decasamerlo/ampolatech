package dev.ampolatech.port.in;

import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.Permission;
import dev.ampolatech.domain.Pharmacy;
import dev.ampolatech.domain.User;
import java.util.Set;

public interface GetSignedInUserQuery {

  /** The actor's user and pharmacy, and the permissions the actor's roles grant. */
  Result getSignedInUser(Actor actor);

  record Result(User user, Pharmacy pharmacy, Set<Permission> permissions) {}
}
