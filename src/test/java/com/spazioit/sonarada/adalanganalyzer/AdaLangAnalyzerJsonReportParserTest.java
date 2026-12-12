/*
 * Copyright (C) 2026 Spazio IT
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.spazioit.sonarada.adalanganalyzer;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AdaLangAnalyzerJsonReportParserTest {
  private final AdaLangAnalyzerJsonReportParser parser = new AdaLangAnalyzerJsonReportParser();

  @Test
  void parsesFindingsProofObligationsAndSummaryCounts() {
    String json = """
      {
        "version": "1.0",
        "analysisConfiguration": {
          "toolVersion": "1.0.0-rc1",
          "skippedChecks": 3
        },
        "filesScanned": 1,
        "newViolations": 2,
        "baselineMatches": 1,
        "proofSummary": {"scope": "bounded scalar checks", "total": 3, "provedSafe": 1, "definiteError": 1, "unproved": 1},
        "findings": [
          {"ruleId": "No_Goto", "message": "goto statements are forbidden", "explanation": "control flow becomes unstructured", \
      "evidence": "goto Finished;", "file": "/project/src/demo.adb", "line": 12, "column": 7, "severity": "Medium", \
      "quality": "Maintainability", "fingerprint": "abc123", "baseline": false},
          {"ruleId": "Division_By_Zero", "message": "division may fail", "explanation": "", "evidence": "", \
      "file": "/project/src/demo.adb", "line": 20, "column": 3, "severity": "High", "quality": "Reliability", \
      "fingerprint": "def456", "baseline": false},
          {"ruleId": "No_Pragma", "message": "already-accepted finding", "explanation": "", "evidence": "", \
      "file": "/project/src/demo.adb", "line": 1, "column": 1, "severity": "Low", "quality": "Maintainability", \
      "fingerprint": "ghi789", "baseline": true}
        ],
        "proofObligations": [
          {"id": "proof/v1/abc", "kind": "division-by-zero-check", "status": "definite-error", \
      "method": "static-evaluation", "file": "/project/src/demo.adb", "line": 20, "column": 3, "operation": "X / Y", \
      "assumptions": "", "abstractState": "Y = 0", "explanation": "divisor is always zero", "imprecisionSource": "", \
      "reasonCode": "constant-propagation", "blockingExpression": "X / Y", "inlinePath": "demo.adb:5 -> demo.adb:20", \
      "configurationId": ""},
          {"id": "proof/v1/def", "kind": "range-check", "status": "unproved", "method": "abstract-interpretation", \
      "file": "/project/src/demo.adb", "line": 30, "column": 5, "operation": "A(I)", "assumptions": "", \
      "abstractState": "", "explanation": "bound not established", "imprecisionSource": "loop widening", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": ""},
          {"id": "proof/v1/ghi", "kind": "index-check", "status": "proved-safe", "method": "flow-analysis", \
      "file": "/project/src/demo.adb", "line": 40, "column": 2, "operation": "B(J)", "assumptions": "", \
      "abstractState": "", "explanation": "", "imprecisionSource": "", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": ""}
        ]
      }
      """;

    Map<String, Object> root = AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json));
    AdaLangAnalyzerReport report = parser.parse(root);

    // The baseline:true finding is already accepted and must be excluded, matching how
    // console-text output hides baseline matches.
    assertThat(report.findings())
      .extracting(AdaLangAnalyzerFinding::ruleId)
      .containsExactly("No_Goto", "Division_By_Zero");

    AdaLangAnalyzerFinding first = report.findings().getFirst();
    assertThat(first.file()).isEqualTo("/project/src/demo.adb");
    assertThat(first.line()).isEqualTo(12);
    assertThat(first.column()).isEqualTo(7);
    assertThat(first.explanation()).isEqualTo("control flow becomes unstructured");
    assertThat(first.evidence()).isEqualTo("goto Finished;");
    assertThat(first.softwareQuality()).isEqualTo("Maintainability");
    assertThat(first.qualitySeverity()).isEqualTo("Medium");

    assertThat(report.proofObligations()).hasSize(3);
    AdaLangAnalyzerProofObligation definiteError = report.proofObligations().get(0);
    assertThat(definiteError.kind()).isEqualTo("division-by-zero-check");
    assertThat(definiteError.outcome()).isEqualTo("definite-error");
    assertThat(definiteError.isActionable()).isTrue();
    assertThat(definiteError.evidence()).isEqualTo("Y = 0");
    assertThat(definiteError.reasonCode()).isEqualTo("constant-propagation");
    assertThat(definiteError.blockingExpression()).isEqualTo("X / Y");
    assertThat(definiteError.inlinePath()).isEqualTo("demo.adb:5 -> demo.adb:20");
    assertThat(report.proofObligations().get(2).isActionable()).isFalse();

    assertThat(report.fileCount()).isEqualTo(1);
    assertThat(report.violationCount()).isEqualTo(2);
    assertThat(report.proofObligationCount()).isEqualTo(3);
    assertThat(report.skippedCheckCount()).isEqualTo(3);
  }

  @Test
  void toleratesMissingOptionalSections() {
    Map<String, Object> root = AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse("{\"findings\": []}"));

    AdaLangAnalyzerReport report = parser.parse(root);

    assertThat(report.findings()).isEmpty();
    assertThat(report.proofObligations()).isEmpty();
    assertThat(report.fileCount()).isEqualTo(-1);
    assertThat(report.violationCount()).isEqualTo(-1);
    assertThat(report.proofObligationCount()).isEqualTo(-1);
    assertThat(report.skippedCheckCount()).isEqualTo(-1);
  }

  @Test
  void importsAdaLangAnalyzer160ProofObligationShapes() {
    // Obligations copied verbatim from an AdaLang Analyzer 1.6.0 --verify JSON report:
    // the new branch-budget-exceeded reason code, a discriminant check proved safe by
    // the new static-constraint proof path and its definite-error sibling, and an
    // obligation of a subprogram whose analysis failed partway, which 1.6.0 reports as
    // unsupported (1.5.x reported unreachable).
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.6.0"},
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 4, "provedSafe": 1, "definiteError": 1, "unproved": 1, "unreachable": 0, "unsupported": 1},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/b632fd5101e68983", "kind": "loop-invariant-preservation", "status": "unproved", \
      "method": "abstract-interpretation", "file": "tests/verification_loop_branch_third_conditional_unsupported.adb", \
      "line": 14, "column": 10, "operation": "I >= 0 and then I <= 3 and then Y = X + I and then Extra >= 0", \
      "assumptions": "", "abstractState": "", "explanation": "the loop body does not establish invariant preservation", \
      "imprecisionSource": "the loop path has more independent conditionals than the branch budget folds", \
      "reasonCode": "branch-budget-exceeded", "blockingExpression": "X = 1", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/59b448246f406e5e", "kind": "discriminant-check", "status": "proved-safe", \
      "method": "static-evaluation", "file": "tests/verification_pp_discriminant.adb", "line": 34, "column": 12, \
      "operation": "Sized.Small", "assumptions": "", "abstractState": "selected variant declares the referenced component", \
      "explanation": "the object's discriminant constraint selects the component's variant", "imprecisionSource": "", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/514d61e337d963dd", "kind": "discriminant-check", "status": "definite-error", \
      "method": "static-evaluation", "file": "tests/verification_pp_discriminant.adb", "line": 35, "column": 12, \
      "operation": "Sized.Big", "assumptions": "", "abstractState": "selected variant excludes the referenced component", \
      "explanation": "component belongs to a variant excluded by the object's discriminant constraint", \
      "imprecisionSource": "", "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/f125c6c436db4ede", "kind": "integer-overflow", "status": "unsupported", "method": "none", \
      "file": "tests/verification_fp084_missing_spec.adb", "line": 9, "column": 15, "operation": "Z.F + 1", \
      "assumptions": "", "abstractState": "", "explanation": "overflow safety has not been established", \
      "imprecisionSource": "outside bounded verification subset", "reasonCode": "", "blockingExpression": "", \
      "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligationCount()).isEqualTo(4);
    assertThat(report.proofObligations()).hasSize(4);
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::isActionable)
      .containsExactly(true, false, true, false);

    AdaLangAnalyzerProofObligation budget = report.proofObligations().get(0);
    assertThat(budget.reasonCode()).isEqualTo("branch-budget-exceeded");
    assertThat(budget.sonarMessage())
      .contains("Reason: branch-budget-exceeded")
      .contains("Blocked at: X = 1");

    AdaLangAnalyzerProofObligation excluded = report.proofObligations().get(2);
    assertThat(excluded.ruleId()).isEqualTo("proof-obligation:discriminant-check");
    assertThat(excluded.outcome()).isEqualTo("definite-error");
  }

  @Test
  void importsAdaLangAnalyzer162ProofObligationShapes() {
    // Finding and obligations copied verbatim from an AdaLang Analyzer 1.6.2 --verify JSON
    // report. 1.6.1 stopped deciding an index check against the index subtype of an array
    // whose bounds no declaration fixes: such a check is proved only by the new own-range
    // proof path and is otherwise unproved with the missing-static-bounds reason code. An
    // index outside the object's own static constraint, proved safe up to 1.6.0, is now a
    // definite error that Known_Index_Check_Failure reports as a finding as well.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.6.2", "selectedPreset": "verify", "skippedChecks": 0},
        "filesScanned": 1,
        "newViolations": 1,
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 3, "provedSafe": 1, "definiteError": 1, "unproved": 1, "unreachable": 0, "unsupported": 0},
        "findings": [
          {"ruleId": "Known_Index_Check_Failure", "message": "index is outside the array index subtype", \
      "explanation": "Abstract interpretation found that every represented index value is outside the array bounds.", \
      "evidence": "index range is outside the array bounds", "file": "src/bounds.adb", "line": 11, "column": 12, \
      "severity": "High", "quality": "Reliability", "fingerprint": "8bbcc0532a457a26", "baseline": false}
        ],
        "proofObligations": [
          {"id": "proof/v1/9d48c1d46761b9f2", "kind": "index-check", "status": "proved-safe", \
      "method": "static-evaluation", "file": "src/bounds.adb", "line": 7, "column": 10, "operation": "J", \
      "assumptions": "", "abstractState": "loop parameter ranges over the indexed object's bounds", \
      "explanation": "index is the parameter of a loop over this array's own range", "imprecisionSource": "", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/9a6a579df9875a90", "kind": "index-check", "status": "unproved", \
      "method": "abstract-interpretation", "file": "src/bounds.adb", "line": 10, "column": 7, "operation": "N", \
      "assumptions": "", "abstractState": "", \
      "explanation": "index-check failure is not established, but absence is not proved", \
      "imprecisionSource": "the required bounds are not statically known", "reasonCode": "missing-static-bounds", \
      "blockingExpression": "N", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/764d69392f924c45", "kind": "index-check", "status": "definite-error", \
      "method": "abstract-interpretation", "file": "src/bounds.adb", "line": 11, "column": 12, "operation": "20", \
      "assumptions": "", "abstractState": "index range is outside the array bounds", \
      "explanation": "index is outside the array index subtype", "imprecisionSource": "", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.violationCount()).isEqualTo(1);
    assertThat(report.findings()).hasSize(1);
    assertThat(report.proofObligationCount()).isEqualTo(3);
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::isActionable)
      .containsExactly(false, true, true);

    assertThat(report.proofScope()).isEqualTo("bounded scalar verification; unsupported boundaries are explicit");
    assertThat(report.proofObligations()).extracting(report::isIssue).containsExactly(false, true, true);

    AdaLangAnalyzerProofObligation unknownBounds = report.proofObligations().get(1);
    assertThat(unknownBounds.sonarMessage())
      .contains("Imprecision: the required bounds are not statically known")
      .contains("Reason: missing-static-bounds")
      .contains("Blocked at: N");

    AdaLangAnalyzerProofObligation outsideConstraint = report.proofObligations().get(2);
    assertThat(outsideConstraint.outcome()).isEqualTo("definite-error");
    assertThat(outsideConstraint.line()).isEqualTo(report.findings().getFirst().line());
    assertThat(outsideConstraint.sonarMessage()).contains("Evidence: index range is outside the array bounds");
  }

  @Test
  void importsFindingsOfTheCodingStandardChecks() {
    // Findings copied verbatim from an AdaLang Analyzer JSON report produced with the
    // opt-in coding-standard checks and -rule-param: one located at a token rather than
    // a syntax node (End_Of_Line_Comment, Maximum_Lines), one whose message carries a
    // check parameter (Identifier_Casing), and two located at a node.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.7.0", "selectedPreset": "none", \
      "enabledRules": ["No_Use_Package_Clause", "End_Of_Line_Comment", "Maximum_Lines", "Positional_Parameter", \
      "Identifier_Casing"], "skippedChecks": 0},
        "findings": [
          {"ruleId": "Maximum_Lines", "message": "file has 26 lines, more than 5", "explanation": "", "evidence": "", \
      "file": "tests/precision_positional_pkg.ads", "line": 25, "column": 30, "severity": "Medium", \
      "quality": "Maintainability", "fingerprint": "7b70b98e09db3c5b", "baseline": false},
          {"ruleId": "Identifier_Casing", "message": "Zero does not have the casing required for constants (upper)", \
      "explanation": "", "evidence": "", "file": "tests/precision_positional_pkg.ads", "line": 8, "column": 7, \
      "severity": "Low", "quality": "Maintainability", "fingerprint": "9013cc96973ed580", "baseline": false},
          {"ruleId": "No_Use_Package_Clause", "message": "use clause for a package", "explanation": "", "evidence": "", \
      "file": "tests/precision_positional_parameter_finding.adb", "line": 1, "column": 32, "severity": "Low", \
      "quality": "Maintainability", "fingerprint": "c2b263bc13438136", "baseline": false},
          {"ruleId": "Positional_Parameter", "message": "positional parameter association", "explanation": "", \
      "evidence": "", "file": "tests/precision_positional_parameter_finding.adb", "line": 5, "column": 10, \
      "severity": "Low", "quality": "Maintainability", "fingerprint": "c40806d5f782f215", "baseline": false},
          {"ruleId": "End_Of_Line_Comment", "message": "end of line comment", "explanation": "", "evidence": "", \
      "file": "tests/precision_end_of_line_comment_finding.adb", "line": 3, "column": 11, "severity": "Low", \
      "quality": "Maintainability", "fingerprint": "7fe1bd00517f8611", "baseline": false}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.findings())
      .extracting(AdaLangAnalyzerFinding::ruleId)
      .containsExactly(
        "Maximum_Lines", "Identifier_Casing", "No_Use_Package_Clause", "Positional_Parameter", "End_Of_Line_Comment");
    assertThat(report.skippedCheckCount()).isZero();

    AdaLangAnalyzerFinding casing = report.findings().get(1);
    assertThat(casing.file()).isEqualTo("tests/precision_positional_pkg.ads");
    assertThat(casing.line()).isEqualTo(8);
    assertThat(casing.column()).isEqualTo(7);
    assertThat(casing.softwareQuality()).isEqualTo("Maintainability");
    assertThat(casing.qualitySeverity()).isEqualTo("Low");
    assertThat(casing.sonarMessage()).isEqualTo("Zero does not have the casing required for constants (upper)");

    AdaLangAnalyzerFinding fileLength = report.findings().getFirst();
    assertThat(fileLength.qualitySeverity()).isEqualTo("Medium");
    assertThat(fileLength.line()).isEqualTo(25);
  }

  @Test
  void importsTheObligationsAboutASubprogramAsAWhole() {
    // Obligations copied verbatim from an AdaLang Analyzer 1.8.3 --verify JSON report: the
    // termination, data-dependencies, and flow-dependencies kinds 1.8.1 added. Up to 1.9.0 a
    // flow-dependencies obligation was always unproved, with the method none: no route proved a
    // Depends aspect. It is an issue like the other unproved ones.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.8.3", "selectedPreset": "verify", "skippedChecks": 0},
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 5, "provedSafe": 2, "definiteError": 0, "unproved": 3, "unreachable": 0, "unsupported": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/611ab10cb7c6015d", "kind": "termination", "status": "proved-safe", \
      "method": "flow-analysis", "file": "tests/verification_actual_range.adb", "line": 22, "column": 13, \
      "operation": "Twice", "assumptions": "", \
      "abstractState": "no unbounded loop, no recursion, every callee terminates", \
      "explanation": "the subprogram returns: its loops are bounded, it is not recursive and what it calls returns", \
      "imprecisionSource": "", "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/cc2b6caa7911fe47", "kind": "termination", "status": "unproved", \
      "method": "flow-analysis", "file": "tests/verification_mutation_call_effects.adb", "line": 65, "column": 13, \
      "operation": "In_Loop", "assumptions": "", "abstractState": "", \
      "explanation": "the subprogram is not shown to return", \
      "imprecisionSource": "a loop that is not a for loop is not shown to end", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/ec08c9dd2d3fbb44", "kind": "data-dependencies", "status": "proved-safe", \
      "method": "flow-analysis", "file": "tests/verification_actual_range.adb", "line": 16, "column": 24, \
      "operation": "Global of Take", "assumptions": "", \
      "abstractState": "every object the body may read or write is allowed by the aspect", \
      "explanation": "the subprogram reads and writes no outside object its Global aspect does not allow", \
      "imprecisionSource": "", "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/81a79a11ac05d76a", "kind": "data-dependencies", "status": "unproved", \
      "method": "flow-analysis", "file": "tests/verification_global_aspect_reference_clean.adb", "line": 5, \
      "column": 11, "operation": "Global of Bump", "assumptions": "", "abstractState": "", \
      "explanation": "the Global aspect is not shown to cover what the subprogram reads and writes", \
      "imprecisionSource": "Arg is used and is not listed", "reasonCode": "", "blockingExpression": "", \
      "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/dda1f8dd910d3305", "kind": "flow-dependencies", "status": "unproved", "method": "none", \
      "file": "tests/verification_flow_contracts.adb", "line": 40, "column": 11, "operation": "Depends of Scaled", \
      "assumptions": "", "abstractState": "", \
      "explanation": "the Depends aspect is not shown to be the dependencies of the subprogram", \
      "imprecisionSource": "information flow is not yet analyzed to the point of proof", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligations()).hasSize(report.proofObligationCount());
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::ruleId)
      .containsExactly(
        "proof-obligation:termination", "proof-obligation:termination", "proof-obligation:data-dependencies",
        "proof-obligation:data-dependencies", "proof-obligation:flow-dependencies");
    assertThat(report.proofObligations()).extracting(report::isIssue).containsExactly(false, true, false, true, true);
    assertThat(report.unattemptedProofCount()).isZero();
    assertThat(report.gnatproveSummary()).isEmpty();
    assertThat(report.proofObligations().get(4).sonarMessage()).isEqualTo(
      "Proof obligation [flow-dependencies] unproved. Operation: Depends of Scaled. Method: none"
        + ". Why: the Depends aspect is not shown to be the dependencies of the subprogram"
        + ". Imprecision: information flow is not yet analyzed to the point of proof");

    assertThat(report.proofObligations().get(3).sonarMessage()).isEqualTo(
      "Proof obligation [data-dependencies] unproved. Operation: Global of Bump. Method: flow-analysis"
        + ". Why: the Global aspect is not shown to cover what the subprogram reads and writes"
        + ". Imprecision: Arg is used and is not listed");
  }

  @Test
  void importsTheDependsAspectsThatAreProved() {
    // Obligations copied verbatim from an AdaLang Analyzer 1.9.1 --verify JSON report, the first
    // release that proves a Depends aspect: the dependencies are worked out from the body, with
    // the method flow-analysis. One that holds is proved safe and raises no issue; one that does
    // not stays unproved, and its imprecision names the flow the aspect leaves out.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.9.1", "selectedPreset": "verify", "skippedChecks": 0},
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 2, "provedSafe": 1, "definiteError": 0, "unproved": 1, "unreachable": 0, "unsupported": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/dda1f8dd910d3305", "kind": "flow-dependencies", "status": "proved-safe", \
      "method": "flow-analysis", "file": "tests/verification_flow_contracts.adb", "line": 40, "column": 11, \
      "operation": "Depends of Scaled", "assumptions": "", \
      "abstractState": "each output may depend on what the aspect lists for it, and on nothing else", \
      "explanation": "the Depends aspect is the dependencies of the subprogram", "imprecisionSource": "", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/23a875db972739d7", "kind": "flow-dependencies", "status": "unproved", \
      "method": "flow-analysis", "file": "tests/verification_mutation_flow_contracts.adb", "line": 67, \
      "column": 11, "operation": "Depends of Scaled", "assumptions": "", "abstractState": "", \
      "explanation": "the Depends aspect is not shown to be the dependencies of the subprogram", \
      "imprecisionSource": "Value may depend on Factor, which the aspect does not list for it", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligations()).hasSize(report.proofObligationCount());
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::ruleId)
      .containsExactly("proof-obligation:flow-dependencies", "proof-obligation:flow-dependencies");
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::method)
      .containsExactly("flow-analysis", "flow-analysis");
    assertThat(report.proofObligations()).extracting(report::isIssue).containsExactly(false, true);
    assertThat(report.proofObligations().get(1).sonarMessage()).isEqualTo(
      "Proof obligation [flow-dependencies] unproved. Operation: Depends of Scaled. Method: flow-analysis"
        + ". Why: the Depends aspect is not shown to be the dependencies of the subprogram"
        + ". Imprecision: Value may depend on Factor, which the aspect does not list for it");
  }

  @Test
  void importsPredicateChecks() {
    // Obligations copied verbatim from an AdaLang Analyzer 1.10.0 --verify JSON report of the
    // analyzer's own tests/verification_predicate_checks, the release that adds the
    // predicate-check kind: a value given to an object whose subtype has a predicate keeps it.
    // One that holds is proved safe and raises no issue; one that does not stays unproved.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.10.0", "selectedPreset": "verify", "skippedChecks": 0},
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 2, "provedSafe": 1, "definiteError": 0, "unproved": 1, "unreachable": 0, "unsupported": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/9ee76453c6619786", "kind": "predicate-check", "status": "proved-safe", \
      "method": "external-prover", "file": "tests/verification_predicate_checks.adb", "line": 5, \
      "column": 12, "operation": "N * 8", "assumptions": "", \
      "abstractState": "SMT-LIB scalar VC; CVC5 and Z3 agreement required", \
      "explanation": "scalar verification condition proves the predicate of the subtype", \
      "imprecisionSource": "", "reasonCode": "", "blockingExpression": "", "inlinePath": "", \
      "configurationId": "none"},
          {"id": "proof/v1/202afb51c51d8b71", "kind": "predicate-check", "status": "unproved", \
      "method": "abstract-interpretation", "file": "tests/verification_predicate_checks.adb", "line": 10, \
      "column": 12, "operation": "N * 8 + 1", "assumptions": "", "abstractState": "", \
      "explanation": "predicate-check failure is not established, but absence is not proved", \
      "imprecisionSource": "the scalar VC portfolio did not certify the predicate", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligations()).hasSize(report.proofObligationCount());
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::ruleId)
      .containsExactly("proof-obligation:predicate-check", "proof-obligation:predicate-check");
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::method)
      .containsExactly("external-prover", "abstract-interpretation");
    assertThat(report.proofObligations()).extracting(report::isIssue).containsExactly(false, true);
    assertThat(report.proofObligations().get(1).sonarMessage()).isEqualTo(
      "Proof obligation [predicate-check] unproved. Operation: N * 8 + 1. Method: abstract-interpretation"
        + ". Why: predicate-check failure is not established, but absence is not proved"
        + ". Imprecision: the scalar VC portfolio did not certify the predicate");
  }

  @Test
  void importsPointerDereferenceChecks() {
    // Obligations copied verbatim from an AdaLang Analyzer 1.11.0 --verify JSON report of the
    // analyzer's own tests/verification_dereferences, the release that adds the
    // pointer-dereference kind: in SPARK code an access value that is dereferenced is not null.
    // One read under a guard that it is not null is proved safe and raises no issue; one read
    // after the guard has ended stays unproved.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.11.0", "selectedPreset": "verify", "skippedChecks": 0},
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 2, "provedSafe": 1, "definiteError": 0, "unproved": 1, "unreachable": 0, "unsupported": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/1daaf88829585c83", "kind": "pointer-dereference", "status": "proved-safe", \
      "method": "external-prover", "file": "tests/verification_dereferences.adb", "line": 15, \
      "column": 24, "operation": "Ok_B.Buffer'Length", "assumptions": "", \
      "abstractState": "SMT-LIB scalar VC; CVC5 and Z3 agreement required", \
      "explanation": "scalar verification condition proves the access value is not null", \
      "imprecisionSource": "", "reasonCode": "", "blockingExpression": "", "inlinePath": "", \
      "configurationId": "none"},
          {"id": "proof/v1/ba94c17ef4dc1e2f", "kind": "pointer-dereference", "status": "unproved", \
      "method": "abstract-interpretation", "file": "tests/verification_dereferences.adb", "line": 24, \
      "column": 22, "operation": "Bad_B.Buffer'Length", "assumptions": "", "abstractState": "", \
      "explanation": "dereference failure is not established, but absence is not proved", \
      "imprecisionSource": "the access value is not known not to be null", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligations()).hasSize(report.proofObligationCount());
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::ruleId)
      .containsExactly("proof-obligation:pointer-dereference", "proof-obligation:pointer-dereference");
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::method)
      .containsExactly("external-prover", "abstract-interpretation");
    assertThat(report.proofObligations()).extracting(report::isIssue).containsExactly(false, true);
    assertThat(report.proofObligations().get(1).sonarMessage()).isEqualTo(
      "Proof obligation [pointer-dereference] unproved. Operation: Bad_B.Buffer'Length"
        + ". Method: abstract-interpretation"
        + ". Why: dereference failure is not established, but absence is not proved"
        + ". Imprecision: the access value is not known not to be null");
  }

  @Test
  void importsNonAliasingChecks() {
    // Obligations copied verbatim from AdaLang Analyzer 1.16.0 --verify JSON reports of the
    // analyzer's own tests/verification_parameter_aliasing and
    // tests/verification_mutation_parameter_aliasing, the release that adds the non-aliasing
    // kind: at a call in SPARK code two actuals that name parts of one object, the formal of
    // one of them written, must not overlap (SPARK RM 6.4.2). Two elements at static indexes
    // that differ are proved apart and raise no issue; an element at an index that is not
    // static stays unproved.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.16.0", "selectedPreset": "verify", "skippedChecks": 0},
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 2, "provedSafe": 1, "definiteError": 0, "unproved": 1, "unreachable": 0, "unsupported": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/143972ac4a6c9d8b", "kind": "non-aliasing", "status": "proved-safe", \
      "method": "static-evaluation", "file": "tests/verification_parameter_aliasing.adb", "line": 22, \
      "column": 13, "operation": "G (0, 0)", "assumptions": "", "abstractState": "", \
      "explanation": "the actuals denote parts of one object that cannot overlap", \
      "imprecisionSource": "", "reasonCode": "", "blockingExpression": "", "inlinePath": "", \
      "configurationId": "none"},
          {"id": "proof/v1/99bfd0d72a321cda", "kind": "non-aliasing", "status": "unproved", \
      "method": "static-evaluation", "file": "tests/verification_mutation_parameter_aliasing.adb", \
      "line": 17, "column": 13, "operation": "G (I, 0)", "assumptions": "", "abstractState": "", \
      "explanation": "two actuals denote parts of one object, one of them written", \
      "imprecisionSource": "the parts the actuals denote are not known to be apart", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligations()).hasSize(report.proofObligationCount());
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::ruleId)
      .containsExactly("proof-obligation:non-aliasing", "proof-obligation:non-aliasing");
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::method)
      .containsExactly("static-evaluation", "static-evaluation");
    assertThat(report.proofObligations()).extracting(report::isIssue).containsExactly(false, true);
    assertThat(report.proofObligations().get(1).sonarMessage()).isEqualTo(
      "Proof obligation [non-aliasing] unproved. Operation: G (I, 0)"
        + ". Method: static-evaluation"
        + ". Why: two actuals denote parts of one object, one of them written"
        + ". Imprecision: the parts the actuals denote are not known to be apart");
  }

  @Test
  void importsInitializationChecksAtCalls() {
    // Obligations copied verbatim from AdaLang Analyzer 1.12.3 --verify JSON reports of the
    // analyzer's own tests/verification_outside_objects and
    // tests/verification_mutation_outside_objects: since 1.12.0 a subprogram of SPARK code is
    // entered with what it takes from outside initialized, and each such object is checked at
    // each call, under the operation "P reads G". The kind is the one there was, so
    // the rule is, and the subject is the object read. One proved safe raises no issue; one that
    // stays unproved is an issue at the call.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.12.3", "selectedPreset": "verify", "skippedChecks": []},
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 2, "provedSafe": 1, "definiteError": 0, "unproved": 1, "unreachable": 0, "unsupported": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/07f83eb70babb5d0", "kind": "initialization-check", "status": "proved-safe", \
      "method": "flow-analysis", "file": "tests/verification_outside_objects.adb", "line": 51, \
      "column": 7, "operation": "Read_Shared reads Shared", "assumptions": "", \
      "abstractState": "initialization => true", \
      "explanation": "object the call reads is initialized on every incoming path", \
      "imprecisionSource": "", "reasonCode": "", "blockingExpression": "", "inlinePath": "", \
      "configurationId": "none", \
      "subject": {"file": "tests/verification_outside_objects.ads", "line": 9, "column": 4}},
          {"id": "proof/v1/c12318d6f9a024b9", "kind": "initialization-check", "status": "unproved", \
      "method": "flow-analysis", "file": "tests/verification_mutation_outside_objects.adb", \
      "line": 41, "column": 7, "operation": "Read_Before_Call reads Before_Call", "assumptions": "", \
      "abstractState": "", "explanation": "object the call reads is not established as initialized", \
      "imprecisionSource": "incoming paths disagree or object is external", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none", \
      "subject": {"file": "tests/verification_mutation_outside_objects.ads", "line": 6, "column": 4}}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligations()).hasSize(report.proofObligationCount());
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::ruleId)
      .containsExactly("proof-obligation:initialization-check", "proof-obligation:initialization-check");
    assertThat(report.proofObligations()).extracting(report::isIssue).containsExactly(false, true);

    AdaLangAnalyzerProofObligation atCall = report.proofObligations().get(1);
    assertThat(atCall.file()).isEqualTo("tests/verification_mutation_outside_objects.adb");
    assertThat(atCall.line()).isEqualTo(41);
    assertThat(atCall.subjectFile()).isEqualTo("tests/verification_mutation_outside_objects.ads");
    assertThat(atCall.subjectLine()).isEqualTo(6);
    assertThat(atCall.hasSeparateSubject()).isTrue();
    assertThat(atCall.sonarMessage()).isEqualTo(
      "Proof obligation [initialization-check] unproved. Operation: Read_Before_Call reads Before_Call"
        + ". Method: flow-analysis"
        + ". Why: object the call reads is not established as initialized"
        + ". Imprecision: incoming paths disagree or object is external");
  }

  @Test
  void importsPreconditionsAtCallsOfFormalSubprograms() {
    // Obligations copied verbatim from AdaLang Analyzer 1.12.3 --verify JSON reports of the
    // analyzer's own tests/verification_formal_contracts and
    // tests/verification_mutation_formal_contracts: since 1.12.2 a call of a generic formal
    // subprogram asks the precondition of the subprogram each instance gives the formal. The kind and the method are the ones there were, so the rule is, and there is no
    // subject. One obligation stands for every instance, on the call in the generic body: proved
    // safe when each instance proves it, which raises no issue, and otherwise unproved, which is
    // an issue there.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.12.3", "selectedPreset": "verify", "skippedChecks": []},
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 2, "provedSafe": 1, "definiteError": 0, "unproved": 1, "unreachable": 0, "unsupported": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/ac39d34ec06f32b7", "kind": "precondition", "status": "proved-safe", \
      "method": "contract-transfer", "file": "tests/verification_formal_contracts.adb", "line": 28, \
      "column": 53, "operation": "Plain (V, 2)", "assumptions": "", \
      "abstractState": "instances of the generic unit in this run: 3", \
      "explanation": "proved for the actuals of each instance of the generic unit in this run", \
      "imprecisionSource": "", "reasonCode": "", "blockingExpression": "", "inlinePath": "", \
      "configurationId": "none"},
          {"id": "proof/v1/f3f05d96365b5fdb", "kind": "precondition", "status": "unproved", \
      "method": "contract-transfer", "file": "tests/verification_mutation_formal_contracts.adb", \
      "line": 43, "column": 54, "operation": "Some_Hold (V, 5)", "assumptions": "", \
      "abstractState": "", \
      "explanation": "the precondition of this call is that of the subprogram each instance gives the formal", \
      "imprecisionSource": "the actual of the formal subprogram is given by each instance", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligations()).hasSize(report.proofObligationCount());
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::ruleId)
      .containsExactly("proof-obligation:precondition", "proof-obligation:precondition");
    assertThat(report.proofObligations()).extracting(report::isIssue).containsExactly(false, true);

    AdaLangAnalyzerProofObligation atCall = report.proofObligations().get(1);
    assertThat(atCall.file()).isEqualTo("tests/verification_mutation_formal_contracts.adb");
    assertThat(atCall.line()).isEqualTo(43);
    assertThat(atCall.hasSeparateSubject()).isFalse();
    assertThat(atCall.sonarMessage()).isEqualTo(
      "Proof obligation [precondition] unproved. Operation: Some_Hold (V, 5)"
        + ". Method: contract-transfer"
        + ". Why: the precondition of this call is that of the subprogram each instance gives the formal"
        + ". Imprecision: the actual of the formal subprogram is given by each instance");
  }

  @Test
  void importsPreconditionsAtOperatorsPastAnAbstractFunction() {
    // Obligations copied verbatim from AdaLang Analyzer 1.12.3 --verify JSON reports of the
    // analyzer's own tests/verification_operator_calls and
    // tests/verification_mutation_operator_calls, the release that raises them: an operator a
    // generic unit hides behind an abstract function, as RecordFlux does for Index, calls the
    // function of its symbol that takes the operands, and its precondition is an obligation at
    // the operator, whose operation is the operator alone. A precondition refuted there stays
    // unproved, with the reason in its imprecision, and raises an issue like any other.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.12.3", "selectedPreset": "verify", "skippedChecks": []},
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 2, "provedSafe": 1, "definiteError": 0, "unproved": 1, "unreachable": 0, "unsupported": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/f83d32d18902c8c4", "kind": "precondition", "status": "proved-safe", \
      "method": "external-prover", "file": "tests/verification_operator_calls.adb", "line": 8, \
      "column": 22, "operation": "+", "assumptions": "", \
      "abstractState": "SMT-LIB scalar VC; CVC5 and Z3 agreement required", \
      "explanation": "actual arguments satisfy the precondition", "imprecisionSource": "", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/ffce10c6157603e6", "kind": "precondition", "status": "unproved", \
      "method": "contract-transfer", "file": "tests/verification_mutation_operator_calls.adb", \
      "line": 8, "column": 22, "operation": "+", "assumptions": "", "abstractState": "", \
      "explanation": "actual arguments make the precondition false", \
      "imprecisionSource": "in an instance the predefined operator of the actual may be the one called", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligations()).hasSize(report.proofObligationCount());
    assertThat(report.proofObligations())
      .extracting(AdaLangAnalyzerProofObligation::ruleId)
      .containsExactly("proof-obligation:precondition", "proof-obligation:precondition");
    assertThat(report.proofObligations()).extracting(report::isIssue).containsExactly(false, true);

    AdaLangAnalyzerProofObligation atOperator = report.proofObligations().get(1);
    assertThat(atOperator.file()).isEqualTo("tests/verification_mutation_operator_calls.adb");
    assertThat(atOperator.line()).isEqualTo(8);
    assertThat(atOperator.hasSeparateSubject()).isFalse();
    assertThat(atOperator.sonarMessage()).isEqualTo(
      "Proof obligation [precondition] unproved. Operation: +"
        + ". Method: contract-transfer"
        + ". Why: actual arguments make the precondition false"
        + ". Imprecision: in an instance the predefined operator of the actual may be the one called");
  }

  @Test
  void importsTheAdditionBothToolsProveFromARealReport() {
    // The complete --format=json report of AdaLang Analyzer 1.19.1 run with --verify
    // --gnatprove-log on the analyzer's own tests/gnatprove_import fixture: the addition at
    // sample.ads:18:7 is proved by both tools, and is no issue. Since 1.13.1 the array Source
    // assigned at sample.adb:5:17 has no range check of a scalar; since 1.15.0 the value each of
    // the three expression functions returns has one.
    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(
      AdaLangAnalyzerJson.parse(readResource("adalanganalyzer/gnatprove-import-report.json"))));

    assertThat(report.proofObligations()).hasSize(35).hasSize(report.proofObligationCount());
    assertThat(report.gnatproveSummary()).contains(
      new AdaLangAnalyzerGnatproveSummary(1, 18, 15, 0, 3, 15, 0, 0, 0, 0, 18));
    AdaLangAnalyzerProofObligation overflow = report.proofObligations().get(11);
    assertThat(overflow.kind()).isEqualTo("integer-overflow");
    assertThat(overflow.outcome()).isEqualTo("proved-safe");
    assertThat(overflow.gnatprove()).isEqualTo("proved");
    assertThat(report.isIssue(overflow)).isFalse();
  }

  @Test
  void importsGnatproveVerdictsAndSubjectsFromARealReport() {
    // The complete --format=json report of AdaLang Analyzer 1.12.3 run with --verify
    // --gnatprove-log on the analyzer's own tests/gnatprove_import fixture: kept for its addition
    // at sample.ads:18:7, which only GNATprove proved there (1.13.0 proves it).
    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(
      AdaLangAnalyzerJson.parse(readResource("adalanganalyzer/gnatprove-import-1.12.3-report.json"))));

    assertThat(report.findings()).hasSize(5).hasSize(report.violationCount());
    assertThat(report.proofObligations()).hasSize(33).hasSize(report.proofObligationCount());
    assertThat(report.gnatproveSummary()).contains(
      new AdaLangAnalyzerGnatproveSummary(1, 18, 15, 0, 3, 14, 1, 0, 0, 0, 18));
    assertThat(report.proofObligations())
      .filteredOn(obligation -> !obligation.gnatprove().isBlank())
      .hasSize(report.gnatproveSummary().orElseThrow().obligationsWithVerdict());

    // The addition only GNATprove proves keeps the analyzer's own status, and stays an issue
    // that says what GNATprove said.
    AdaLangAnalyzerProofObligation overflow = report.proofObligations().get(9);
    assertThat(overflow.kind()).isEqualTo("integer-overflow");
    assertThat(overflow.outcome()).isEqualTo("unproved");
    assertThat(overflow.gnatprove()).isEqualTo("proved");
    assertThat(report.isIssue(overflow)).isTrue();
    assertThat(overflow.sonarMessage())
      .startsWith("Proof obligation [integer-overflow] unproved. Operation: Data (Data'First) + Data (Data'Last)"
        + ". Method: abstract-interpretation. GNATprove: proved. Why: ");

    // Every unproved obligation and the definite error are issues, with or without a verdict.
    assertThat(report.proofObligations())
      .filteredOn(report::isIssue)
      .extracting(AdaLangAnalyzerProofObligation::outcome, AdaLangAnalyzerProofObligation::gnatprove)
      .containsExactly(
        org.assertj.core.groups.Tuple.tuple("unproved", "not-proved"),
        org.assertj.core.groups.Tuple.tuple("unproved", "not-proved"),
        org.assertj.core.groups.Tuple.tuple("unproved", "proved"),
        org.assertj.core.groups.Tuple.tuple("definite-error", "not-proved"),
        org.assertj.core.groups.Tuple.tuple("unproved", ""),
        org.assertj.core.groups.Tuple.tuple("unproved", ""),
        org.assertj.core.groups.Tuple.tuple("unproved", ""),
        org.assertj.core.groups.Tuple.tuple("unproved", ""));
    assertThat(report.proofObligations().get(4).sonarMessage()).isEqualTo(
      "Proof obligation [integer-overflow] unproved. Operation: Left / Right. Method: abstract-interpretation"
        + ". GNATprove: not-proved"
        + ". Why: overflow is not established, but absence is not proved"
        + ". Imprecision: Ada division semantics require a provably nonzero divisor"
        + ". Reason: unsafe-divisor-semantics"
        + ". Blocked at: Left / Right");

    // An initialization check is located at a read and names the declaration of the object read.
    AdaLangAnalyzerProofObligation read = report.proofObligations().get(18);
    assertThat(read.kind()).isEqualTo("initialization-check");
    assertThat(read.file()).isEqualTo("tests/gnatprove_import/sample.adb");
    assertThat(read.line()).isEqualTo(5);
    assertThat(read.column()).isEqualTo(17);
    assertThat(read.subjectFile()).isEqualTo("tests/gnatprove_import/sample.adb");
    assertThat(read.subjectLine()).isEqualTo(3);
    assertThat(read.subjectColumn()).isEqualTo(20);
    assertThat(read.hasSeparateSubject()).isTrue();

    // An out parameter checked at its subprogram's exit is located at its own declaration.
    AdaLangAnalyzerProofObligation outParameter = report.proofObligations().get(21);
    assertThat(outParameter.operation()).isEqualTo("Target");
    assertThat(outParameter.subjectLine()).isEqualTo(outParameter.line());
    assertThat(outParameter.hasSeparateSubject()).isFalse();

    // Only initialization checks have a subject.
    assertThat(report.proofObligations())
      .filteredOn(obligation -> !obligation.subjectFile().isBlank())
      .hasSize(13)
      .allMatch(obligation -> obligation.kind().equals("initialization-check"));
  }

  @Test
  void keepsTheAnalyzersOwnResultWhereGnatproveDisagrees() {
    // Obligations and counts copied verbatim from an AdaLang Analyzer 1.8.3 JSON report, for the
    // hand-written log of the analyzer's tests that goes against its own results
    // (tests/gnatprove_import/made_up.log): a proof GNATprove is said not to have, a justified
    // check, and a definite error GNATprove is said to prove.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.8.3", "selectedPreset": "verify", "skippedChecks": 0},
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 3, "provedSafe": 1, "definiteError": 1, "unproved": 1, "unreachable": 0, "unsupported": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/54493de18b31b463", "kind": "division-by-zero", "status": "proved-safe", \
      "method": "abstract-interpretation", "file": "tests/gnatprove_import/sample.ads", "line": 9, "column": 63, \
      "operation": "2", "assumptions": "", "abstractState": "right operand is strictly negative or positive", \
      "explanation": "right operand range excludes zero", "imprecisionSource": "", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none", "gnatprove": "not-proved"},
          {"id": "proof/v1/509a357295e4bad1", "kind": "division-by-zero", "status": "unproved", \
      "method": "abstract-interpretation", "file": "tests/gnatprove_import/sample.ads", "line": 13, "column": 14, \
      "operation": "Right", "assumptions": "", "abstractState": "", \
      "explanation": "zero has not been excluded from the divisor", \
      "imprecisionSource": "the divisor range is unknown or contains zero", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none", "gnatprove": "justified"},
          {"id": "proof/v1/220511861509692d", "kind": "division-by-zero", "status": "definite-error", \
      "method": "abstract-interpretation", "file": "tests/gnatprove_import/sample.adb", "line": 11, "column": 22, \
      "operation": "Zero", "assumptions": "", "abstractState": "right operand => 0", \
      "explanation": "right operand is zero in the incoming abstract state", "imprecisionSource": "", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none", "gnatprove": "proved"}
        ],
        "gnatproveImport": {"logs": ["tests/gnatprove_import/made_up.log"], "checks": 7, "proved": 4, \
      "justified": 1, "notProved": 2, "provedByBoth": 1, "provedByGnatproveOnObligation": 0, \
      "provedByGnatproveWithoutObligation": 2, "definiteErrorWhereGnatproveProved": 1, \
      "provedSafeWhereGnatproveNotProved": 1, "obligationsWithVerdict": 5},
        "gnatproveChecks": [
          {"file": "sample.adb", "line": 11, "column": 20, "check": "division check", "kind": "division-by-zero", \
      "verdict": "proved", "instances": 1, "adalang": "definite-error", "obligation": "proof/v1/220511861509692d"},
          {"file": "other.adb", "line": 3, "column": 4, "check": "range check", "kind": "range-check", \
      "verdict": "proved", "instances": 1, "adalang": "file without any obligation", "obligation": null}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    // The checks of the log are GNATprove's and are not findings.
    assertThat(report.findings()).isEmpty();
    assertThat(report.proofObligations()).extracting(report::isIssue).containsExactly(false, true, true);
    assertThat(report.proofObligations().get(2).sonarMessage())
      .startsWith("Proof obligation [division-by-zero] definite-error. Operation: Zero")
      .contains("GNATprove: proved");

    AdaLangAnalyzerGnatproveSummary summary = report.gnatproveSummary().orElseThrow();
    assertThat(summary.definiteErrorWhereGnatproveProved()).isEqualTo(1);
    assertThat(summary.provedSafeWhereGnatproveNotProved()).isEqualTo(1);
    assertThat(summary.justified()).isEqualTo(1);
  }

  @Test
  void importsTheLengthChecksOfARealReport() {
    // The complete --format=json report of AdaLang Analyzer 1.19.1 run with --verify on the
    // analyzer's own tests/verification_length_check_state.adb: the length-check kind 1.8.4
    // added.
    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(
      AdaLangAnalyzerJson.parse(readResource("adalanganalyzer/length-check-report.json"))));

    assertThat(report.findings()).hasSize(3).hasSize(report.violationCount());
    // Since 1.13.1 an array value has no range check of a scalar: five are gone.
    assertThat(report.proofObligations()).hasSize(46).hasSize(report.proofObligationCount());
    assertThat(report.gnatproveSummary()).isEmpty();

    // Since 1.11.2 each bound of a slice assigned to has an index check of its own, at the bound.
    // All four are proved, so none is an issue.
    List<AdaLangAnalyzerProofObligation> sliceBounds = report.proofObligations().stream()
      .filter(obligation -> obligation.kind().equals("index-check")
        && (obligation.line() == 18 || obligation.line() == 29))
      .toList();
    assertThat(sliceBounds)
      .extracting(
        AdaLangAnalyzerProofObligation::line, AdaLangAnalyzerProofObligation::column,
        AdaLangAnalyzerProofObligation::outcome)
      .containsExactly(
        org.assertj.core.groups.Tuple.tuple(18, 13, "proved-safe"),
        org.assertj.core.groups.Tuple.tuple(18, 18, "proved-safe"),
        org.assertj.core.groups.Tuple.tuple(29, 13, "proved-safe"),
        org.assertj.core.groups.Tuple.tuple(29, 18, "proved-safe"));
    assertThat(sliceBounds).filteredOn(report::isIssue).isEmpty();

    List<AdaLangAnalyzerProofObligation> lengthChecks = report.proofObligations().stream()
      .filter(obligation -> obligation.kind().equals("length-check"))
      .toList();
    // The unproved ones are issues, under a rule of their own.
    assertThat(lengthChecks)
      .extracting(AdaLangAnalyzerProofObligation::outcome)
      .containsExactly(
        "proved-safe", "unproved", "unproved", "unproved", "unproved", "proved-safe", "unproved");
    assertThat(lengthChecks).filteredOn(report::isIssue).hasSize(5);
    assertThat(lengthChecks)
      .extracting(AdaLangAnalyzerProofObligation::ruleId)
      .containsOnly("proof-obligation:length-check");

    // An assignment to a slice has a check at the value and one of its own, which the analyzer
    // reports at the ":=" and whose operation is the whole statement.
    assertThat(lengthChecks.get(1))
      .extracting(
        AdaLangAnalyzerProofObligation::line, AdaLangAnalyzerProofObligation::column,
        AdaLangAnalyzerProofObligation::operation)
      .containsExactly(18, 27, "Local");
    assertThat(lengthChecks.get(2))
      .extracting(
        AdaLangAnalyzerProofObligation::line, AdaLangAnalyzerProofObligation::column,
        AdaLangAnalyzerProofObligation::operation)
      .containsExactly(18, 24, "Goal (1 .. Size) := Local;");
    assertThat(lengthChecks.get(2).sonarMessage()).isEqualTo(
      "Proof obligation [length-check] unproved. Operation: Goal (1 .. Size) := Local;"
        + ". Method: abstract-interpretation"
        + ". Why: length-check failure is not established, but absence is not proved"
        + ". Imprecision: the two lengths are not known to be equal");
    assertThat(lengthChecks.getFirst().sonarMessage()).isEqualTo(
      "Proof obligation [length-check] proved-safe. Operation: (others => 0). Method: abstract-interpretation"
        + ". Why: an aggregate with an others choice has the bounds of what it is given to"
        + ". Evidence: the value takes the bounds of its target");
    // A length check is about no declared object.
    assertThat(lengthChecks).noneMatch(AdaLangAnalyzerProofObligation::hasSeparateSubject);
  }

  @Test
  void importsAnAda83SourceUnderBothProfiles() {
    // The complete --format=json report of AdaLang Analyzer 1.19.1 run with
    // --profile=bug-risk,style --style-scope=ada2012 on the analyzer's own
    // tests/obsolescent_feature_clean.adb, a source of Ada 83 by its pragma. 1.19.0 gives each
    // finding the profile of its check and records the edition of each source and the scopes in
    // analysisConfiguration; the plugin reads neither. The finding out of scope is not in the
    // report, and newViolations does not count it.
    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(
      AdaLangAnalyzerJson.parse(readResource("adalanganalyzer/legacy-ada83-report.json"))));

    assertThat(report.findings()).hasSize(6).hasSize(report.violationCount());
    assertThat(report.fileCount()).isEqualTo(1);
    assertThat(report.findings())
      .extracting(AdaLangAnalyzerFinding::ruleId)
      .containsExactly(
        "Reserved_Word_Identifier", "Reserved_Word_Identifier", "Reserved_Word_Identifier",
        "Reserved_Word_Identifier", "No_Compiler_Extensions", "Empty_Exception_Handler");
    assertThat(report.findings().get(0))
      .extracting(AdaLangAnalyzerFinding::line, AdaLangAnalyzerFinding::column, AdaLangAnalyzerFinding::message)
      .containsExactly(18, 4, "identifier Protected is a reserved word since Ada 95");
    assertThat(report.proofObligations()).isEmpty();
  }

  @Test
  void importsTheReadsOfAnOutActualItsCalleeMayNotHaveWritten() {
    // The complete --format=json report of AdaLang Analyzer 1.19.1 run with --verify on the
    // analyzer's own tests/verification_fp117_unwritten_out.adb. Up to 1.8.4 every one of these
    // reads was proved safe: an out actual was taken to be initialized after a call whose callee
    // has a path that returns without writing the parameter.
    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(
      AdaLangAnalyzerJson.parse(readResource("adalanganalyzer/unwritten-out-report.json"))));

    assertThat(report.findings()).hasSize(18).hasSize(report.violationCount());
    assertThat(report.proofObligations()).hasSize(35).hasSize(report.proofObligationCount());

    // The read of the actual, in the statement after each of the five calls, with the
    // declaration of the object read: not proved where a path of the callee passes the write,
    // an error where the callee never writes the parameter, and proved where every path of the
    // callee writes it.
    List<AdaLangAnalyzerProofObligation> reads = report.proofObligations().stream()
      .filter(obligation -> obligation.kind().equals("initialization-check"))
      .filter(obligation -> List.of(69, 76, 83, 90, 97).contains(obligation.line()))
      .toList();
    assertThat(reads)
      .extracting(
        AdaLangAnalyzerProofObligation::operation, AdaLangAnalyzerProofObligation::outcome,
        AdaLangAnalyzerProofObligation::subjectLine)
      .containsExactly(
        org.assertj.core.groups.Tuple.tuple("Looped", "unproved", 66),
        org.assertj.core.groups.Tuple.tuple("Jumped", "unproved", 73),
        org.assertj.core.groups.Tuple.tuple("Blocked", "unproved", 80),
        org.assertj.core.groups.Tuple.tuple("Swallowed", "definite-error", 87),
        org.assertj.core.groups.Tuple.tuple("Whole", "proved-safe", 94));
    assertThat(reads).extracting(report::isIssue).containsExactly(true, true, true, true, false);
    assertThat(reads).allMatch(AdaLangAnalyzerProofObligation::hasSeparateSubject);
    assertThat(reads.get(3).isDefiniteError()).isTrue();
    assertThat(reads.get(3).sonarMessage()).isEqualTo(
      "Proof obligation [initialization-check] definite-error. Operation: Swallowed. Method: flow-analysis"
        + ". Why: object is uninitialized on every incoming path"
        + ". Evidence: initialization => false");

    // What each of the four callees owes is at its own parameter, and was unproved before too.
    assertThat(report.proofObligations())
      .filteredOn(obligation -> obligation.operation().equals("X") && report.isIssue(obligation))
      .extracting(AdaLangAnalyzerProofObligation::line, AdaLangAnalyzerProofObligation::hasSeparateSubject)
      .containsExactly(
        org.assertj.core.groups.Tuple.tuple(10, false),
        org.assertj.core.groups.Tuple.tuple(20, false),
        org.assertj.core.groups.Tuple.tuple(30, false),
        org.assertj.core.groups.Tuple.tuple(40, false));
    // The definite error, and the twelve obligations that are not proved.
    assertThat(report.proofObligations()).filteredOn(report::isIssue).hasSize(13);
  }

  @Test
  void importsAReadOfAnObjectThatAlwaysHoldsAValue() {
    // Obligations copied verbatim from an AdaLang Analyzer 1.8.5 --verify JSON report: the
    // division by a constant of a package. 1.8.4 left both unproved, not knowing the constant to
    // be initialized. The read is now proved by what the object is, with a method no
    // initialization check had before, and the division with it.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.8.5", "selectedPreset": "verify", "skippedChecks": 0},
        "filesScanned": 2,
        "newViolations": 0,
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 2, "provedSafe": 2, "definiteError": 0, "unproved": 0, "unreachable": 0, "unsupported": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/876046df75ffa68f", "kind": "division-by-zero", "status": "proved-safe", \
      "method": "abstract-interpretation", "file": "tests/verification_standing_values.adb", "line": 14, \
      "column": 25, "operation": "Bits", "assumptions": "", \
      "abstractState": "right operand is strictly negative or positive", \
      "explanation": "right operand range excludes zero", "imprecisionSource": "", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/5d8087f25eb5b368", "kind": "initialization-check", "status": "proved-safe", \
      "method": "static-evaluation", "file": "tests/verification_standing_values.adb", "line": 14, \
      "column": 25, "operation": "Bits", "assumptions": "", \
      "abstractState": "a constant, an in parameter or a loop parameter", \
      "explanation": "object holds a value wherever it is read", "imprecisionSource": "", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none", \
      "subject": {"file": "tests/verification_standing_values.ads", "line": 27, "column": 7}}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligations()).hasSize(2).hasSize(report.proofObligationCount());
    assertThat(report.proofObligations()).noneMatch(report::isIssue);
    AdaLangAnalyzerProofObligation read = report.proofObligations().getLast();
    assertThat(read.method()).isEqualTo("static-evaluation");
    assertThat(read.sonarMessage()).isEqualTo(
      "Proof obligation [initialization-check] proved-safe. Operation: Bits. Method: static-evaluation"
        + ". Why: object holds a value wherever it is read"
        + ". Evidence: a constant, an in parameter or a loop parameter");
    // The constant is declared in the specification of the package.
    assertThat(read.subjectFile()).isEqualTo("tests/verification_standing_values.ads");
    assertThat(read.hasSeparateSubject()).isTrue();
  }

  @Test
  void importsAComponentReadInTwoElementsOfAnArray() {
    // The complete --format=json report of AdaLang Analyzer 1.19.1 run with --verify on the
    // analyzer's own tests/verification_fp119_element_component.ads and .adb. Up to 1.8.5 a
    // component was one value for every element of its array, and the first two of these
    // obligations were proved safe: an assertion that two elements hold the same count, and a
    // division by a component that can be zero, under a condition on two elements that was
    // taken for one that cannot hold.
    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(
      AdaLangAnalyzerJson.parse(readResource("adalanganalyzer/element-component-report.json"))));

    assertThat(report.fileCount()).isEqualTo(2);
    assertThat(report.findings()).hasSize(1).hasSize(report.violationCount());
    assertThat(report.proofObligations()).hasSize(22).hasSize(report.proofObligationCount());

    // What is said of two elements is not proved; what is said of one element still is.
    assertThat(report.proofObligations().subList(0, 3))
      .extracting(
        AdaLangAnalyzerProofObligation::kind, AdaLangAnalyzerProofObligation::operation,
        AdaLangAnalyzerProofObligation::outcome)
      .containsExactly(
        org.assertj.core.groups.Tuple.tuple("assertion", "Row (1).Count = Row (2).Count", "unproved"),
        org.assertj.core.groups.Tuple.tuple("division-by-zero", "Mixed (2).Limit", "unproved"),
        org.assertj.core.groups.Tuple.tuple("assertion", "Same (1).Count = Same (1).Count", "proved-safe"));
    assertThat(report.proofObligations().subList(0, 3))
      .extracting(report::isIssue)
      .containsExactly(true, true, false);
    assertThat(report.proofObligations().get(1).sonarMessage()).isEqualTo(
      "Proof obligation [division-by-zero] unproved. Operation: Mixed (2).Limit. Method: abstract-interpretation"
        + ". Why: zero has not been excluded from the divisor"
        + ". Imprecision: the divisor range is unknown or contains zero");

    // With the two checks on the quotient, which were not proved before either.
    assertThat(report.proofObligations())
      .filteredOn(report::isIssue)
      .extracting(AdaLangAnalyzerProofObligation::ruleId, AdaLangAnalyzerProofObligation::line)
      .containsExactly(
        org.assertj.core.groups.Tuple.tuple("proof-obligation:assertion", 6),
        org.assertj.core.groups.Tuple.tuple("proof-obligation:division-by-zero", 15),
        org.assertj.core.groups.Tuple.tuple("proof-obligation:integer-overflow", 15),
        org.assertj.core.groups.Tuple.tuple("proof-obligation:range-check", 15));
  }

  @Test
  void importsWhatAConditionalAndACaseExpressionDecide() {
    // A finding and obligations copied verbatim from an AdaLang Analyzer 1.8.6 --verify JSON
    // report: a call whose precondition is "if Up then Amount > 5", and the assertion of a
    // function whose body is a case expression, which is false where it stands. 1.8.5 handed
    // neither expression to the solvers and left the three unproved, the precondition with the
    // reason unsupported-expression-kind. The precondition is now proved, and the assertion is a
    // definite error and a finding of the Known_Assertion_Failure check.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.8.6", "selectedPreset": "verify", "skippedChecks": 0},
        "filesScanned": 4,
        "newViolations": 1,
        "proofSummary": {"scope": "bounded scalar verification; unsupported boundaries are explicit", \
      "total": 3, "provedSafe": 2, "definiteError": 1, "unproved": 0, "unreachable": 0, "unsupported": 0},
        "findings": [
          {"ruleId": "Known_Assertion_Failure", \
      "message": "assertion condition is false here based on earlier state", \
      "explanation": "The incoming flow state makes the assertion condition False.", \
      "evidence": "SMT-LIB scalar VC; CVC5 and Z3 agreement required", \
      "file": "tests/verification_mutation_expression_forms.adb", "line": 57, "column": 22, \
      "severity": "High", "quality": "Reliability", "fingerprint": "a97f3943a5ac3645", "baseline": false}
        ],
        "proofObligations": [
          {"id": "proof/v1/61fc284d04482a69", "kind": "precondition", "status": "proved-safe", \
      "method": "external-prover", "file": "tests/verification_expression_forms.adb", "line": 18, "column": 7, \
      "operation": "Need_If (Flag, Chosen)", "assumptions": "", \
      "abstractState": "SMT-LIB scalar VC; CVC5 and Z3 agreement required", \
      "explanation": "actual arguments satisfy the precondition", "imprecisionSource": "", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/2f3cc706cd7c9136", "kind": "precondition", "status": "proved-safe", \
      "method": "external-prover", "file": "tests/verification_expression_forms.adb", "line": 18, "column": 7, \
      "operation": "Need_If", "assumptions": "", \
      "abstractState": "SMT-LIB scalar VC; CVC5 and Z3 agreement required", \
      "explanation": "actual arguments satisfy the precondition", "imprecisionSource": "", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/49c8eb4e9fee5c83", "kind": "assertion", "status": "definite-error", \
      "method": "external-prover", "file": "tests/verification_mutation_expression_forms.adb", "line": 57, \
      "column": 22, "operation": "Fits (Medium, Ten)", "assumptions": "", \
      "abstractState": "SMT-LIB scalar VC; CVC5 and Z3 agreement required", \
      "explanation": "assertion condition is false based on the incoming state", "imprecisionSource": "", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligations()).hasSize(3).hasSize(report.proofObligationCount());
    assertThat(report.proofObligations()).extracting(report::isIssue).containsExactly(false, false, true);
    assertThat(report.proofObligations().getFirst().sonarMessage()).isEqualTo(
      "Proof obligation [precondition] proved-safe. Operation: Need_If (Flag, Chosen). Method: external-prover"
        + ". Why: actual arguments satisfy the precondition"
        + ". Evidence: SMT-LIB scalar VC; CVC5 and Z3 agreement required");
    AdaLangAnalyzerProofObligation assertion = report.proofObligations().getLast();
    assertThat(assertion.isDefiniteError()).isTrue();
    assertThat(assertion.sonarMessage()).isEqualTo(
      "Proof obligation [assertion] definite-error. Operation: Fits (Medium, Ten). Method: external-prover"
        + ". Why: assertion condition is false based on the incoming state"
        + ". Evidence: SMT-LIB scalar VC; CVC5 and Z3 agreement required");

    // The finding is where the obligation is, and has the evidence of the obligation.
    assertThat(report.findings()).hasSize(1).hasSize(report.violationCount());
    assertThat(report.findings().getFirst())
      .extracting(
        AdaLangAnalyzerFinding::file, AdaLangAnalyzerFinding::line, AdaLangAnalyzerFinding::column,
        AdaLangAnalyzerFinding::ruleId, AdaLangAnalyzerFinding::evidence)
      .containsExactly(
        assertion.file(), assertion.line(), assertion.column(), "Known_Assertion_Failure", assertion.evidence());
  }

  @Test
  void importsWhatARecordGivenToACalleeDecides() {
    // An obligation copied verbatim from AdaLang Analyzer 1.8.6 and 1.8.8 --verify JSON reports
    // run on the analyzer's own tests/verification_record_actuals.ads and .adb: the precondition
    // of "Wants (Outer.Left)", a component of a record given for a record parameter. 1.8.6 did not
    // take the component the precondition reads for the component of Outer.Left, and left it
    // unproved. 1.8.7 proves it, and it is no longer an issue.
    String json186 = """
      {
        "analysisConfiguration": {"toolVersion": "1.8.6", "selectedPreset": "verify", "skippedChecks": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/cbcc7255199e7295", "kind": "precondition", "status": "unproved", \
      "method": "contract-transfer", "file": "tests/verification_record_actuals.adb", "line": 16, "column": 7, \
      "operation": "Wants (Outer.Left)", "assumptions": "", "abstractState": "", \
      "explanation": "precondition failure is not established, but absence is not proved", \
      "imprecisionSource": "current contract transfer does not certify safety", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;
    String json188 = """
      {
        "analysisConfiguration": {"toolVersion": "1.8.8", "selectedPreset": "verify", "skippedChecks": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/cbcc7255199e7295", "kind": "precondition", "status": "proved-safe", \
      "method": "external-prover", "file": "tests/verification_record_actuals.adb", "line": 16, "column": 7, \
      "operation": "Wants (Outer.Left)", "assumptions": "", \
      "abstractState": "SMT-LIB scalar VC; CVC5 and Z3 agreement required", \
      "explanation": "actual arguments satisfy the precondition", "imprecisionSource": "", "reasonCode": "", \
      "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report186 = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json186)));
    AdaLangAnalyzerReport report188 = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json188)));

    assertThat(report186.proofObligations()).hasSize(1).allMatch(report186::isIssue);
    assertThat(report186.proofObligations().getFirst().sonarMessage()).isEqualTo(
      "Proof obligation [precondition] unproved. Operation: Wants (Outer.Left). Method: contract-transfer"
        + ". Why: precondition failure is not established, but absence is not proved"
        + ". Imprecision: current contract transfer does not certify safety");
    assertThat(report188.proofObligations()).hasSize(1).noneMatch(report188::isIssue);
  }

  @Test
  void importsAFunctionOfARecordThatHasTheNameOfItsComponent() {
    // An obligation copied verbatim from an AdaLang Analyzer 1.8.8 --verify JSON report run on the
    // analyzer's own tests/verification_fp120_shared_name.ads and .adb: an assertion on a function
    // of two records X, one of them of a type with a component X. 1.8.2 to 1.8.7 took the value of
    // that record and of its component X for one symbol, so two records that agree in X gave the
    // function one result, and proved the assertion safe where it fails.
    String json = """
      {
        "analysisConfiguration": {"toolVersion": "1.8.8", "selectedPreset": "verify", "skippedChecks": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/7b6df6a613b9fb92", "kind": "assertion", "status": "unproved", \
      "method": "abstract-interpretation", "file": "tests/verification_fp120_shared_name.adb", "line": 17, \
      "column": 28, "operation": "Get_Y (X) = Get_Y (Inner_Object.X)", "assumptions": "", "abstractState": "", \
      "explanation": "assertion failure is not established, but the assertion is not proved", \
      "imprecisionSource": "abstract interpretation and the scalar VC portfolio did not certify it", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json)));

    assertThat(report.proofObligations()).hasSize(1).allMatch(report::isIssue);
    assertThat(report.proofObligations().getFirst().ruleId()).isEqualTo("proof-obligation:assertion");
    assertThat(report.proofObligations().getFirst().sonarMessage()).isEqualTo(
      "Proof obligation [assertion] unproved. Operation: Get_Y (X) = Get_Y (Inner_Object.X)"
        + ". Method: abstract-interpretation"
        + ". Why: assertion failure is not established, but the assertion is not proved"
        + ". Imprecision: abstract interpretation and the scalar VC portfolio did not certify it");
  }

  @Test
  void importsTheObligationsOfASubprogramThatUsesAccessTypes() {
    // Obligations copied verbatim from AdaLang Analyzer 1.8.8 and 1.8.9 --verify JSON reports run
    // on the analyzer's own tests/verification_access_values.ads and .adb: in a subprogram that
    // writes through an access value it is given, the read of a local and the assertion on the
    // local. A dereference put the subprogram outside the verified subset of 1.8.8, which left
    // every obligation in it unsupported, and so no issue. 1.8.9 takes it in: it proves the
    // assertion, which nothing written through the access value can reach, and not the range
    // check of the value read through it, which is now an issue.
    String json188 = """
      {
        "analysisConfiguration": {"toolVersion": "1.8.8", "selectedPreset": "verify", "skippedChecks": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/fbf29172f48f669d", "kind": "assertion", "status": "unsupported", "method": "none", \
      "file": "tests/verification_access_values.adb", "line": 92, "column": 22, "operation": "Mine = 1", \
      "assumptions": "", "abstractState": "", "explanation": "assertion has not been established", \
      "imprecisionSource": "outside bounded verification subset", "reasonCode": "", "blockingExpression": "", \
      "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/257d97b4984db474", "kind": "range-check", "status": "unsupported", "method": "none", \
      "file": "tests/verification_access_values.adb", "line": 90, "column": 14, "operation": "Q.all", \
      "assumptions": "", "abstractState": "", "explanation": "assigned value is outside the target subtype range", \
      "imprecisionSource": "outside bounded verification subset", "reasonCode": "", "blockingExpression": "", \
      "inlinePath": "", "configurationId": "none"}
        ]
      }
      """;
    String json189 = """
      {
        "analysisConfiguration": {"toolVersion": "1.8.9", "selectedPreset": "verify", "skippedChecks": 0},
        "findings": [],
        "proofObligations": [
          {"id": "proof/v1/fbf29172f48f669d", "kind": "assertion", "status": "proved-safe", \
      "method": "abstract-interpretation", "file": "tests/verification_access_values.adb", "line": 92, \
      "column": 22, "operation": "Mine = 1", "assumptions": "", "abstractState": "assertion condition => true", \
      "explanation": "assertion condition is true in the incoming state", "imprecisionSource": "", \
      "reasonCode": "", "blockingExpression": "", "inlinePath": "", "configurationId": "none"},
          {"id": "proof/v1/257d97b4984db474", "kind": "range-check", "status": "unproved", \
      "method": "abstract-interpretation", "file": "tests/verification_access_values.adb", "line": 90, \
      "column": 14, "operation": "Q.all", "assumptions": "", "abstractState": "", \
      "explanation": "range-check failure is not established, but absence is not proved", \
      "imprecisionSource": "this expression form is outside the scalar VC subset", \
      "reasonCode": "unsupported-expression-kind", "blockingExpression": "Q.all", "inlinePath": "", \
      "configurationId": "none"}
        ]
      }
      """;

    AdaLangAnalyzerReport report188 = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json188)));
    AdaLangAnalyzerReport report189 = parser.parse(AdaLangAnalyzerJson.mapOf(AdaLangAnalyzerJson.parse(json189)));

    assertThat(report188.proofObligations()).hasSize(2).noneMatch(report188::isIssue);
    assertThat(report189.proofObligations()).extracting(report189::isIssue).containsExactly(false, true);
    assertThat(report189.proofObligations().getLast().sonarMessage()).isEqualTo(
      "Proof obligation [range-check] unproved. Operation: Q.all. Method: abstract-interpretation"
        + ". Why: range-check failure is not established, but absence is not proved"
        + ". Imprecision: this expression form is outside the scalar VC subset"
        + ". Reason: unsupported-expression-kind. Blocked at: Q.all");
  }

  @Test
  void importsTheReadsOfAnAliasedParameterChangedWithoutItsName() {
    // The complete --format=json report of AdaLang Analyzer 1.19.1 run with --verify on the
    // analyzer's own tests/verification_fp121_aliased_parameter.ads and .adb. Up to 1.8.8 an
    // aliased parameter was taken to change only by its own name: read after a write through an
    // access value, or after a call that writes the object given for it, it was taken to hold
    // the value it had on entry, and these four obligations were proved safe. A parameter that
    // is not aliased is a copy, which nothing else changes, and the assertion on it is proved.
    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(
      AdaLangAnalyzerJson.parse(readResource("adalanganalyzer/aliased-parameter-report.json"))));

    assertThat(report.fileCount()).isEqualTo(2);
    assertThat(report.findings()).hasSize(7).hasSize(report.violationCount());
    assertThat(report.proofObligations()).hasSize(19).hasSize(report.proofObligationCount());

    assertThat(report.proofObligations().subList(0, 3))
      .extracting(
        AdaLangAnalyzerProofObligation::kind, AdaLangAnalyzerProofObligation::operation,
        AdaLangAnalyzerProofObligation::outcome)
      .containsExactly(
        org.assertj.core.groups.Tuple.tuple("assertion", "Seen = 1", "unproved"),
        org.assertj.core.groups.Tuple.tuple("assertion", "Read = 1", "unproved"),
        org.assertj.core.groups.Tuple.tuple("assertion", "Kept = 1", "proved-safe"));

    // The assertions on the two aliased parameters, and the range check of each read of one.
    assertThat(report.proofObligations())
      .filteredOn(report::isIssue)
      .extracting(
        AdaLangAnalyzerProofObligation::ruleId, AdaLangAnalyzerProofObligation::line,
        AdaLangAnalyzerProofObligation::column)
      .containsExactly(
        org.assertj.core.groups.Tuple.tuple("proof-obligation:assertion", 13, 22),
        org.assertj.core.groups.Tuple.tuple("proof-obligation:assertion", 21, 22),
        org.assertj.core.groups.Tuple.tuple("proof-obligation:range-check", 12, 15),
        org.assertj.core.groups.Tuple.tuple("proof-obligation:range-check", 20, 15));
    assertThat(report.proofObligations())
      .filteredOn(obligation -> obligation.kind().equals("range-check") && report.isIssue(obligation))
      .extracting(AdaLangAnalyzerProofObligation::sonarMessage)
      .containsOnly(
        "Proof obligation [range-check] unproved. Operation: V. Method: abstract-interpretation"
          + ". Why: range-check failure is not established, but absence is not proved"
          + ". Imprecision: this expression form is outside the scalar VC subset"
          + ". Reason: unsupported-expression-kind. Blocked at: V");
  }

  @Test
  void importsTheItemOfAReadAttributeAsWritten() {
    // The complete --format=json report of AdaLang Analyzer 1.19.1 run with --verify on the
    // analyzer's own tests/verification_fp122_read_item.adb, a procedure that gives its out
    // parameter Item to Character'Read and its out parameter Twice, never assigned, to
    // Character'Write. 'Read writes its second argument. Up to 1.8.8 that argument was taken for a
    // read, and the read of Item at 11:26 was a definite initialization error; 1.8.6 and 1.8.8
    // also had a finding of the Uninitialized_Output check on Item. Both are gone. What 'Write
    // reads is still a definite error.
    AdaLangAnalyzerReport report = parser.parse(AdaLangAnalyzerJson.mapOf(
      AdaLangAnalyzerJson.parse(readResource("adalanganalyzer/read-item-report.json"))));

    assertThat(report.findings()).hasSize(2).hasSize(report.violationCount());
    assertThat(report.findings())
      .extracting(AdaLangAnalyzerFinding::ruleId, AdaLangAnalyzerFinding::line)
      .containsExactly(
        org.assertj.core.groups.Tuple.tuple("Uninitialized_Output", 9),
        org.assertj.core.groups.Tuple.tuple("Missing_Depends_Contract", 6));
    assertThat(report.proofObligations()).hasSize(5).hasSize(report.proofObligationCount());

    // Nothing is said of the line of 'Read but that Strm is initialized.
    assertThat(report.proofObligations())
      .filteredOn(obligation -> obligation.line() == 11)
      .extracting(AdaLangAnalyzerProofObligation::operation, AdaLangAnalyzerProofObligation::outcome)
      .containsExactly(org.assertj.core.groups.Tuple.tuple("Strm", "proved-safe"));
    AdaLangAnalyzerProofObligation twice = report.proofObligations().stream()
      .filter(AdaLangAnalyzerProofObligation::isDefiniteError)
      .findFirst()
      .orElseThrow();
    assertThat(twice)
      .extracting(
        AdaLangAnalyzerProofObligation::line, AdaLangAnalyzerProofObligation::column,
        AdaLangAnalyzerProofObligation::operation, AdaLangAnalyzerProofObligation::subjectLine)
      .containsExactly(12, 27, "Twice", 9);
    assertThat(report.proofObligations()).filteredOn(AdaLangAnalyzerProofObligation::isDefiniteError).hasSize(1);

    // Twice still has an unproved check at the exit of the procedure; since 1.17.2 that of Item
    // is proved, 'Read giving Item a value.
    assertThat(report.proofObligations())
      .filteredOn(AdaLangAnalyzerProofObligation::isUnproved)
      .extracting(AdaLangAnalyzerProofObligation::line, AdaLangAnalyzerProofObligation::operation)
      .containsExactly(org.assertj.core.groups.Tuple.tuple(9, "Twice"));
    assertThat(report.proofObligations())
      .filteredOn(obligation -> obligation.line() == 8)
      .extracting(AdaLangAnalyzerProofObligation::operation, AdaLangAnalyzerProofObligation::outcome)
      .containsExactly(org.assertj.core.groups.Tuple.tuple("Item", "proved-safe"));
  }

  private static String readResource(String name) {
    try (InputStream stream = AdaLangAnalyzerJsonReportParserTest.class.getClassLoader().getResourceAsStream(name)) {
      if (stream == null) {
        throw new IllegalStateException("Missing test resource: " + name);
      }
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
