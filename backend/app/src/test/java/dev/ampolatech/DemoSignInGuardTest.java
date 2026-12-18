package dev.ampolatech;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.net.ConnectException;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataResourceNotFoundException;

/**
 * Each case boots the whole app with every bean lazy and a database nothing listens on, so only a
 * check made before any bean exists can stop the boot with the demo sign-in's message, and a boot
 * the check lets through stops when it first connects to the database. The demo profile imports its
 * passwords from /run/secrets/, which a test machine lacks, so each case but the one about that
 * folder lets the start go on without it.
 */
@DisplayName("The demo sign-in")
class DemoSignInGuardTest {

  @ParameterizedTest(name = "active profile {0}")
  @ValueSource(strings = {"local", "demo"})
  @DisplayName("should let the start reach the database under the local or the demo profile alone")
  void should_let_the_start_reach_the_database_under_the_local_or_the_demo_profile_alone(
      String profile) {
    Throwable thrown = catchThrowable(() -> start(profile));

    assertThat(thrown).hasRootCauseInstanceOf(ConnectException.class);
  }

  @Test
  @DisplayName("should refuse to start under the demo profile without its password files")
  void should_refuse_to_start_under_the_demo_profile_without_its_password_files() {
    Throwable thrown =
        catchThrowable(() ->
            SpringApplication.run(
                    AmpolaTechApplication.class,
                    "--spring.profiles.active=demo",
                    "--spring.main.lazy-initialization=true",
                    "--server.port=0")
                .close());

    assertThat(thrown)
        .isInstanceOf(ConfigDataResourceNotFoundException.class)
        .hasMessageContaining("configtree:/run/secrets/");
  }

  @ParameterizedTest(name = "active profiles {1}")
  @CsvSource(
      delimiter = '|',
      value = {"''         | []", "production | [production]"})
  @DisplayName("should refuse to start when turned on outside the local and demo profiles")
  void should_refuse_to_start_when_turned_on_outside_the_local_and_demo_profiles(
      String profiles, String printedProfiles) {
    Throwable thrown =
        catchThrowable(() -> start(profiles, "--ampolatech.sign-in.demo.enabled=true"));

    assertThat(thrown)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage(
            "The demo sign-in runs only under one active profile, local or demo,"
                + " and the active profiles are "
                + printedProfiles);
  }

  @ParameterizedTest(name = "active profiles {1}")
  @CsvSource(
      delimiter = '|',
      value = {
        "local,production | [local, production]",
        "demo,production  | [demo, production]",
        "local,demo       | [local, demo]"
      })
  @DisplayName("should refuse to start when another profile is active beside the local or demo one")
  void should_refuse_to_start_when_another_profile_is_active_beside_the_local_or_demo_one(
      String profiles, String printedProfiles) {
    Throwable thrown = catchThrowable(() -> start(profiles));

    assertThat(thrown)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage(
            "The demo sign-in runs only under one active profile, local or demo,"
                + " and the active profiles are "
                + printedProfiles);
  }

  private static void start(String profiles, String... moreArguments) {
    String[] arguments =
        Stream.concat(
                Stream.of(
                    "--spring.profiles.active=" + profiles,
                    "--spring.config.on-not-found=ignore",
                    "--spring.main.lazy-initialization=true",
                    "--spring.datasource.url=jdbc:postgresql://127.0.0.1:1/ampolatech",
                    "--server.port=0"),
                Stream.of(moreArguments))
            .toArray(String[]::new);
    SpringApplication.run(AmpolaTechApplication.class, arguments).close();
  }
}
