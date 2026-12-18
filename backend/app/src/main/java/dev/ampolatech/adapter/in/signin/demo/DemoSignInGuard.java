package dev.ampolatech.adapter.in.signin.demo;

import java.util.Arrays;
import java.util.Set;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * Refuses to start the app with the demo sign-in unless one profile is active, local or demo. It
 * checks the environment before any bean exists, so a refused start runs no migration, the demo
 * seed included, and lazy initialization can't put the check off.
 */
// Last, after ConfigDataEnvironmentPostProcessor has loaded application-local.yml or
// application-demo.yml, so the check sees the demo sign-in turned on there.
@Order(Ordered.LOWEST_PRECEDENCE)
class DemoSignInGuard implements EnvironmentPostProcessor {

  private static final Set<String> DEMO_PROFILES = Set.of("local", "demo");

  @Override
  public void postProcessEnvironment(
      ConfigurableEnvironment environment, SpringApplication application) {
    if (!environment.getProperty(DemoSignInProperties.ENABLED, Boolean.class, false)) {
      return;
    }

    String[] activeProfiles = environment.getActiveProfiles();
    boolean oneDemoProfile =
        activeProfiles.length == 1 && DEMO_PROFILES.contains(activeProfiles[0]);
    if (!oneDemoProfile) {
      throw new IllegalStateException(
          "The demo sign-in runs only under one active profile, local or demo,"
              + " and the active profiles are "
              + Arrays.toString(activeProfiles));
    }
  }
}
