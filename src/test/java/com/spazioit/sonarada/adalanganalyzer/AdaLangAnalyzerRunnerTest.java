/*
 * Copyright (C) 2026 Spazio IT
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.spazioit.sonarada.adalanganalyzer;

import static org.assertj.core.api.Assertions.assertThat;

import com.spazioit.sonarada.AdaProperties;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.sonar.api.batch.fs.FileSystem;
import org.sonar.api.batch.fs.InputFile;
import org.sonar.api.config.Configuration;

class AdaLangAnalyzerRunnerTest {

  @Test
  void fallsBackToRecommendedWhenNothingSelectsTheAnalysis(@TempDir Path projectDirectory) {
    assertThat(command(projectDirectory, Map.of()))
      .containsExactly("adalang_analyzer", "-v", "--recommended", "/project/src/a.adb", "/project/src/b.adb");
  }

  @Test
  void passesTheConfiguredPreset(@TempDir Path projectDirectory) {
    assertThat(command(projectDirectory, Map.of(AdaProperties.ADALANG_ANALYZER_PRESET_KEY, "verify")))
      .startsWith("adalang_analyzer", "-v", "--verify", "/project/src/a.adb");
    assertThat(command(projectDirectory, Map.of(AdaProperties.ADALANG_ANALYZER_PRESET_KEY, " --do178c=B ")))
      .startsWith("adalang_analyzer", "-v", "--do178c=B", "/project/src/a.adb");
  }

  @Test
  void passesChecksAloneWithoutAPreset(@TempDir Path projectDirectory) {
    assertThat(command(projectDirectory, Map.of(AdaProperties.ADALANG_ANALYZER_CHECKS_KEY, "No_Goto,Division_By_Zero")))
      .startsWith("adalang_analyzer", "-v", "-checks=No_Goto,Division_By_Zero", "/project/src/a.adb");
  }

  @Test
  void passesChecksAfterThePresetTheyRefine(@TempDir Path projectDirectory) {
    // A preset resets every check, so -checks= given before it would be discarded.
    assertThat(command(projectDirectory, Map.of(
      AdaProperties.ADALANG_ANALYZER_PRESET_KEY, "verify",
      AdaProperties.ADALANG_ANALYZER_CHECKS_KEY, "-Missing_Depends_Contract")))
      .startsWith("adalang_analyzer", "-v", "--verify", "-checks=-Missing_Depends_Contract", "/project/src/a.adb");
  }

  @Test
  void leavesTheSelectionToAProjectConfigFile(@TempDir Path projectDirectory) throws IOException {
    // The analyzer reads the config file's flags before the command line, so a
    // --recommended added here would reset a --verify the file selected.
    Files.writeString(projectDirectory.resolve(AdaLangAnalyzerConfiguration.CONFIG_FILE_NAME), "--verify\n");

    assertThat(command(projectDirectory, Map.of()))
      .containsExactly("adalang_analyzer", "-v", "/project/src/a.adb", "/project/src/b.adb");
    assertThat(command(projectDirectory, Map.of(AdaProperties.ADALANG_ANALYZER_PRESET_KEY, "spark")))
      .startsWith("adalang_analyzer", "-v", "--spark", "/project/src/a.adb");
    assertThat(command(projectDirectory, Map.of(AdaProperties.ADALANG_ANALYZER_EXTRA_ARGS_KEY, "--no-config")))
      .startsWith("adalang_analyzer", "-v", "--recommended", "--no-config", "/project/src/a.adb");
  }

  @Test
  void leavesTheSelectionToAnExplicitConfigFile(@TempDir Path projectDirectory) {
    assertThat(command(projectDirectory, Map.of(AdaProperties.ADALANG_ANALYZER_EXTRA_ARGS_KEY, "--config=ci/adalang.cfg")))
      .startsWith("adalang_analyzer", "-v", "--config=ci/adalang.cfg", "/project/src/a.adb");
  }

  @Test
  void passesProjectFileAndExtraArgumentsBeforeTheInputFiles(@TempDir Path projectDirectory) {
    assertThat(command(projectDirectory, Map.of(
      AdaProperties.ADALANG_ANALYZER_EXECUTABLE_KEY, "/opt/bin/adalang_analyzer",
      AdaProperties.ADALANG_ANALYZER_PRESET_KEY, "verify",
      AdaProperties.ADALANG_ANALYZER_PROJECT_FILE_KEY, "my_project.gpr",
      AdaProperties.ADALANG_ANALYZER_EXTRA_ARGS_KEY, "-XBUILD_MODE=release -complexity-threshold=15")))
      .containsExactly(
        "/opt/bin/adalang_analyzer", "-v", "--verify",
        "-P" + projectDirectory.resolve("my_project.gpr"),
        "-XBUILD_MODE=release", "-complexity-threshold=15",
        "/project/src/a.adb", "/project/src/b.adb");
  }

  @Test
  void passesEachGnatproveLogResolvedAgainstTheProjectDirectory(@TempDir Path projectDirectory) {
    // --gnatprove-log is repeatable: the flow and the proof run of one project, for instance.
    Path absoluteLog = projectDirectory.resolveSibling("proof.log").toAbsolutePath().normalize();

    assertThat(command(projectDirectory, Map.of(
      AdaProperties.ADALANG_ANALYZER_PRESET_KEY, "verify",
      AdaProperties.ADALANG_ANALYZER_PROJECT_FILE_KEY, "my_project.gpr",
      AdaProperties.ADALANG_ANALYZER_GNATPROVE_LOG_PATHS_KEY, " build/flow.log, " + absoluteLog + " ",
      AdaProperties.ADALANG_ANALYZER_EXTRA_ARGS_KEY, "-XBUILD_MODE=release")))
      .containsExactly(
        "adalang_analyzer", "-v", "--verify",
        "-P" + projectDirectory.resolve("my_project.gpr"),
        "--gnatprove-log=" + projectDirectory.resolve("build/flow.log"),
        "--gnatprove-log=" + absoluteLog,
        "-XBUILD_MODE=release",
        "/project/src/a.adb", "/project/src/b.adb");
  }

  @Test
  void passesAnObjectAdaProjectFileAsAGnatOneIs(@TempDir Path projectDirectory) {
    // AdaLang Analyzer 1.17.0 reads the .prj file the ObjectAda IDE saves, given with -P.
    assertThat(command(projectDirectory, Map.of(
      AdaProperties.ADALANG_ANALYZER_PRESET_KEY, "recommended",
      AdaProperties.ADALANG_ANALYZER_PROJECT_FILE_KEY, "legacy/legacy.prj")))
      .containsExactly(
        "adalang_analyzer", "-v", "--recommended",
        "-P" + projectDirectory.resolve("legacy/legacy.prj"),
        "/project/src/a.adb", "/project/src/b.adb");
  }

  @Test
  void passesNoGnatproveLogUnlessOneIsConfigured(@TempDir Path projectDirectory) {
    assertThat(command(projectDirectory, Map.of(AdaProperties.ADALANG_ANALYZER_PRESET_KEY, "verify")))
      .noneMatch(argument -> argument.startsWith("--gnatprove-log"));
  }

  @Test
  void passesCheckParametersForTheCodingStandardChecks(@TempDir Path projectDirectory) {
    // The opt-in coding-standard checks belong to no preset and take their limits and
    // conventions from -rule-param, which travels through the extra arguments.
    assertThat(command(projectDirectory, Map.of(
      AdaProperties.ADALANG_ANALYZER_PRESET_KEY, "recommended",
      AdaProperties.ADALANG_ANALYZER_CHECKS_KEY, "Identifier_Casing,Maximum_Subprogram_Lines,Forbidden_Attribute",
      AdaProperties.ADALANG_ANALYZER_EXTRA_ARGS_KEY,
      "-rule-param=Identifier_Casing.type=mixed -rule-param=Maximum_Subprogram_Lines.n=200 "
        + "-rule-param=Forbidden_Attribute.forbidden=Address,Unchecked_Access")))
      .containsExactly(
        "adalang_analyzer", "-v", "--recommended",
        "-checks=Identifier_Casing,Maximum_Subprogram_Lines,Forbidden_Attribute",
        "-rule-param=Identifier_Casing.type=mixed",
        "-rule-param=Maximum_Subprogram_Lines.n=200",
        "-rule-param=Forbidden_Attribute.forbidden=Address,Unchecked_Access",
        "/project/src/a.adb", "/project/src/b.adb");
  }

  @Test
  @DisabledOnOs(OS.WINDOWS)
  void endsTheProcessesOfAnAnalyzerThatTimesOut(@TempDir Path projectDirectory) throws Exception {
    // A stand-in for an analyzer that outlasts the timeout and runs a process of its own, as
    // AdaLang Analyzer does with --jobs (its workers) and with --verify (its solvers).
    Path childPid = projectDirectory.resolve("child.pid");
    Path analyzer = projectDirectory.resolve("analyzer.sh");
    Files.writeString(analyzer, "#!/bin/sh\nsleep 60 &\necho $! > '" + childPid + "'\nwait\n");
    assertThat(analyzer.toFile().setExecutable(true)).isTrue();
    Optional<ProcessHandle> child = Optional.empty();
    try {
      AdaLangAnalyzerExecutionResult result = new AdaLangAnalyzerRunner().run(
        new AdaLangAnalyzerConfiguration(settings(Map.of(
          AdaProperties.ADALANG_ANALYZER_EXECUTABLE_KEY, analyzer.toString(),
          AdaProperties.ADALANG_ANALYZER_TIMEOUT_SECONDS_KEY, "1")), fileSystem(projectDirectory)),
        projectDirectory,
        List.of(inputFile("/project/src/a.adb")));

      assertThat(result.timedOut()).isTrue();
      child = ProcessHandle.of(Long.parseLong(Files.readString(childPid).trim()));
      if (child.isPresent()) {
        child.get().onExit().get(10, TimeUnit.SECONDS);
      }
      assertThat(child.map(ProcessHandle::isAlive).orElse(false)).isFalse();
    } finally {
      child.ifPresent(ProcessHandle::destroyForcibly);
    }
  }

  private static List<String> command(Path baseDir, Map<String, String> values) {
    return AdaLangAnalyzerRunner.buildCommand(
      new AdaLangAnalyzerConfiguration(settings(values), fileSystem(baseDir)),
      List.of(inputFile("/project/src/b.adb"), inputFile("/project/src/a.adb")));
  }

  private static InputFile inputFile(String absolutePath) {
    return (InputFile) Proxy.newProxyInstance(
      InputFile.class.getClassLoader(),
      new Class<?>[] {InputFile.class},
      (proxy, method, arguments) -> switch (method.getName()) {
        case "absolutePath" -> absolutePath;
        case "toString" -> absolutePath;
        case "hashCode" -> System.identityHashCode(proxy);
        case "equals" -> proxy == arguments[0];
        default -> throw new UnsupportedOperationException(method.getName());
      });
  }

  private static Configuration settings(Map<String, String> values) {
    Map<String, String> copy = new HashMap<>(values);
    return (Configuration) Proxy.newProxyInstance(
      Configuration.class.getClassLoader(),
      new Class<?>[] {Configuration.class},
      (proxy, method, arguments) -> switch (method.getName()) {
        case "get" -> Optional.ofNullable(copy.get(arguments[0]));
        case "getBoolean" -> Optional.ofNullable(copy.get(arguments[0])).map(Boolean::parseBoolean);
        case "getInt" -> Optional.ofNullable(copy.get(arguments[0])).map(Integer::parseInt);
        case "hasKey" -> copy.containsKey(arguments[0]);
        case "toString" -> "AdaLangAnalyzerRunnerTest.Configuration";
        case "hashCode" -> System.identityHashCode(proxy);
        case "equals" -> proxy == arguments[0];
        default -> throw new UnsupportedOperationException(method.getName());
      });
  }

  private static FileSystem fileSystem(Path directory) {
    return (FileSystem) Proxy.newProxyInstance(
      FileSystem.class.getClassLoader(),
      new Class<?>[] {FileSystem.class},
      (proxy, method, arguments) -> switch (method.getName()) {
        case "baseDir" -> directory.toFile();
        case "toString" -> "AdaLangAnalyzerRunnerTest.FileSystem";
        case "hashCode" -> System.identityHashCode(proxy);
        case "equals" -> proxy == arguments[0];
        default -> throw new UnsupportedOperationException(method.getName());
      });
  }
}
