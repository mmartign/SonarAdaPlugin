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

import java.util.List;
import org.sonar.api.PropertyType;
import org.sonar.api.config.PropertyDefinition;

public final class AdaProperties {

  public static final String CATEGORY = "Ada";
  public static final String FILE_SUFFIXES_KEY = "sonar.ada.file.suffixes";
  public static final String DEFAULT_FILE_SUFFIXES = ".adb,.ads,.ada";
  public static final String[] DEFAULT_FILE_SUFFIXES_ARRAY = {".adb", ".ads", ".ada"};

  public static final String LIBADALANG_FAIL_ON_ERROR_KEY = "sonar.ada.libadalang.failOnError";

  public static final String ADACONTROL_ENABLED_KEY = "sonar.ada.adacontrol.enabled";
  public static final String ADACONTROL_EXECUTABLE_KEY = "sonar.ada.adacontrol.executable";
  public static final String ADACONTROL_RULES_FILE_KEY = "sonar.ada.adacontrol.rulesFile";
  public static final String ADACONTROL_PROJECT_FILE_KEY = "sonar.ada.adacontrol.projectFile";
  public static final String ADACONTROL_EXTRA_ARGS_KEY = "sonar.ada.adacontrol.extraArgs";
  public static final String ADACONTROL_REPORT_PATHS_KEY = "sonar.ada.adacontrol.reportPaths";
  public static final String ADACONTROL_TIMEOUT_SECONDS_KEY = "sonar.ada.adacontrol.timeoutSeconds";
  public static final String ADACONTROL_FAIL_ON_ERROR_KEY = "sonar.ada.adacontrol.failOnError";

  public static final String ADALANG_ANALYZER_ENABLED_KEY = "sonar.ada.adalang.enabled";
  public static final String ADALANG_ANALYZER_EXECUTABLE_KEY = "sonar.ada.adalang.executable";
  public static final String ADALANG_ANALYZER_PRESET_KEY = "sonar.ada.adalang.preset";
  public static final String ADALANG_ANALYZER_CHECKS_KEY = "sonar.ada.adalang.checks";
  public static final String ADALANG_ANALYZER_PROJECT_FILE_KEY = "sonar.ada.adalang.projectFile";
  public static final String ADALANG_ANALYZER_GNATPROVE_LOG_PATHS_KEY = "sonar.ada.adalang.gnatproveLogPaths";
  public static final String ADALANG_ANALYZER_EXTRA_ARGS_KEY = "sonar.ada.adalang.extraArgs";
  public static final String ADALANG_ANALYZER_REPORT_PATHS_KEY = "sonar.ada.adalang.reportPaths";
  public static final String ADALANG_ANALYZER_TIMEOUT_SECONDS_KEY = "sonar.ada.adalang.timeoutSeconds";
  public static final String ADALANG_ANALYZER_FAIL_ON_ERROR_KEY = "sonar.ada.adalang.failOnError";

  public static final String GNATTEST_REPORT_PATHS_KEY = "sonar.ada.gnattest.reportPaths";
  public static final String GNATTEST_FAIL_ON_ERROR_KEY = "sonar.ada.gnattest.failOnError";

  private AdaProperties() {
  }

