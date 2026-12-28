/*
 * Copyright (C) 2026 Spazio IT
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.spazioit.sonarada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.spazioit.sonarada.analysis.LibadalangAnalyzer;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.sonar.api.batch.fs.FilePredicates;
import org.sonar.api.batch.fs.FileSystem;
import org.sonar.api.batch.fs.InputFile;
import org.sonar.api.batch.sensor.SensorContext;
import org.sonar.api.config.Configuration;

/** Tests what {@link AdaSensor} does when the native libraries cannot be loaded. */
class AdaSensorTest {

  private static final InputFile ADA_FILE = proxy(InputFile.class, (proxy, method, arguments) -> {
    throw new UnsupportedOperationException(method.getName());
  });

  private final List<String> warnings = new ArrayList<>();

  @Test
  void failsTheScanWithAClearMessageByDefault() {
    LinkageError error = new UnsatisfiedLinkError("no adalang_jni in java.library.path");

    assertThatThrownBy(() -> execute(failingWith(error), Optional.empty(), List.of(ADA_FILE)))
      .isInstanceOf(IllegalStateException.class)
      .hasCause(error)
      .hasMessageContaining("no adalang_jni in java.library.path")
      .hasMessageContaining(System.getProperty("java.library.path"))
      .hasMessageContaining("sonar.ada.libadalang.failOnError=false");
    assertThat(warnings).isEmpty();
  }

  @Test
  void givesTheReasonOfAFailedClassInitialization() {
    LinkageError error = new ExceptionInInitializerError(new IllegalStateException("native access denied"));

    assertThatThrownBy(() -> execute(failingWith(error), Optional.of(true), List.of(ADA_FILE)))
      .hasMessageContaining("native access denied");
  }

  @Test
  void skipsTheAnalysisWithAWarningWhenAskedTo() {
    // The context supports nothing that saves a result, so this also checks that none is saved.
    execute(failingWith(new UnsatisfiedLinkError("missing")), Optional.of(false), List.of(ADA_FILE));

    assertThat(warnings).singleElement().asString().contains("built-in Ada analysis was skipped");
  }

  @Test
  void doesNotLoadTheLibrariesWithoutAdaFiles() {
    execute(failingWith(new UnsatisfiedLinkError("missing")), Optional.empty(), List.of());

    assertThat(warnings).isEmpty();
  }

  private static Supplier<LibadalangAnalyzer> failingWith(LinkageError error) {
    return () -> {
      throw error;
    };
  }

  private void execute(Supplier<LibadalangAnalyzer> loader, Optional<Boolean> failOnError, List<InputFile> files) {
    Configuration configuration = proxy(Configuration.class, (proxy, method, arguments) -> {
      assertThat(method.getName()).isEqualTo("getBoolean");
      assertThat(arguments).containsExactly(AdaProperties.LIBADALANG_FAIL_ON_ERROR_KEY);
      return failOnError;
    });
    FilePredicates predicates = proxy(FilePredicates.class, (proxy, method, arguments) -> null);
    FileSystem fileSystem = proxy(FileSystem.class, (proxy, method, arguments) ->
      switch (method.getName()) {
        case "predicates" -> predicates;
        case "inputFiles" -> files;
        default -> throw new UnsupportedOperationException(method.getName());
      });
    SensorContext context = proxy(SensorContext.class, (proxy, method, arguments) ->
      switch (method.getName()) {
        case "config" -> configuration;
        case "fileSystem" -> fileSystem;
        default -> throw new UnsupportedOperationException(method.getName());
      });
    new AdaSensor(warnings::add, loader).execute(context);
  }

  private static <T> T proxy(Class<T> type, InvocationHandler handler) {
    return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
  }
}