  public static List<PropertyDefinition> definitions() {
    return List.of(
      PropertyDefinition.builder(FILE_SUFFIXES_KEY)
        .name("Ada file suffixes")
        .description("Comma-separated list of file suffixes that should be analyzed as Ada.")
        .category(CATEGORY)
        .defaultValue(DEFAULT_FILE_SUFFIXES)
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(LIBADALANG_FAIL_ON_ERROR_KEY)
        .name("Fail analysis when Libadalang cannot be loaded")
        .description("Fail the Sonar scan when the native Libadalang libraries cannot be loaded on the scanner machine. "
          + "When disabled, the built-in rules, metrics, highlighting, and duplication detection are skipped with a warning, "
          + "and issues that the built-in rules raised in earlier scans are closed.")
        .category(CATEGORY)
        .subCategory("Libadalang")
        .defaultValue("true")
        .type(PropertyType.BOOLEAN)
        .build(),
      PropertyDefinition.builder(ADACONTROL_ENABLED_KEY)
        .name("Run AdaControl")
        .description("Run the external AdaControl analyzer during Ada analysis. AdaControl must be installed on the scanner machine.")
        .category(CATEGORY)
        .subCategory("AdaControl")
        .defaultValue("false")
        .type(PropertyType.BOOLEAN)
        .build(),
      PropertyDefinition.builder(ADACONTROL_EXECUTABLE_KEY)
        .name("AdaControl executable")
        .description("Path to the AdaControl executable. Use an absolute path when adactl is not on PATH.")
        .category(CATEGORY)
        .subCategory("AdaControl")
        .defaultValue("adactl")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADACONTROL_RULES_FILE_KEY)
        .name("AdaControl rules file")
        .description("Optional AdaControl .aru command file passed with -f.")
        .category(CATEGORY)
        .subCategory("AdaControl")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADACONTROL_PROJECT_FILE_KEY)
        .name("AdaControl project file")
        .description("Optional GNAT .gpr project file passed with -p.")
        .category(CATEGORY)
        .subCategory("AdaControl")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADACONTROL_EXTRA_ARGS_KEY)
        .name("AdaControl extra arguments")
        .description("Additional command-line arguments appended after input files, for example ASIS options after --.")
        .category(CATEGORY)
        .subCategory("AdaControl")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADACONTROL_REPORT_PATHS_KEY)
        .name("AdaControl report paths")
        .description("Comma-separated paths to pre-generated AdaControl CSV reports to import. Reports should contain file,line,column,key,label,rule,message fields.")
        .category(CATEGORY)
        .subCategory("AdaControl")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADACONTROL_TIMEOUT_SECONDS_KEY)
        .name("AdaControl timeout")
        .description("Maximum number of seconds to wait for adactl when running it from the scanner.")
        .category(CATEGORY)
        .subCategory("AdaControl")
        .defaultValue("300")
        .type(PropertyType.INTEGER)
        .build(),
      PropertyDefinition.builder(ADACONTROL_FAIL_ON_ERROR_KEY)
        .name("Fail analysis on AdaControl execution errors")
        .description("Fail the Sonar scan when adactl cannot be started, times out, or exits with an execution error. Violation exit codes do not fail the scan.")
        .category(CATEGORY)
        .subCategory("AdaControl")
        .defaultValue("true")
        .type(PropertyType.BOOLEAN)
        .build(),
      PropertyDefinition.builder(ADALANG_ANALYZER_ENABLED_KEY)
        .name("Run Spazio IT AdaLang Analyzer")
        .description("Run the external adalang_analyzer executable during Ada analysis.")
        .category(CATEGORY)
        .subCategory("AdaLang Analyzer")
        .defaultValue("false")
        .type(PropertyType.BOOLEAN)
        .build(),
      PropertyDefinition.builder(ADALANG_ANALYZER_EXECUTABLE_KEY)
        .name("AdaLang Analyzer executable")
        .description("Path to adalang_analyzer. Use an absolute path when it is not on PATH.")
        .category(CATEGORY)
        .subCategory("AdaLang Analyzer")
        .defaultValue("adalang_analyzer")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADALANG_ANALYZER_PRESET_KEY)
        .name("AdaLang Analyzer preset")
        .description("Optional adalang_analyzer preset: recommended, spark, verify, automotive, do178c=<A|B|C|D>, or, "
          + "with AdaLang Analyzer 1.19.0 and later, profile=bug-risk, profile=style or profile=bug-risk,style. "
          + "verify runs the bounded scalar verification that classifies proof obligations as proved safe, "
          + "definite error, or unproved. When neither a preset nor checks are set, adalang_analyzer is run with "
          + "--recommended, unless an adalang_analyzer.cfg file at the project root selects the analysis.")
        .category(CATEGORY)
        .subCategory("AdaLang Analyzer")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADALANG_ANALYZER_CHECKS_KEY)
        .name("AdaLang Analyzer checks")
        .description("Optional comma-separated check names passed to adalang_analyzer with -checks=. "
          + "Combined with a preset, the list refines it, for example -No_Goto to disable one of its checks.")
        .category(CATEGORY)
        .subCategory("AdaLang Analyzer")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADALANG_ANALYZER_PROJECT_FILE_KEY)
        .name("AdaLang Analyzer project file")
        .description("Optional project file passed with -P: a GNAT .gpr project or, with AdaLang Analyzer 1.17.0 "
          + "and later, an ObjectAda .prj project. Its sources are analyzed together with the Ada files indexed by "
          + "Sonar, and a .gpr project's configuration pragmas (such as SPARK_Mode) are taken into account.")
        .category(CATEGORY)
        .subCategory("AdaLang Analyzer")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADALANG_ANALYZER_GNATPROVE_LOG_PATHS_KEY)
        .name("AdaLang Analyzer GNATprove log paths")
        .description("Optional comma-separated paths to logs of a 'gnatprove --report=all --output=oneline' run on the "
          + "same sources, each passed with --gnatprove-log=. Requires the verify preset. The analyzer sets GNATprove's "
          + "verdict beside each of its own proof obligations without changing them, and the verdict is shown in the "
          + "message of the issue. GNATprove is a separate tool of AdaCore that is neither bundled nor run.")
        .category(CATEGORY)
        .subCategory("AdaLang Analyzer")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADALANG_ANALYZER_EXTRA_ARGS_KEY)
        .name("AdaLang Analyzer extra arguments")
        .description("Additional command-line arguments passed before the input files, for example "
          + "-XBUILD_MODE=release, -complexity-threshold=15, or --baseline=adalang.baseline. With AdaLang Analyzer "
          + "1.19.0 and later, --ada-version=83 sets the edition of Ada of the sources that name none, and "
          + "--changed-since=origin/main --style-scope=changed-lines,ada2012 keeps a finding of the style profile only "
          + "on a line changed since that revision or in a source of Ada 2012 or later; git runs in the project "
          + "base directory, and the checkout needs the history back to that revision. "
          + "Do not pass --format, --output, or -q: the plugin reads the analyzer's verbose text output.")
        .category(CATEGORY)
        .subCategory("AdaLang Analyzer")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADALANG_ANALYZER_REPORT_PATHS_KEY)
        .name("AdaLang Analyzer report paths")
        .description("Comma-separated paths to pre-generated AdaLang Analyzer reports, in console-text, JSON, or SARIF format "
          + "(the formats adalang_analyzer itself produces), or in the legacy semicolon-separated CSV/CSVX format shared with AdaControl.")
        .category(CATEGORY)
        .subCategory("AdaLang Analyzer")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(ADALANG_ANALYZER_TIMEOUT_SECONDS_KEY)
        .name("AdaLang Analyzer timeout")
        .description("Maximum number of seconds to wait for adalang_analyzer.")
        .category(CATEGORY)
        .subCategory("AdaLang Analyzer")
        .defaultValue("300")
        .type(PropertyType.INTEGER)
        .build(),
      PropertyDefinition.builder(ADALANG_ANALYZER_FAIL_ON_ERROR_KEY)
        .name("Fail analysis on AdaLang Analyzer execution errors")
        .description("Fail the Sonar scan when adalang_analyzer cannot start, times out, or exits with an internal error. "
          + "Problems reading or parsing a configured report (missing, empty, corrupted, or inconsistent) are always logged as a warning and skipped, never fail the scan.")
        .category(CATEGORY)
        .subCategory("AdaLang Analyzer")
        .defaultValue("true")
        .type(PropertyType.BOOLEAN)
        .build(),
      PropertyDefinition.builder(GNATTEST_REPORT_PATHS_KEY)
        .name("GNATtest report paths")
        .description("Comma-separated paths to GNATtest text reports or AUnit JUnit/XML reports to import.")
        .category(CATEGORY)
        .subCategory("GNATtest")
        .type(PropertyType.STRING)
        .build(),
      PropertyDefinition.builder(GNATTEST_FAIL_ON_ERROR_KEY)
        .name("Fail analysis on GNATtest report errors")
        .description("Fail the Sonar scan when a configured GNATtest report cannot be read or parsed.")
        .category(CATEGORY)
        .subCategory("GNATtest")
        .defaultValue("true")
        .type(PropertyType.BOOLEAN)
        .build()
    );
  }
}
