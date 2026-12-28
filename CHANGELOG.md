# Changelog

What each version of the plugin changes for a SonarQube user.

The version of the plugin is that of the AdaLang Analyzer it is aligned with,
so an entry says what the reports of that analyzer change in Sonar: which
issues appear, disappear, or move to another rule or severity. What the
analyzer itself changed is in
[its own changelog](https://github.com/mmartign/AdaLang_Analyzer/blob/main/CHANGELOG.md).
Versions before 1.8.3 are in the git history.

## 1.20.3 - 2026-12-26

Aligned with AdaLang Analyzer 1.20.3, which corrects what it got wrong on
SweetAda, an open-source framework for Ada systems on bare hardware.
The report formats, the rules and the command line are those of 1.20.2,
and the plugin reads the reports with no change. On the analyzer's
benchmark corpora the issues on obligations are the same 25,930. Of the
other issues, 1 closes in the reports made with `--verify` and 11 close
in those made with `--recommended`; none opens.

- **False issues that close.** `Unused_Variable`, `Unused_Parameter`,
  `Dead_Store` and `Overwritten_Assignment` on what is declared
  `with Unreferenced` or `with Unused`, or named in the pragma;
  `Dead_Store` and `Overwritten_Assignment` on a value stored through a
  renaming of a part of an object that is read under another name;
  `Uninitialized_Output` on an out parameter that a machine code
  insertion writes; and `Unused_With_Clause` on a clause that only a
  subunit needs.
- **Nothing to see for new obligations.** The report of `--verify` now has
  the reads of `@` in assignments such as `Head := @.all.Next;`, as
  unsupported. The plugin raises no issue on an unsupported obligation.

Added on 2026-12-28, in the plugin itself:

- **A clear message when Libadalang cannot be loaded.** A scan without the
  native libraries still fails, now with the reason, the
  `java.library.path` in use and what to install, instead of a bare
  `UnsatisfiedLinkError`. With the new
  `sonar.ada.libadalang.failOnError=false`, the scan skips the built-in
  analysis with a warning and still runs the other integrations. A project
  with no Ada file no longer needs the libraries.
- **The plugin builds from a fresh clone.** Maven stopped with "Could not
  resolve dependencies [...] com.adacore:libadalang", because the Java
  bindings are not on Maven Central. They are now in the repository.
- **A script builds the native libraries for Linux.**
  `scripts/build-native-libs-linux.sh` builds them from their sources, for
  Linux x86-64 with the GNU C library 2.34 or later when run on Ubuntu 22.04.
- **An archive to install on Linux x86-64,** with the plugin, the native
  libraries and AdaLang Analyzer, an installer and a self-test. See
  `packaging/linux`.
- **The Linux scanner wrapper works through a link on `PATH`,** as the README
  suggests, instead of stopping because it did not find its helper script.

## 1.20.2 - 2026-12-20

Aligned with AdaLang Analyzer 1.20.2, which corrects what it got wrong on
three open-source Ada projects. The report formats, the rules and the
command line are those of 1.20.1, and the plugin reads the reports with
no change. On the analyzer's benchmark corpora the issues on obligations
are the same 25,930. Of the other issues, 12 close and none opens in the
reports made with `--verify`; in those made with `--recommended`, 10
close and 4 `Unclosed_File_Handle` open, all 4 right.

- **False issues that close.** Among them `Uninitialized_Output` on a
  parameter set by a function called in a `return` or an assignment,
  `Unused_Variable` on names such as `Dummy` and `Ignored`,
  `Unused_With_Clause` on a clause that only the body of the package
  needs, `Missing_Global_Contract` on a constant whose value is a call of
  a function with `Global => null`, and `Same_Operand` on `F /= F`, the
  test for a NaN.
- **False definite errors that close.** `X / 1.0e-20` is no longer a
  division by zero, nor `Post => False` under a precondition a
  postcondition known to fail. An object whose access value was given to
  a call, and whose declaration names others too, is unproved instead of
  a definite initialization error.
- **Issues that can open.** `Unclosed_File_Handle` on a file left open in
  a `begin ... exception ... end` block or by one of its handlers, and
  `Uninitialized_Output` on an out parameter that a return in a block, or
  a handler that completes, leaves unset.
- **A reason that is new.** An obligation whose formula passes a million
  characters is unproved with the reason `term-too-large`, which the
  issue shows as it shows the others. Before, the analyzer could take
  gigabytes of memory on such code and the scan with it. The limit is on
  the size of the formula, not on the time spent: where a scan took very
  long, `timeoutSeconds` still ends it.

## 1.20.1 - 2026-12-13

Aligned with AdaLang Analyzer 1.20.1, which proves more under `--verify`.
The report formats, the rules and the command line are those of 1.20.0,
and the plugin reads the reports with no change. On the analyzer's
benchmark corpora run with `--verify` the issues on obligations go from
25,944 to 25,930: 14 close and none opens. No other issue changes.

- **Fewer unproved issues after a call.** An object declared outside the
  subprogram verified keeps what is known of it across a call that cannot
  write it, by what the analyzer knows of the callee's effects or, short
  of that, by the callee's `Global` aspect, when it gives neither the
  object nor a state abstraction that holds it the mode `Output` or
  `In_Out` (`Global => null` and inputs only write nothing; an item
  without a mode counts as written). Before, every call made every such
  object unknown again. The 14 issues that close are all in Tokeneer: 9
  postconditions, 3 range checks, the preservation of a loop invariant
  and a precondition.
- **Loops reached from more than one place.** A loop the analyzer
  summarizes starts from what all the paths that reach it say alike,
  instead of from nothing known. On the corpora this closes no issue by
  itself.
- **`--jobs` from Alire.** Installed with Alire, 1.20.1 is the first
  analyzer whose `--jobs` workers end when it does; the GitHub archives
  of 1.20.0 already had that.

## 1.20.0 - 2026-12-12

Aligned with AdaLang Analyzer 1.20.0, which can analyze the sources in
several processes. The report formats and the rules are those of 1.19.1,
and the plugin reads the reports as before. On the analyzer's ten
benchmark corpora, every finding and every obligation of 1.20.0 is the
one 1.19.1 gave.

- **A faster scan in several processes.** `--jobs=<n>` in `extraArgs`
  (`0` or `auto`: one process for each processor) analyzes the sources in
  `<n>` processes, and the report is the one of a single process, so the
  issues are the same. On the analyzer's ten corpora, `--verify` takes
  406 s with `--jobs=8` instead of 917 s on macOS. Each process needs
  about the memory of a whole run (AWS: 0.5 GB in one process, 4.3 GB
  with `--jobs=8`): choose `<n>` by the memory of the scan's machine.
- **The analyzer's own processes end with it.** When the analyzer
  outlasts `timeoutSeconds`, the plugin now ends the processes it started
  (its workers with `--jobs`, its solvers with `--verify`) together with
  it; before, they went on after the failed scan.
- **Line checks.** `Long_Line`, `Trailing_Whitespace`,
  `Malformed_Requirement_Trace` and `Suppression_Without_Rationale` now
  print the line they are about, with carets under what they report.
  When the plugin runs the analyzer, or imports a text report, the issue
  covers those characters (the part past the length limit, the trailing
  blanks) instead of the first of them; a line that holds only blanks is
  read as a line too. A comment `adalang-analyzer: ignore <check>` on the
  line now suppresses these findings, and their fingerprints change: a
  `--baseline` file written by an earlier analyzer matches none of them,
  so they come back as issues until the baseline is written again.
- **One message.** An `Imprecision` that quotes an error Libadalang raised
  again from its caches no longer ends in " (memoized)". On the corpora,
  the text of one AWS issue changes.

## 1.19.1 - 2026-12-11

Aligned with AdaLang Analyzer 1.19.1, which runs `--verify` faster. The
report formats, the rules and the command line are those of 1.19.0, and
the plugin reads the reports with no change. On the analyzer's benchmark
corpora, with every preset, no issue opens or closes.

- **A faster scan with `--verify`.** The analyzer starts its solvers
  without forking itself, and keeps a process of each solver running for
  all the queries of a run instead of starting a solver for each query.
  On its ten benchmark corpora, `--verify` takes 933 s instead of 1,552 s
  on macOS (AWS 119 s -> 39 s, libkeccak 490 s -> 200 s). While the
  analyzer runs, the scan's machine shows a few CVC5 and Z3 processes;
  they end with it.

## 1.19.0 - 2026-12-11

Aligned with AdaLang Analyzer 1.19.0, which takes the edition of Ada of
each source into account and can raise issues only on what changed since
a git revision. Its reports gain fields the plugin does not need (the
profile of each finding, the edition of each source, the scope of the
run), and the plugin reads them with no change. No issue on a `--verify`
obligation changes.

- **Two profiles.** `preset` takes `profile=bug-risk` (67 rules of
  defects, risks and portability), `profile=style` (46 rules of style and
  modernization) or `profile=bug-risk,style`. Two new rules come with
  them: `Obsolescent_Feature` (style), what a later edition of Ada made
  obsolescent (RM Annex J) or removed, and `Reserved_Word_Identifier`
  (bug-risk), identifiers that a later edition made reserved words. No
  other preset enables them.
- **Editions of Ada.** The analyzer takes the edition of each source from
  its pragma `Ada_83` .. `Ada_2022`, from its project's `-gnat83` ..
  `-gnat2022` switch, or else from `--ada-version` in `extraArgs`
  (default 2022). Advice that needs a later edition (`Use_If_Expression`,
  `Use_For_Of_Loop`, `Missing_Overriding_Indicator`, ...) is no longer an
  issue in a source of an earlier one.
- **Issues only on what changed.** With `--changed-since=<revision>` and
  `--style-scope=changed-lines` in `extraArgs`, the style rules raise
  issues only on the lines changed since the revision; `--scope` does the
  same for every rule, and the items `ada95` .. `ada2022` keep the issues
  of the sources of that edition or a later one. The scan's checkout
  needs the history back to the revision.
- **Issues that close and open.** On the analyzer's benchmark corpora,
  with every preset: 17 `No_Compiler_Extensions` issues on pragmas the
  language defines close (`Elaborate_Body`, `Attach_Handler`, ...), 8
  `Infinite_Loop` issues on the loop of a task body close, 8
  `Use_If_Expression` issues close in a source that says `pragma Ada_95`,
  and 5 `No_Unchecked_Conversion` issues open, on instances of
  `Unchecked_Conversion` by its Ada 83 name.
- **Messages.** The message of a `No_Compiler_Extensions` issue on a
  pragma whose name has several words names it as written (`ada_2022`,
  not `ada-2022`). An analyzer baseline given with `--baseline` in
  `extraArgs` and written by 1.18.1 or earlier no longer matches those
  findings: write it again.

## 1.18.1 - 2026-12-10

Aligned with AdaLang Analyzer 1.18.1, which proves more under `--verify`
and says when a solver does not run. The report formats, the rules and
the command line are those of 1.18.0, and the plugin reads the reports
with no change. On the analyzer's benchmark corpora run with `--verify`
the issues on obligations go from 26,011 to 25,944: 67 close and none
opens. No other issue changes.

- **Fewer unproved issues on array components.** A component declared
  with an index constraint of static bounds or of discriminants of its
  record has the bounds it gives, so `URI_String (I)` of a component
  `URI_String : String (1 .. Length)` is no longer an issue where `I` is
  known to be in `1 .. Length`. 29 of the issues that close are these (CoAP-SPARK 21,
  gnatcoll-core 4, AWS 4).
- **Fewer unproved issues on `X'Old` and on function results.** `X'Old`
  of an array has the bounds of `X` (Project_Bias 17, CoAP-SPARK 3), and
  the bounds of the array a function returns are those its return
  statements give, or, at a call, those its postcondition says
  (`F'Result'Length = ...`; CoAP-SPARK 11, AWS 6, SPARKNaCl 1).
- **A warning when a solver does not run.** When the plugin runs the
  analyzer with `--verify` and CVC5 or Z3 is not found or does not start,
  the scan log shows a warning that names the solver and what it printed
  (`AdaLang Analyzer: the solver Z3 (...) does not answer: ...`). The
  issues on the obligations that need the solvers then say
  `Imprecision: CVC5/Z3 prover portfolio is unavailable`. Before, nothing said
  that the solvers had not run. The Linux archive of the analyzer
  now carries a Z3 that starts on Ubuntu 22.04 and Debian 12; on those
  systems the archives of 1.17.2 to 1.18.0 proved nothing that needs the
  solvers. Set `ADALANG_CVC5` and `ADALANG_Z3` in the scanner's
  environment to use other solvers.

## 1.18.0 - 2026-12-07

Aligned with AdaLang Analyzer 1.18.0, which reads Rational Apex and ApexAda
views. On the analyzer's benchmark corpora its findings and proof
obligations do not change, so no issue opens or closes there: run with
`--verify`, the issues on obligations stay at 26,011. The report formats,
the rules and the command line are those of 1.17.11, and the plugin reads
the reports with no change.

- **Apex and ApexAda sources.** Apex names the files of a unit
  `unit.1.ada` (specification) and `unit.2.ada` (body). `.ada` is one of
  the plugin's default Ada suffixes, so with `sonar.sources` set to a view
  these files are indexed and passed to the analyzer, which finds their
  units by what the files hold. Give the views it imports in
  `sonar.ada.adalang.extraArgs`, one `--apex-import=<dir>` each; the
  analyzer's `--apex-view` is not needed, as the plugin passes the files
  itself. If the scanner indexes Apex's `.Rational` directories, leave
  them out with `sonar.exclusions=**/.Rational/**`.
- **Compiler checks on such files.** `Compiler_Warning`,
  `Compiler_Style_Check` and `Compiler_Restriction` issues can now appear
  on sources whose file names are not GNAT's, such as `unit.1.ada`: the
  analyzer gives GNAT a mapping file, where before it warned that it could
  not compile them.

## 1.17.11 - 2026-12-04

Aligned with AdaLang Analyzer 1.17.11, which proves more under `--verify`.
The report formats, the rules and the command line are those of 1.17.10,
and the plugin reads them with no change. On the analyzer's benchmark
corpora run with `--verify` the issues on obligations go from 26,191 to
26,011: 180 close and none opens. No other issue changes.

- **Fewer unproved issues on arrays read through an access value.** The
  array `X.all` designates has the bounds of `X`, so an index or a slice
  of `Ctx.Buffer.all` that a precondition or a predicate places between
  `Ctx.Buffer'First` and `Ctx.Buffer'Last` is no longer an issue. 121 of
  the issues that close are these (CoAP-SPARK 113, mostly range and index
  checks in the code RecordFlux generates; gnatcoll-core 4 and AWS 4, the
  length check of `T (X'Range) := X.all`).
- **Fewer unproved issues on local arrays of SPARK code.** A local array
  has the bounds its declaration gives -- its index constraint, or the
  bounds of its initial value -- so `Data (L)` after
  `Data : constant Bytes := Buf (F .. L)` is no longer an issue. 59 of the
  issues that close (Tokeneer 24, libkeccak 15, CoAP-SPARK 13,
  Project_Bias 5, SPARKNaCl 2).

## 1.17.10 - 2026-12-03

Aligned with AdaLang Analyzer 1.17.10, which proves more under `--verify`.
The report formats, the rules and the command line are those of 1.17.9,
and the plugin reads them with no change. On the analyzer's benchmark
corpora run with `--verify` the issues on obligations go from 26,276 to
26,191: 85 close and none opens. No other issue changes.

- **Fewer unproved issues in the alternatives of a `case` statement.**
  The statements of an alternative are checked knowing that the selector
  is one of the alternative's choices: `Need_Two (Y)` under `when 2 =>`,
  with `Pre => X = 2`, is no longer an issue. 15 of the issues that close
  are these (CoAP-SPARK 8, Tokeneer 6, AWS 1).
- **Fewer unproved issues after calls of functions with a
  postcondition.** Where a function of its arguments is called and its
  precondition holds, what its postcondition says of its result is known:
  70 of the issues that close (CoAP-SPARK 40, Project_Bias 28,
  gnatcoll-core and AWS 1 each), most in the code RecordFlux generates.

## 1.17.9 - 2026-12-02

Aligned with AdaLang Analyzer 1.17.9, which proves more under `--verify`.
The report formats, the rules and the command line are those of 1.17.8,
and the plugin reads them with no change. On the analyzer's benchmark
corpora run with `--verify` the issues on obligations go from 26,558 to
26,276: 283 close and 1 opens. No other issue changes.

- **Fewer unproved overflow issues on integer types declared `range L ..
  H`.** With GNAT, an operation of such a type is proved from the base
  range GNAT chooses for it (the smallest of 8, 16, 32 and 64 bits that
  holds the range), not only from the part the language guarantees:
  `Last + 1` past the last value of the type is no longer an issue. 98 of
  the issues that close are these (CoAP-SPARK 71, Saatana 15, libkeccak
  and Tokeneer 4 each, gnatcoll-core and AWS 2 each). The sources of an
  ObjectAda project keep the guaranteed part, as ObjectAda chooses base
  ranges its own way.
- **Fewer unproved issues in loops that hold loops.** A loop invariant is
  proved preserved through an iteration that runs a nested loop, and the
  checks that need it are proved with it: 185 of the issues that close
  (libkeccak 170, SPARKNaCl 10, CoAP-SPARK 5).
- **One issue opens:** the overflow check of `Num_Bytes_Processed
  (Ctx'Old) + Byte_Count (Data'Length)` in the postcondition of
  libkeccak's KangarooTwelve `Update` is unproved again.
- **Windows scans that run the analyzer resolve names again.** Sonar gives
  the plugin the paths of the files it indexes with forward slashes
  (`C:/project/src/unit.adb`), and the plugin passes them on. Up to 1.17.8
  the analyzer could then analyze a body without its specification or the
  other units it names, with their types unresolved and fewer checks.
  Expect more obligations on such a scan after the upgrade, and issues on
  those left unproved.

## 1.17.8 - 2026-11-30

Aligned with AdaLang Analyzer 1.17.8, which uses a project's own run-time
library to resolve names. The report formats, the rules and the command
line are those of 1.17.7, and the plugin reads them with no change. On the
analyzer's benchmark corpora run with `--verify` the issues on obligations
stay at 26,558: none closes and none opens.

- **Projects with their own run-time get their checks back.** With `-P`, a
  project that names its run-time (`for Runtime ("Ada") use ...`, as
  bare-metal and kernel code does) has `System`, `Interfaces` and `Ada`
  resolved against it, so a call of what only that run-time declares is
  analyzed instead of dropped with a "recoverable analysis failure"
  warning. Expect more obligations in Sonar on such a project, and issues
  on those left unproved: on the Ironclad kernel (x86_64) `Unsupported`
  obligations go from 392 to 98, 188 more are proved, and the issues on
  obligations go from 17,667 to 17,842.
- **Fewer false `Wrong_Parameter_Mode` issues.** An `in out` parameter
  whose address or an access value to it is given to a call or taken in an
  expression (`Atomic_Clear (Lock.Is_Locked'Address)`, an overlay at
  `Param'Address`) is no longer "only read; use mode in". On the benchmark
  corpora the rule goes from 44 issues to 36 under `--recommended`; two of
  the issues that close across the corpora and the repositories the
  analyzer is tried on were right.
- **Fewer unproved issues after an address conversion.** Under `--verify`,
  a call of `To_Pointer` or `To_Address` of
  `System.Address_To_Access_Conversions` no longer throws away what was
  known of every object when the run-time declares them without a
  `Global` aspect.
- **One more false `Uninitialized_Output` shape closed:** an out parameter
  given a value by an aggregate as the first statement, before anything
  that can raise.

## 1.17.7 - 2026-11-28

Aligned with AdaLang Analyzer 1.17.7, which fixes what running it on the
Ironclad kernel (a SPARK and Ada kernel) showed. The report formats, the
rules and the command line are those of 1.17.6, and the plugin reads them
with no change. On the analyzer's benchmark corpora run with `--verify`
the issues on obligations stay at 26,558: none closes and none opens.

- **Fewer false `Uninitialized_Output` issues.** An out parameter given a
  value before anything that can raise is no longer an issue on the path
  of an exception handler, and neither is one written by `for C of Buffer
  loop C := ...`, through an object declared at its address, or by a call
  it is passed to as a view conversion (`Get (Unsigned_32 (Result))`). On
  the benchmark corpora the rule goes from 71 sites to 69; on Ironclad 25
  issues close in each configuration.
- **Fewer false issues of three other rules.** `Overwritten_Assignment`
  no longer raises one on a flag that an exception handler reads
  (`Locked := True;`, code that can raise, `Locked := False;`),
  `Global_Contract_Mismatch` on an `Output` global that a called
  subprogram without a `Global` aspect gives a value first, and
  `Infinite_Loop` on a loop left by a `goto`.

## 1.17.6 - 2026-11-27

Aligned with AdaLang Analyzer 1.17.6, which fixes what running it on
coreboot's libgfxinit and libhwbase (SPARK code that ships in firmware)
showed. The report formats, the rules and the command line are those of
1.17.5, and the plugin reads them with no change. On the analyzer's
benchmark corpora run with `--verify` the issues on obligations go from
26,561 to 26,558: 3 close and none opens.

- **Far fewer issues on `Global` contracts.** `Global_Contract_Mismatch`
  did not know state abstractions: with `Global => (Output => S)`, every
  read or write of a part of `S` was an issue, and a body was not held to
  its `Refined_Global`. On the benchmark corpora its issues go from 617
  sites to none, all of them false.
- **`Missing_Global_Contract` follows SPARK's own rule.** A subprogram that
  reads only constants whose value depends on no variable is no longer an
  issue; one that reaches state only through a callee whose `Global` names
  a state abstraction (`Ada.Text_IO`'s `File_System`,
  `Interfaces.C.Strings`' `C_Memory`) now is, as GNATprove would generate
  a `Global` for it. Expect a few new issues of that kind; on the benchmark
  corpora the rule goes from 1,498 sites to 796.
- **Fewer false findings elsewhere.** `Wrong_Parameter_Mode` (79 to 50
  sites), `Uninitialized_Output` (85 to 71) and `Dead_Store` (182 to 177)
  close issues on loops that always run at least once, on out parameters
  with relaxed initialization and on `in out` parameters written on some
  paths only; `Depends_Contract_Mismatch` no longer raises issues on a
  state a package names in its own contracts, on a call in `pragma Debug`
  or on the states of two instances of one generic.
- **3 issues on obligations close.** Three `data-dependencies`
  obligations of Tokeneer are proved: their bodies read an `Output`
  global only after giving it a value, which the analyzer now sees through
  a callee's `Refined_Global`, a record written a component at a time and
  a plain loop.

## 1.17.5 - 2026-11-26

Aligned with AdaLang Analyzer 1.17.5, which fixes what running it on
thirteen more GitHub repositories showed. The report formats, the rules
and the command line are those of 1.17.4, and the plugin reads them with
no change. On the analyzer's benchmark corpora nothing changes: the issues
on obligations stay at 26,561, and no finding opens or closes.

- **Checks that were hidden now show.** With `--verify`, `-1` written for
  a modular type was taken for the integer -1, so a branch under `if V =
  -1 then` (`V` an `Unsigned_32`) was `Unreachable` and its checks raised
  no issue; an assertion `V /= -1` was proved. Those checks now get their
  real verdict, and an issue where they can fail. `Constant_Condition` no
  longer calls such a condition always false.
- **Fewer false findings on code like the GitHub repositories.** On those
  repositories and the eleven of 1.17.4, 20 issues close and none opens:
  `Uninitialized_Read` on an assignment by expanded name (`G.X := N;`), on
  the object of a parenthesized `T'Asm_Output`, and on the default of a
  formal read where the subprogram is declared rather than at the call;
  `Unclosed_File_Handle` on a file closed by `Delete`; and 2 definite
  initialization errors on a parenthesized `T'Asm_Output` close.

## 1.17.4 - 2026-11-23

Aligned with AdaLang Analyzer 1.17.4, which fixes what running it on
eleven GitHub repositories showed. The report formats, the rules and the
command line are those of 1.17.3, and the plugin reads them with no
change. On the analyzer's benchmark corpora run with `--verify` the issues
on obligations stay at 26,561: no obligation changes its verdict.

- **Fewer findings, all of them false.** On the corpora 4
  `Overwritten_Assignment` issues close in every lane (AWS 3, gnatcoll-core
  1): a value given to an object of a package that a call between the two
  assignments can read, such as a flag set around a callback. With
  `--recommended`, 3 `Uninitialized_Read` issues close as well (AWS 2,
  gnatcoll-core 1): an object whose access value a call in an assignment is
  given, which the call may store into.
- **Fewer false findings on code like the GitHub repositories.** On the
  eleven repositories, 17 issues close and none opens: `Uninitialized_Read`
  on the `out` actual of a call nested in another call or of a call in
  prefix notation that does not resolve, `Constant_Condition` on what a
  function called with no actual writes, and `Overwritten_Assignment` on an
  object of a package that the tasks a call starts read.
- **One more right finding.** `Uninitialized_Read` now reports an object
  read as an index or as the operand of a conversion in a condition
  (`if A (I) > 0 then`) before it has a value.

## 1.17.3 - 2026-11-22

Aligned with AdaLang Analyzer 1.17.3, which fixes what running it on 57
more Alire crates showed. The report formats, the rules and the command
line are those of 1.17.2, and the plugin reads them with no change. On the
analyzer's benchmark corpora run with `--verify` the issues on obligations
go from 26,650 to 26,561: 97 close and 8 open.

- **97 issues close.** 87 unproved `integer-overflow` obligations are
  proved: each is an operation of a static expression, such as `2**32`,
  which is evaluated exactly. 10 unproved `initialization-check`
  obligations are gone, raised where nothing is read: at the name of a
  formal in a named association, or at an `out` actual, of a call through
  an access-to-subprogram object named with a package prefix.
- **8 issues open.** 8 obligations that 1.17.2 proved are unproved
  (gnatcoll-core 6, AWS 2): each follows a call that is now known to reach
  a subprogram whose effects are not known, through a call with no actual
  that 1.17.2 did not take for a call.
- **Fewer definite errors on code like the Alire crates.** Issues of high
  severity close where 1.17.2 reported a definite error that was false: the
  read of an `out` parameter that a nested subprogram writes, an overflow
  in a static expression (`-2**63`), a postcondition on what machine code
  reads, the `out` actuals of a call through an access-to-subprogram
  object named with a package prefix.
- **Fewer findings, all of them false.** On the corpora 5
  `Uninitialized_Output` (an `out` parameter a nested subprogram writes)
  and 2 `Infinite_Loop` (a loop left by an `exit` that names it from a
  nested loop) close on AWS, and 8 `Constant_Condition` (a `while`
  condition the body changes) on CubeDOS and libkeccak.
- **More `Exception_Propagation` findings, right ones.** 6 open on AWS:
  calls that reach an explicit `raise` through a call with no actual,
  which 1.17.2 did not follow.

## 1.17.2 - 2026-11-21

Aligned with AdaLang Analyzer 1.17.2, the first released with archives of
the analyzer and its solvers, which also fixes what running it on 35 Alire
crates showed. The report formats, the rules and the command line are
those of 1.17.1, and the plugin reads them with no change. On the
analyzer's benchmark corpora run with `--verify` the issues on obligations
go from 26,567 to 26,650: 106 open and 23 close.

- **106 issues open.** The analyzer now has an `initialization-check` at
  each target name, `@`, which reads the target of its assignment and was
  not checked: 335 such obligations on AWS and 4 on CoAP-SPARK, of which
  106 on AWS are unproved. Where the target has no value on any path the
  obligation is a definite error, of high severity; the corpora have none.
- **23 issues close.** 18 unproved `initialization-check` obligations are
  gone, raised where nothing is read: at the object a renaming names, at
  an argument of a pragma such as `pragma Unreferenced`, at the name of a
  formal in a named association, at the object of a view conversion given
  as an `out` actual, and at an `out` actual of a call through an access
  value. 5 are proved: the item of `T'Read` and the object of a view
  conversion given as an `out` actual have a value after the call.
- **Fewer findings, all of them false.** On the corpora 54 findings close
  (each read in the sources): `Dead_Store` (17) and
  `Overwritten_Assignment` (3), the value of a call made for its effect or
  one a target name reads; `Use_After_Free` (14) and `Double_Free` (8), a
  use or a second free the Free does not reach, or of the same object it
  sets to null; `Uninitialized_Read` (10), an object given a value through
  its access value or address; one `Aliasing_Between_Parameters` (a
  scalar given to an `in` and an `out` parameter, which SPARK allows) and
  one `Repeated_Statement` (a device register written twice).
- **Use_After_Free and Double_Free on copies.** `Use_After_Free` also
  reports a dereference of a copy of the access value made before the
  Free, and `Double_Free` a Free of such a copy, with "a copy of <P>" in
  the message.

## 1.17.1 - 2026-11-20

Aligned with AdaLang Analyzer 1.17.1, which fixes what running it on Alire
showed. The report formats, the rules and the command line are those of
1.17.0, and the plugin reads them with no change. On the analyzer's
benchmark corpora run with `--verify` the issues on obligations go from
26,565 to 26,567: five open and three close.

- **Five issues open.** Five `data-dependencies` obligations that were
  proved safe are unproved, four on Tokeneer and one on SPARKNaCl. The
  analyzer now checks that a body reading a global its `Global` aspect
  lists as `Output` gives the whole global a value first; it does not yet
  follow one given its value a component or an element at a time, or in a
  loop. The issue message gives the reason as its imprecision:
  "Imprecision: <global> may be read before it is written and is listed
  as Output".
- **Three issues close.** Three unproved `initialization-check`
  obligations of gnatcoll-core are gone: the object named before the dot
  of a call in prefix notation, given to an `out` formal, is no longer
  also taken as read.
- **Fewer findings.** Outside code declared SPARK, `Uninitialized_Output`
  no longer reports an `out` parameter whose type keeps a value however
  the subprogram returns (tagged, controlled, access, or with defaults):
  16 of its issues close on gnatcoll-core and 35 on AWS.
  `Uninitialized_Read` follows the calls of nested procedures, and no
  longer reports a read under a guard in a loop that writes the object
  later: 2 of its issues close on gnatcoll-core with `--recommended`.
- **Guarded calls.** A call whose actuals make its precondition false, but
  which is reached only through a guard the analysis does not establish,
  is an unproved precondition instead of a definite error: its issue goes
  from high to medium severity, and its `Known_Precondition_Failure` issue
  closes. None of the benchmark corpora has such a call.

## 1.17.0 - 2026-11-19

Aligned with AdaLang Analyzer 1.17.0, which reads ObjectAda project files,
runs on Windows, and reads a source with CR LF line ends as the same source
with LF ends. On the analyzer's benchmark corpora its findings and proof
obligations do not change, so no issue opens or closes there: run with
`--verify`, the issues on obligations stay at 26,565.

- **ObjectAda project files.** `sonar.ada.adalang.projectFile` can name
  the `.prj` file the ObjectAda IDE saves (checked on those of Aonix
  ObjectAda 7.2, ObjectAda 9.1 and PTC ObjectAda64 10). The plugin passes it
  with `-P`, as it does a `.gpr`
  file, and the analyzer analyzes the sources it lists. The analyzer's
  earlier versions refuse such a file.
- **Windows.** The analyzer runs on Windows, as `adalang_analyzer.exe`. Its
  SARIF reports give a file outside the directory it ran in as a
  `file:///C:/...` URI: the plugin now reads such a URI as the path it
  names, where it took the whole URI for a path, which Java on Windows
  rejects. A report path that is no valid path on the scanner's host, such
  as one written on another system, no longer stops the import: it is
  matched by its project-relative suffix like any path from another
  checkout.
- **CR LF sources.** On sources with CR LF line ends, the analyzer's
  `Long_Line` no longer counts the CR, and `Trailing_Whitespace` and
  `Malformed_Requirement_Trace` find what the CR hid, so issues of these
  rules can close or open on such files. The analyzer's fingerprints of
  findings on them change too; the plugin does not use fingerprints.

## 1.16.1 - 2026-11-17

Aligned with AdaLang Analyzer 1.16.1. The analyzer's results do not
change, so no issue opens or closes: on its benchmark corpora run with
`--verify` the issues on obligations stay at 26,565. The plugin reads the
reports with no change.

- **Obligation ids.** Every obligation id in the reports is new
  (`proof/v2/...`) and no longer depends on where the sources were checked
  out. The plugin does not use these ids, so no issue is affected.
- **Two new report fields.** `analysisConfiguration.solverLimit`, and with
  `--verify` `solverStatistics`, say what the external solvers were given
  per query and how many of their runs a time limit stopped. The plugin
  ignores both.
- **Reproducible verification.** With `--solver-steps=<n>`, a `--verify`
  run settles the same obligations on any host that has the same solver
  binaries, so the same sources raise the same issues wherever the analysis
  runs. The plugin imports those reports as it imports any other.

## 1.16.0 - 2026-11-15

Aligned with AdaLang Analyzer 1.16.0. The report formats, the methods, the
reason codes, the rules and the command line are those of 1.15.2, and the
plugin reads them with no change; there is one new kind of obligation,
`non-aliasing`, which gets its rule, `proof-obligation:non-aliasing`, from
the kind as every other does. Expect far fewer issues: the analyzer keeps
the predicates of what a loop writes at its head and where branches meet,
follows state abstractions through their refined contracts, knows the
bounds of string literals, catenations and components, and takes the
constants of record and array types to have a value. On the analyzer's
benchmark corpora run with `--verify` the issues on obligations go from
29,263 to 26,565: 2,699 close and one opens.

- **Fewer issues.** 2,699 obligations move from unproved to proved safe,
  so their issues close: 2,087 `initialization-check`, 293
  `integer-overflow`, 135 `precondition`, 71 `predicate-check`, 66
  `termination`, 16 `data-dependencies`, 11 `assertion`, 11
  `range-check` and 9 others; AWS 1,242, tokeneer 461, CoAP-SPARK 360,
  GNATcoll 291, CubedOS 144, SPARKNaCl 101, libkeccak 81, Saatana 15 and
  Project Bias 4.
- **One issue opens.** A postcondition of libkeccak's generic MonkeyWrap
  (`State_Of (Ctx) = Auth_Data` of `Update_Auth_Data`) that 1.15.2 proved
  is unproved.
- **Non-aliasing checks.** 46 `non-aliasing` obligations are added on the
  corpora (libkeccak 37, CoAP-SPARK 9), all proved, so none raises an
  issue; where the analyzer cannot show two actuals apart the obligation is
  unproved and raises one.
- **One definite error, and a finding.** In CubedOS a precondition issue
  that was unproved is now a definite error, with a
  `Known_Precondition_Failure` finding beside it: `Handle_Add_Request`
  calls `Add_Request_Decode`, whose precondition can never hold there.
  GNATprove reports the call too.

No other finding changes on the corpora. The other presets report the same
obligations as with 1.15.2.

## 1.15.2 - 2026-11-14

Aligned with AdaLang Analyzer 1.15.2. The report formats, the kinds of
obligation, the methods, the reason codes, the rules and the command line
are those of 1.15.1, and the plugin reads them with no change. Expect
fewer issues, in code RecordFlux generates most of all: the analyzer now
carries the precondition of a generic subprogram into its body, takes the
predicates of the components of a parameter to hold on entry, reads an
expression function through a renaming, and folds `2 ** N` where `N` is a
number. No obligation is added or removed. On the analyzer's benchmark
corpora run with `--verify` the issues on obligations go from 29,733 to
29,263: 470 close and none opens.

- **Fewer issues.** 470 obligations move from unproved to proved safe, so
  their issues close: 247 `initialization-check`, 156 `precondition`, 23
  `pointer-dereference`, 16 `integer-overflow`, 12 `range-check`, 8
  `assertion` and 8 `postcondition`; CoAP-SPARK 446, libkeccak 22, CubedOS
  1 and GNATcoll 1.
- **Issues that move.** The initialization check of an `out` parameter of
  a generic subprogram is raised at the parameter's name in the generic
  declaration, as for any subprogram declared apart from its body, not at
  its name in the body. Two such checks are unproved (CoAP-SPARK's
  SPARKlib, GNATcoll): their issues close at the body and open at the
  declaration, with the same rule and severity.

No finding changes, and no definite error is new or gone on the corpora.
The other presets report the same obligations as with 1.15.1.

## 1.15.1 - 2026-11-14

Aligned with AdaLang Analyzer 1.15.1. The report formats, the kinds of
obligation, the methods, the reason codes, the rules and the command line
are those of 1.15.0, and the plugin reads them with no change. Expect
fewer issues, in and after loops most of all: the analyzer now keeps what
is known of an object a loop does not write, the value on entry of a
bound of a `for` loop's range, the bounds of an array an access value
designates, `T'Min` and `T'Max`, and what the index or the bounds of a
slice actual read across a call. No obligation is added or removed. On
the analyzer's benchmark corpora run with `--verify` the issues on
obligations go from 30,113 to 29,733: 380 close and none opens.

- **Fewer issues.** 380 obligations move from unproved to proved safe, so
  their issues close: 174 `range-check`, 117 `integer-overflow`, 40
  `precondition`, 20 `index-check`, 13 loop invariants (9 preserved by an
  iteration, 4 on entry), 9 `assertion`, 5 `postcondition` and 2
  `initialization-check`; CoAP-SPARK 210, libkeccak 66, GNATcoll 54,
  Saatana 19, AWS 11, SPARKNaCl 9, CubedOS 7 and Tokeneer 4.

No finding changes, and no definite error is new or gone on the corpora.
The other presets report the same obligations as with 1.15.0.

## 1.15.0 - 2026-11-12

Aligned with AdaLang Analyzer 1.15.0. The report formats, the kinds of
obligation, the methods, the reason codes, the rules and the command line
are those of 1.14.0, and the plugin reads them with no change. Expect more
issues on range checks -- the analyzer now checks the value a function
returns and the bounds of the range of a `for` loop or a quantified
expression -- and fewer on divisions, overflows and termination. With
`--verify` the analyzer also verifies the generic units of imported
projects that the analyzed code instantiates (SPARKlib's containers, say):
their obligations are reported in the files of those units, outside the
project, and their issues are skipped unless Sonar indexes those files,
as the import log says ("skipped because their file was not indexed by
Sonar"). On the analyzer's benchmark corpora run with `--verify` the issues
on obligations go from 29,503 to 30,113: 718 open and 108 close.

- **Issues on range checks.** The analyzer raises a range check on the
  value a function with an integer result returns, and on the bounds of
  `T range L .. H` in a `for` loop or a quantified expression. The 218 it
  leaves unproved open issues under `proof-obligation:range-check`: 73 in
  CoAP-SPARK, 65 in AWS, 48 in GNATcoll, 15 in SPARKNaCl, 8 in libkeccak,
  8 in Tokeneer and 1 in CubedOS.
- **Issues in SPARKlib's files.** CoAP-SPARK instantiates SPARKlib
  containers, whose files now have 2,241 obligations: 1,155 proved safe,
  586 unsupported, and 500 unproved, which are issues when the SPARKlib
  sources are indexed and are skipped otherwise.
- **Fewer issues elsewhere.** 108 obligations move from unproved to proved
  safe, so their issues close: 85 `division-by-zero` (libkeccak 33,
  CoAP-SPARK 21, SPARKNaCl 18, AWS 5, Saatana 3, GNATcoll 3, Tokeneer 2),
  14 `integer-overflow` (libkeccak 11, SPARKNaCl 2, Tokeneer 1) and 9
  `termination` (CoAP-SPARK 8, libkeccak 1).

No finding changes, and no definite error is new or gone on the corpora.
The other presets report the same obligations as with 1.14.0.

## 1.14.0 - 2026-11-11

Aligned with AdaLang Analyzer 1.14.0. The report formats, the methods, the
reason codes, the rules and the command line are those of 1.13.5, and the
plugin reads them with no change; there is one new kind of obligation,
`resource-leak`. Expect issues on resource leaks in SPARK code, and far
fewer on range checks: the analyzer no longer raises a range check whose
target is an access value or a record, which could never fail. On the
analyzer's benchmark corpora run with `--verify` the issues on obligations
go from 32,233 to 29,503: 2,750 close and 20 open.

- **Issues on resource leaks.** A `resource-leak` obligation the analyzer
  leaves unproved opens an issue under the rule
  `proof-obligation:resource-leak`, which the plugin makes from the kind as
  it does for every other. The analyzer raises one at an assignment to an
  object with owning access parts, at an `out` actual, and wherever the
  scope of an owning local ends; it is never a definite error, so the
  issue has medium severity. On the corpora 216 are added, all in
  CoAP-SPARK: 188 proved safe, 8 unsupported, and 20 unproved, the issues
  that open.
- **Fewer issues on range checks.** 2,744 unproved range checks are gone,
  and their issues close: 1,501 in AWS, 757 in GNATcoll, 223 in
  CoAP-SPARK, 198 in Tokeneer, 61 in CubedOS, 2 in SPARKNaCl, 1 in Saatana
  and 1 in libkeccak. With `--recommended`, `--spark` and `--automotive` the
  same checks go: 1,445 in AWS, 757 in GNATcoll, 36 in Ada Drivers Library.
- **Fewer issues elsewhere.** 6 obligations move from unproved to proved
  safe, so their issues close: 3 `precondition`, 2 `pointer-dereference`
  and 1 `postcondition`, all in CoAP-SPARK.

No finding changes, and no definite error is new or gone on the corpora.

## 1.13.5 - 2026-11-10

Aligned with AdaLang Analyzer 1.13.5. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.13.4, and the plugin reads them with no change. Expect
issues on discriminant checks in SPARK code: the analyzer now raises one at
each component of a variant part and at each assignment of a record with
discriminants, where it raised one only where a static constraint decided
it. On the analyzer's benchmark corpora run with `--verify` the issues on
obligations go from 32,336 to 32,233: 105 close and 2 open.

- **Issues on discriminant checks.** A `discriminant-check` obligation the
  analyzer leaves unproved opens an issue under the rule
  `proof-obligation:discriminant-check`, which the plugin already had. On
  the corpora 135 are added, all in CoAP-SPARK: 130 proved safe, 3
  unsupported, and 2 unproved, the two issues that open.
- **Fewer issues.** 105 obligations move from unproved to proved safe, so
  their issues close: 38 `precondition`, 17 `assertion`, 12
  `integer-overflow`, 8 `range-check`, 8 `pointer-dereference`, 7
  `loop-invariant-preservation`, 6 `postcondition`, 5 `predicate-check`, 3
  `loop-invariant-initialization` and 1 `length-check`; 79 in CoAP-SPARK,
  21 in libkeccak, 5 in Saatana.
- **Another reason on some issues that stay.** 28 unproved obligations
  read a discriminant of an object that has no value yet, which the
  analyzer now allows (a discriminant always has one): instead of
  `uninitialized-object`, 16 now have no reason code (the provers left them
  unproved), 11 have `unsupported-expression-kind` and 1
  `missing-static-bounds`.
- **Definite errors on discriminants.** A component read under a guard
  that selects another variant, or a constrained object given other
  discriminants, is a definite error: its issue has high severity. None of
  the corpora has one.

No finding changes, and no definite error is new or gone on the corpora.

## 1.13.4 - 2026-11-09

Aligned with AdaLang Analyzer 1.13.4. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.13.3, and the plugin reads them with no change. Expect fewer
issues on records that hold an access value, the contexts RecordFlux
generates among them: the analyzer now follows access values and the
bounds of the arrays they designate. On the analyzer's benchmark corpora
run with `--verify` the issues on obligations go from 32,469 to 32,336,
and none opens.

- **Fewer issues.** 133 obligations move from unproved to proved safe, so
  their issues close: 57 `predicate-check` (the predicate of a RecordFlux
  context at `Ctx.Cursors (Fld) := ...`, `Ctx.Buffer := null` and the
  like), 42 `range-check`, 18 `integer-overflow`, 6
  `pointer-dereference`, 6 `assertion`, 3 `postcondition` and 1
  `precondition`; 129 of them in CoAP-SPARK, 4 in GNATColl.
- **Another reason on some issues that stay.** 261 unproved obligations
  read an access value or the bounds of what it designates, which the
  analyzer now translates; their issues give what stops it next: 232 now
  have no reason code (the provers left them unproved) instead of
  `missing-static-bounds` (172), `unsupported-expression-kind` (50) or
  `unsupported-attribute` (10), and 29 have another code.
- **Definite errors where null was just assigned.** A dereference of an
  access object just assigned `null`, or a call whose precondition requires
  it not to be null, is a definite error: its issue goes from medium to high
  severity. None of the corpora has one.

No finding changes, and no definite error is new or gone on the corpora.

## 1.13.3 - 2026-11-08

Aligned with AdaLang Analyzer 1.13.3. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.13.2, and the plugin reads them with no change. Expect fewer
issues on arrays with `Relaxed_Initialization`, whose elements the analyzer
now follows one by one. On the analyzer's benchmark corpora run with
`--verify` the issues on obligations go from 32,658 to 32,469, and none
opens.

- **Initialization checks GNATprove does not have gone.** An element or a
  slice of an object with relaxed initialization passed to an `out`
  parameter reads no value and no longer has an `initialization-check`
  obligation: 18 `unproved` obligations and their issues are gone.
- **Fewer issues.** 171 obligations move from unproved to proved safe, so
  their issues close: 45 `assertion` (`R (0 .. 5)'Initialized` and the
  like), 32 `initialization-check`, 28 `index-check`, 23
  `integer-overflow`, 18 `range-check`, 21 loop invariants (11 on entry,
  10 preserved by an iteration), 2 `postcondition` and 2 `precondition`;
  101 of them in SPARKNaCl.
- **Another reason on some issues that stay.** 37 unproved assertions,
  postconditions and loop invariants say `'Initialized` of elements, of a
  slice or of a whole array that the analyzer now translates; their issues
  give what stops it next: 31 that had `uninitialized-object` now have no
  reason code (the provers left them unproved), 4 have
  `unsupported-operator` instead, and 2 `unsupported-expression-kind`
  instead of `unsupported-conversion`.

No finding changes, and no definite error is new or gone.

## 1.13.2 - 2026-11-07

Aligned with AdaLang Analyzer 1.13.2. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.13.1, and the plugin reads them with no change. Expect fewer
`initialization-check` issues on objects with `Relaxed_Initialization`, and
a few new ones where the analyzer used to take such an object as having a
value in every part. On the analyzer's benchmark corpora run with
`--verify` the issues on obligations go from 32,871 to 32,658.

- **Initialization checks GNATprove does not have gone.** The prefix of
  `X'Initialized`, the copy of an object with relaxed initialization into
  another one or as the actual of such a formal, which reads no value, and
  such an `out` parameter at the exit no longer have an
  `initialization-check` obligation: 122 `unproved` obligations and their
  issues are gone, and 33 proved ones with them.
- **Fewer issues.** 99 obligations move from unproved to proved safe, so
  their issues close: 26 `initialization-check`, 20 `range-check`, 19
  `assertion`, 13 loop invariants (6 on entry, 7 preserved by an
  iteration), 12 `precondition`, 5 `postcondition`, 2 `predicate-check` and
  1 `integer-overflow`; 92 of them are in SPARKNaCl. The analyzer now
  follows an object with relaxed initialization as a whole, and knows it
  has a value in every part where a precondition, an assertion or a loop
  invariant says `X'Initialized` of it.
- **New issues.** 8 `initialization-check` obligations that were proved
  are `unproved` now (6 in SPARKNaCl, 2 in a Saatana test program): reads of
  a parameter with relaxed initialization, which can come with parts that
  have no value (FP-140 in the analyzer). GNATprove proves the 6 of
  SPARKNaCl from what the precondition says of each element, which the
  analyzer does not follow yet; nothing says that the 2 of Saatana have a
  value.
- **The reason given.** The issue of an initialization check left unproved
  on an object with relaxed initialization says so: "the object has relaxed
  initialization and is not known to have a value in every part".
- **A false proof gone.** In 1.13.0 and 1.13.1 an assertion read after a
  write of an element of the same array could be proved whatever it said
  (FP-141 in the analyzer). No obligation of the corpora relied on it.

No finding changes on any corpus, and no `definite-error` is new or gone.

## 1.13.1 - 2026-11-05

Aligned with AdaLang Analyzer 1.13.1. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.13.0, and the plugin reads them with no change. Expect far
fewer `range-check` issues on arrays, and fewer issues on index checks,
preconditions and other checks in code that works on arrays of records,
RecordFlux's in particular. On the analyzer's benchmark corpora run with
`--verify` the issues on obligations go from 35,988 to 32,871.

- **Range checks of array values gone.** An array given to an array subtype
  -- the operand of a conversion, the initial value of an object, an
  assigned value -- had a `range-check` obligation as a scalar has, beside
  the checks of its length and of the bounds of a slice, and nothing could
  decide it. The analyzer no longer raises it: 1,853 `unproved` obligations
  and their issues are gone, and 18 proved ones with them. The
  `--recommended` and `--spark` presets lose the same obligations.
- **Fewer issues.** 1,264 obligations move from unproved to proved safe, so
  their issues close: 963 `index-check`, 86 `precondition`, 83
  `integer-overflow`, 51 `range-check`, 27 `postcondition`, 22 loop
  invariants (8 on entry, 14 preserved by an iteration), 20 `assertion`, 10
  `length-check` and 2 `predicate-check`. 1,108 of them are in CoAP-SPARK,
  109 in Tokeneer and 45 in AWS. The scalar components of the elements of an
  array of records are now in the analyzer's verification conditions, an
  index of an enumeration type is its position, an object declared with a
  slice or a concatenation has the bounds it takes from it, and what is
  known of the elements where a loop is entered holds of `X'Loop_Entry`.
  Most of the index checks are of an array indexed by an enumeration, at an
  index of that type.

No finding changes on any corpus, and no `definite-error` is new or gone.

## 1.13.0 - 2026-11-03

Aligned with AdaLang Analyzer 1.13.0. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.12.3, and the plugin reads them with no change. Expect fewer
issues on loop invariants, predicate checks, assertions and range checks in
code that works on arrays, and one more on a loop invariant. On the
analyzer's benchmark corpora run with `--verify` the issues on obligations
go from 36,144 to 35,988.

- **Fewer issues.** 157 obligations move from unproved to proved safe, so
  their issues close: 60 loop invariants (43 on entry, 17 preserved by an
  iteration), 36 `predicate-check`, 20 `range-check`, 19 `assertion`, 10
  `precondition`, 5 `index-check`, 4 `integer-overflow` and 3
  `postcondition`. 113 of them are in SPARKNaCl. An element of an array read
  at an index that is not known is now the element of the array's contents,
  of which preconditions, assertions and stores speak; loops keep what holds
  of arrays they do not write, `X'Loop_Entry` is translated, and what holds
  after a `for` loop is what holds at the end of its last iteration.
- **One more issue.** A loop invariant in SPARKNaCl that 1.12.3 proved
  preserved is `unproved` again: the analyzer had checked the next iteration
  with the loop parameter at the value it had (its FP-139). GNATprove proves
  the invariant, so the issue says what the analyzer cannot prove, not that
  the code is wrong.

No finding changes on any corpus, and no `definite-error` is new or gone.

## 1.12.3 - 2026-11-02

Aligned with AdaLang Analyzer 1.12.3. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.12.2, and the plugin reads them with no change. Expect fewer
issues on range, overflow and index checks and on loop invariants, and a few
new `precondition` issues in code that RecordFlux generates. On the
analyzer's benchmark corpora run with `--verify` the issues on obligations
go from 36,251 to 36,144.

- **Fewer issues.** 138 obligations move from unproved to proved safe, so
  their issues close: 81 `range-check`, 27 `integer-overflow`, 4
  `index-check`, and 26 loop invariants, 15 on entry and 11 preserved by an
  iteration. 78 of them are in SPARKNaCl. An element of an array read at an
  index that is not known is now within the subtype of the array's
  components in SPARK code, and a `Loop_Invariant` that does not lead its
  loop is now proved where it stands or by cutting the loop there.
- **New `precondition` issues.** `--verify` now checks the precondition of
  an operator that a generic unit hides behind an abstract function, as
  RecordFlux does for `Index`, at the operator, and that of a call of a
  renaming. Of the 44 obligations this adds on the corpora, all in
  CoAP-SPARK, 13 are proved safe and 31 stay unproved and raise one issue
  each, 22 at operators and 9 at calls of a renaming. GNATprove proves all
  31, so they say what the analyzer could not prove, not that the code is
  wrong. The operation of an issue at an operator is the operator alone
  (`+`), at the column of the operator.
- **Never a definite error at such an operator.** In an instance GNAT may
  call the predefined operator of the actual instead, so a precondition the
  arguments break there is `unproved`, with that reason, not
  `definite-error`.

No finding changes on any corpus, and no `definite-error` is new or gone.

## 1.12.2 - 2026-11-01

Aligned with AdaLang Analyzer 1.12.2 as tagged on 2026-11-02. The tag first
stood on an earlier build, which gave a call two precondition obligations, and
this entry first described that build. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.12.1, and the plugin reads them with no change. Expect about
half as many `precondition` issues, a few new ones in generic units, and a few
fewer issues in generic units declared inside generic units. On the analyzer's
benchmark corpora run with `--verify` the issues on obligations go from 37,826
to 36,251.

- **One `precondition` issue for a call.** A call with actuals had two
  precondition obligations at the same place, one whose operation is the name
  of the subprogram and one whose operation is the call with its actuals, so
  an unproved precondition raised two issues. The first is gone: its issue
  closes, and the issue on the call stays. A call with no actuals in
  parentheses had one and keeps it. On the corpora 1,596 issues close this
  way, and the `precondition` issues go from 3,244 to 1,674.
- **New `precondition` issues.** `--verify` now checks the precondition at a
  call of a generic formal subprogram when some instance gives the formal a
  subprogram with a `Pre` aspect. Nothing checked it before. Of the 119
  obligations this adds on the corpora, 93 are proved safe and raise no issue,
  and 26 stay unproved and raise one each, 14 in libkeccak and 12 in
  CoAP-SPARK. GNATprove proves all 26, so they say what the analyzer could not
  prove, not that the code is wrong.
- **One issue for all the instances.** The issue is on the call in the generic
  body, and it closes when every instance proves the call. It is always
  `unproved`, never `definite-error`, even when an instance gives an actual
  whose precondition the call breaks.
- **Fewer issues.** Generic units declared inside generic units are now
  analyzed with the actuals of their instances: 5 obligations in libkeccak move
  from unproved to proved safe, so their issues close, 3 `range-check` and 2
  `integer-overflow`.
- **Issues that may open on your code.** Since 1.10.0 a division, index or
  range check in a postcondition could be proved safe with what was true on
  entry instead of at the exit, when an `X'Old` stood to its left in an
  `and then` and the subprogram writes the object the check reads (`FP-137` in
  the analyzer's changelog). Such a check now stays unproved unless the exit
  proves it, and raises an issue. None opens on the corpora.

No finding changes on any corpus, and no `definite-error` is new or gone.

## 1.12.1 - 2026-10-31

Aligned with AdaLang Analyzer 1.12.1. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.12.0, and the plugin reads them with no change. Expect fewer
issues on preconditions, above all on code that RecordFlux generates, and a
few new issues on code the analyzer used to pass by mistake. On the analyzer's
ten benchmark corpora the issues on obligations go from 38,214 to 37,826.

- **Fewer issues.** `--verify` keeps more of what is known across a statement
  and reads more of what a call says: 388 obligations move from unproved to
  proved safe on the ten corpora, so their issues close: 357 `precondition`, 15
  `integer-overflow`, 7 `pointer-dereference`, 7 `range-check` and 2
  `postcondition`.
- **New issues that were always due.** Two false-safes of the analyzer are
  corrected, `FP-135` on an array passed to a formal of another constrained
  subtype with other bounds and `FP-136` on a function given an access value.
  Code of either form can get a new unproved issue, which earlier versions
  passed in error: none on the ten corpora. Read the analyzer's changelog for
  what to re-check.
- **An issue can get more severe.** A precondition that a slice given as an
  actual breaks is now a `definite-error`, a Reliability issue of high
  severity, where it was unproved: none on the ten corpora.

No finding changes on any corpus.

## 1.12.0 - 2026-10-30

Aligned with AdaLang Analyzer 1.12.0. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.11.2, and the plugin reads them with no change. Expect many
fewer `proof-obligation:initialization-check` issues, some new ones at calls,
and a few new issues on code the analyzer used to pass by mistake. On the
analyzer's ten benchmark corpora the issues on obligations go from 39,885 to
38,214.

- **Fewer `initialization-check` issues.** `--verify` now follows
  initialization through contracts and through the parts of an object, as
  GNATprove does: 1,658 such obligations move from unproved to proved safe on
  the ten corpora, so their issues close, and 182 are no longer raised.
- **New `initialization-check` issues at calls.** A subprogram of SPARK code is
  now entered with what it takes from outside initialized, and each such object
  is checked at each call. These obligations have the rule they had, are placed
  at the call, name the object read as their subject, and read
  "`P` reads `G`" as their operation. On the ten corpora 2,208 are raised:
  2,035 proved safe and 173 unproved, which are new issues.
- **Fewer issues of other kinds.** 116 obligations move from unproved to proved
  safe as well: 36 `range-check`, 27 `integer-overflow`, 23 `precondition`, 12
  `postcondition`, 8 `assertion`, 7 `index-check` and 3 `predicate-check`.
- **New issues that were always due.** Two false-safes of the analyzer are
  corrected, `FP-133` on objects with `Relaxed_Initialization` and `FP-134` on
  an object declared with another name in one declaration, as in
  `First, Second : Integer`. Code of either form can get a new unproved issue,
  which earlier versions passed in error: 4 such on the ten corpora. Read the
  analyzer's changelog for what to re-check.

A proved initialization check now rests on the checks at the calls, which is an
assumption the analyzer states in "What comes from outside" of its supported
verification subset. No finding changes on any corpus.

## 1.11.2 - 2026-10-29

Aligned with AdaLang Analyzer 1.11.2. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.11.1, and the plugin reads them with no change. Expect a few
new `proof-obligation:index-check` issues where code assigns to a slice, and
fewer `proof-obligation:range-check` issues on slices.

- **New `index-check` obligations on slices assigned to.** `--verify` now
  raises an index check at each bound of a slice that is the target of an
  assignment, `A (L .. H) := ...`, as GNATprove does, besides the range
  check of the slice it raised already. One that is not proved is a new
  `proof-obligation:index-check` issue. On the analyzer's ten benchmark
  corpora 437 are raised: 186 proved, 233 unproved, and 18 unsupported,
  which raise no issue.
- **Fewer `range-check` issues on slices.** The range check of a slice is
  now proved, too, when its bounds are within the array whenever the slice
  is not null, as in `Tmp (0 .. B - 1)` with `B` of zero. On the ten corpora
  176 such range checks move from unproved to proved safe, so their issues
  are gone; no finding of any preset changes.
- **A false positive is corrected.** `Dead_Store` and
  `Overwritten_Assignment` no longer report a store to a variable that a
  function or procedure declared in the same `declare` block reads when it
  is called later in the block (FP-132 in the analyzer's changelog), so such
  issues are gone. None of the benchmark corpora had one.
- Over the analyzer's 221 `tests/verification_*` bodies, run with their
  specs, the JSON reports give 8,489 obligations instead of 8,451, the 38
  new index checks (32 proved, 6 unproved), and the same 1,017 findings; 8
  range checks move from unproved to proved safe, so the issues on
  obligations are 2,038 instead of 2,040.

## 1.11.1 - 2026-10-27

Aligned with AdaLang Analyzer 1.11.1. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line
are those of 1.11.0, and the plugin reads them with no change. Expect fewer
`unproved` issues on `--verify` reports, most of all on RecordFlux-generated
code, and a few issues that move from `unproved` to a definite error.

- **Fewer `unproved` issues.** `--verify` now proves obligations that read an
  operator a declaration defines (RecordFlux's `Index - Index` among them),
  `T'Pos` and `T'Val`, `F'Result` in the postcondition of a function,
  `X'Constrained` of a component of a variable, a mask of low bits
  (`X and 16#FF#`), a power of known operands, or `Interfaces.Shift_Right` and
  `Shift_Left` by a known amount. On the analyzer's ten benchmark corpora 191
  obligations move from unproved to proved safe -- 63 range checks, 52
  preconditions, 37 overflow checks, 27 postconditions, 7 length checks, 4
  assertions and 1 index check, 128 of them in CoAP-SPARK -- so their issues
  are gone, and no finding of any preset changes.
- **Some `unproved` issues become definite errors.** Where an operator's
  function does not compute what its symbol says, or a modular power wraps to
  zero, a claim that the function's expression shows false is now a definite
  error: its `proof-obligation:<kind>` issue keeps its rule and moves from
  MEDIUM to HIGH, and a false assertion also gets a `Known_Assertion_Failure`
  issue. None of this happens on the benchmark corpora; on the analyzer's
  own fixtures, written to show it, 9 obligations move so.
- **A false proof is corrected.** 1.8.6 to 1.11.0 proved `not X'Constrained`
  where `X` is a formal object of mode `in` of a generic unit, which is a
  constant, so that `X'Constrained` is True (FP-131 in the analyzer's
  changelog). Such a claim is now a definite error, raising a HIGH issue
  where there was none.
- Over the analyzer's 219 `tests/verification_*` bodies of 1.11.0, run with
  their specs, the JSON reports give the same 8,213 obligations and 991
  findings instead of 982 (the 9 `Known_Assertion_Failure` above); 13
  obligations move from unproved to proved safe and 9 from unproved to a
  definite error, so the issues on obligations are 1,992 instead of 2,005.

## 1.11.0 - 2026-10-26

Aligned with AdaLang Analyzer 1.11.0. The report formats, the methods, the
reason codes, the rules, and the command line are those of 1.10.4, and the
plugin reads them with no change. There is one new kind of obligation,
`pointer-dereference`, which the plugin imports like any other. Expect new
issues where SPARK code dereferences an access value, and a few fewer on
preconditions and postconditions after a write through one.

- **New `pointer-dereference` issues.** In SPARK code `--verify` checks that an
  access value is not null where it is dereferenced: at `P.all` and at the
  implicit dereferences `P.C`, `P (I)`, `P (I .. J)`, `P'First`, `P'Last`,
  `P'Length` and `P'Range`. The check is an obligation of the new kind
  `pointer-dereference` (rule `proof-obligation:pointer-dereference`); one
  that a precondition, a guard, or a callee's postcondition proves raises no
  issue, and one that is not proved is an `unproved` issue whose message says
  that the access value is not known not to be null. None is raised where the
  subtype of the access value excludes null, as GNATprove raises none, nor in
  code that is not SPARK. On the analyzer's ten benchmark corpora 402 are
  raised, all in CoAP-SPARK, 350 of them proved.
- **Fewer `unproved` issues after a write through an access value.** In SPARK
  code a write to elements of an array an access value designates, such as
  `Ctx.Buffer.all (A .. B) := Data`, no longer makes the analysis forget what
  it knew of the access value. On the ten benchmark corpora 21 obligations
  move from unproved to proved safe, 14 preconditions and 7 postconditions,
  all in CoAP-SPARK.
- No other issue is new, and none changes rule or severity. Over the
  analyzer's 219 `tests/verification_*` bodies, run with their specs, the JSON
  reports give 8,213 obligations instead of 8,180 (33 dereference checks, 15
  of them proved) and the same 982 findings; no obligation changes verdict, so
  the issues on obligations are 2,005 instead of 1,987.

## 1.10.4 - 2026-10-25

Aligned with AdaLang Analyzer 1.10.4. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line are
those of 1.10.3, and the plugin reads them with no change. Expect fewer
`unproved` issues, most of them in generic units, and one rare new
`Ineffective_Operation` issue.

- **Fewer `unproved` issues in generic units.** With `--verify` the analyzer
  analyzes a generic unit once more for each of its instances in the run, its
  formal objects having the values of their actuals and its formal scalar
  types being their actual subtypes, and an obligation proved for every
  instance is proved: Keccak's and RecordFlux's generics are where it shows.
  The instances must be in the same run, as they are when the plugin runs the
  analyzer on the project. On the analyzer's ten benchmark corpora 562
  obligations move from unproved to proved safe.
- **Fewer `unproved` issues on typed constants.** A constant of a package whose
  initializer is static, such as `Bits : constant Positive := 2**Log`, has its
  value, as a named number has; so has a name seen through an instance of a
  generic package. Two checks that such a value makes hold by their form are
  no longer raised, so their obligations, and the issue of the one that was
  unproved, are gone.
- **One more `Ineffective_Operation` issue can appear** where a typed constant
  of value 0 or 1 is an identity operand (`Index_1 - Index_0` with
  `Index_0 : constant Natural := 0`), as it already did for a named number:
  one on the ten benchmark corpora.
- No other issue is new, and none changes rule or severity. Over the
  analyzer's 210 `tests/verification_*` bodies of 1.10.3, run with their specs,
  the JSON reports give the same 8,001 obligations and 945 findings: 1
  obligation moves from unproved to proved safe and none the other way, so the
  issues on obligations are 1,934 instead of 1,935.

## 1.10.3 - 2026-10-24

Aligned with AdaLang Analyzer 1.10.3. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line are
those of 1.10.2, and the plugin reads them with no change. Expect fewer
`unproved` issues and no new ones.

- **Fewer `unproved` issues after an assignment.** What a variable is assigned
  stays within the variable's subtype, so overflow and range checks on it that
  rest on that subtype are proved, also after a loop has widened its bounds.
- **Fewer `unproved` issues in loops.** A precondition on `in` parameters, or
  what a constant declared before the loop says, holds all through the loop,
  and checks in the body that rest on it together with the loop invariant are
  proved.
- **Fewer `unproved` issues after a write to an array element.** In SPARK code
  that takes no `'Access` or `'Address`, such a write no longer makes the
  analysis forget what it knew of every other array; and a division by a named
  number is now decided.
- No issue is new, and none changes rule or severity. Over the analyzer's 207
  `tests/verification_*` bodies of 1.10.2, run with their specs, the JSON
  reports give the same 7,744 obligations and 922 findings: 54 obligations move
  from unproved to proved safe and none the other way, so the issues on
  obligations are 1,893 instead of 1,947.

## 1.10.2 - 2026-10-24

Aligned with AdaLang Analyzer 1.10.2. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line are
those of 1.10.1, and the plugin reads them with no change. Expect fewer
`unproved` issues and no new ones.

- **The `unproved` issues 1.10.1 brought back are gone again.** Checks inside
  or after a loop whose invariants are proved, which 1.10.0 proved and 1.10.1
  did not, are proved again.
- **Fewer `unproved` issues after loops in a row.** What a loop does not
  change keeps its bounds past it however many loops come before, and
  overflow and range checks that rest on them are proved.
- **Fewer `unproved` issues on components of a bounded subtype.** A subtype
  bound written with `/`, `mod` or `rem` over an attribute
  (`Positive range 1 .. Positive'Last / 8`) is known, and the overflow checks
  of arithmetic on such components are proved.
- No issue is new, and none changes rule or severity. Over the analyzer's 207
  `tests/verification_*` bodies, run with their specs, the JSON reports give
  the same 7,744 obligations as 1.10.1, 38 of them moving from `unproved` to
  proved safe and none the other way; the findings are 922, as before, and
  the issues on obligations 1,947 instead of 1,985.

## 1.10.1 - 2026-10-23

Aligned with AdaLang Analyzer 1.10.1. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line are
those of 1.10.0, and the plugin reads them with no change. Expect fewer issues
on loop invariants and on the checks that follow from them, and a few new ones
where 1.10.0 called safe what is not.

- **Fewer `unproved` issues.** 1.10.1 proves more loop invariants -- those of a
  `for` loop that name its parameter, and those of a loop with an `exit` or a
  `return` in it -- and keeps what is known across the declaration of a record
  or array object, so more of the checks that follow from them are proved.
- **New issues where 1.10.0 was wrong.** Two false-safes are corrected
  (`FP-129` and `FP-130` in the analyzer's changelog): a check after a loop
  that changes an object through a call, and the precondition of a call with
  no actual in parentheses (`Bump;`) inside a loop. Such checks that do not
  hold are `unproved` issues now, and a precondition that fails where it is
  checked is a `definite-error` issue with a `Known_Precondition_Failure`
  finding.
- **A few `unproved` issues come back.** Some checks inside or after a loop
  whose invariants are proved, which 1.10.0 proved soundly, are `unproved`
  again; a later version is to prove them anew.
- Over the analyzer's 205 `tests/verification_*` bodies, run with their specs,
  the JSON reports give the 7,667 obligations of 1.10.0, 40 of them moving
  from `unproved` to proved safe, 26 from proved safe to `unproved` -- 6 of
  them where 1.10.0 was wrong -- and one to `definite-error`; the findings
  are 910 instead of 909, and the issues on obligations 1,958 instead of 1,972.

## 1.10.0 - 2026-10-22

Aligned with AdaLang Analyzer 1.10.0. The report formats, the methods, the
reason codes, the rules, and the command line are those of 1.9.1, and the
plugin reads them with no change. There is one new kind of obligation,
`predicate-check`, which the plugin imports like any other. Expect new issues
where SPARK code gives a value to an object whose subtype has a predicate, and
fewer issues on postconditions that use `'Old`.

- **New `predicate-check` issues.** In SPARK code `--verify` checks that a
  value given to an object whose subtype has a predicate, or to a part of one,
  keeps the predicate: at an assignment, at a call, at a declaration, at a
  `return`, at a conversion. The check is an obligation of the new kind
  `predicate-check` (rule `proof-obligation:predicate-check`); one that is
  proved raises no issue, and one that is not is an `unproved` issue whose
  message says what was not certified. None is raised where the value already
  has the predicates of its own subtype.
- **Fewer `unproved` issues.** 1.10.0 translates `X'Old`, in the
  postcondition of a subprogram and in that of a callee it calls, and proves
  postconditions, preconditions, and assertions that depend on it. It also
  keeps more of what is known across a call: constants, the other components
  of a record when one component is passed, and facts about functions of SPARK
  generic units.
- **A few new `definite-error` issues.** A postcondition that the
  postcondition of a callee makes false on every path, which 1.9.1 left
  `unproved`, can now be a `definite-error`.
- **No false-safe corrected.** Nothing 1.9.1 proved safe is an issue in
  1.10.0. Over the analyzer's 202 `tests/verification_*` bodies, run with
  their specs, the JSON reports give 7,499 obligations instead of 7,478 (21
  predicate checks, 9 of them proved) and the same 888 findings; the issues on
  obligations are 1,926 instead of 1,933.

## 1.9.1 - 2026-10-20

Aligned with AdaLang Analyzer 1.9.1. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line are
those of 1.9.0, and the plugin reads them with no change. Expect fewer issues
on SPARK `Depends` aspects: fewer `flow-dependencies` proof-obligation issues,
and fewer `Depends_Contract_Mismatch` findings; outside SPARK contracts every
obligation keeps the verdict it had.

- **Fewer `unproved` issues.** 1.9.1 proves a `Depends` aspect. What each
  output may depend on is worked out from the body, and a `flow-dependencies`
  obligation whose aspect lists exactly that is proved safe, with the method
  `flow-analysis`. Up to 1.9.0 it was `unproved` wherever it was raised, with
  the method `none`, so every `Depends` aspect was an issue. More `Global`
  aspects are proved too: those of callers of an instance of
  `Unchecked_Conversion` or `Unchecked_Deallocation`, of a generic formal
  subprogram, or of an instance of a generic subprogram, and those of
  subprograms that read a deferred constant.
- **Some issues change.** A `flow-dependencies` obligation that stays
  `unproved` gives the method `flow-analysis` instead of `none`, and its
  message names the output and the input the aspect gets wrong ("Value may
  depend on Factor, which the aspect does not list for it").
- **`Depends_Contract_Mismatch` findings change.** The check now takes its flow
  findings from the same analysis. It reports none on a `Depends` aspect that
  holds: 1.9.0 misread expanded names, state abstractions, out parameters of an
  indefinite type, and functions that read a global. A wrong flow is reported
  once, no longer a second time as "listed after null", and wrong flows that
  1.9.0 missed are found. Where the dependencies cannot be worked out (across
  an exception handler, a dispatching call, or tasking) it reports no flow
  finding, and the obligation stays `unproved`.
- **No false-safe corrected.** No obligation is a new `definite-error`, and
  nothing 1.9.0 proved safe is an issue in 1.9.1. Imported `--verify` reports
  of 1.9.0 stay right on what they prove; regenerate them to drop the false
  `Depends_Contract_Mismatch` findings.

## 1.9.0 - 2026-10-19

Aligned with AdaLang Analyzer 1.9.0. The report formats, the kinds of
obligation, the methods, the reason codes, the rules, and the command line are
those of 1.8.11, and the plugin reads them with no change. Expect fewer
proof-obligation issues in SPARK code that calls subprograms whose effects the
analyzer does not know, such as RecordFlux-generated code; outside SPARK code
every obligation keeps the verdict it had.

- **Fewer `unproved` issues.** 1.9.0 raises the obligations 1.8.11 raised and
  decides more of them. In SPARK code that takes no access value or address
  and declares no task or protected object, a call whose effects are not known
  keeps what is known of the caller's own objects and parameters; it lost all
  of it. A subprogram or a generic instance that the caller declares is no
  longer taken as code such a call could run. Expression functions are read
  eight calls deep instead of four, and where two paths meet, a fact that holds
  on both is kept even when they give an object different values.
- **Some issues change.** An obligation that stays `unproved` can give another
  reason for it, or none, and a longer inline path in its message.
- **No new finding and no false-safe corrected.** No obligation is a new
  `definite-error`, the checks report the findings of 1.8.11, and nothing
  1.8.11 proved safe is an issue in 1.9.0, so imported `--verify` reports of
  1.8.11 need not be regenerated.

## 1.8.11 - 2026-10-18

Aligned with AdaLang Analyzer 1.8.11. The report formats, the kinds of
obligation, the methods, the reason codes, and the rules are those of 1.8.10,
and the plugin reads them with no change. Expect fewer proof-obligation issues
in code that works on the components of a record, most of all in SPARK code.

- **Fewer `unproved` issues.** 1.8.11 raises the obligations 1.8.10 raised and
  decides more of them. What 1.8.10 knew of a record object was lost where a
  component of it was written (`Ctx.P.Next := 1`), where a procedure was
  called, and past a condition it could not translate; 1.8.11 keeps what it
  knows of the other components. In SPARK code that takes no access value or
  address and declares no task or protected object, a procedure call loses
  only the parts of the objects it is given. A function called without
  arguments (`pragma Assert (Inv)`) is a call to its body; it was read as an
  object never initialized.
- **Some issues change.** An obligation that stays `unproved` can give another
  reason for it, and one 1.8.10 could not decide can now be a
  `definite-error`, an issue of higher severity; an assertion or a
  precondition among these is also a finding of the `Known_Assertion_Failure`
  or `Known_Precondition_Failure` check.
- **No false-safe corrected.** Nothing 1.8.10 proved safe is an issue in
  1.8.11, so imported `--verify` reports of 1.8.10 need not be regenerated.

## 1.8.10 - 2026-10-17

Aligned with AdaLang Analyzer 1.8.10. The report formats, the kinds of
obligation, the methods, the reason codes, and the rules are those of 1.8.9,
and the plugin reads them with no change. Expect more proof-obligation issues
in code that instantiates a generic subprogram, uses a quantified expression
as a value, iterates over a container, or declares a package in a subprogram.

- **More issues in code that 1.8.9 did not verify.** A subprogram that
  declares an instance of a generic subprogram, or uses a quantified
  expression as a value (the condition of an `if`, the right side of an
  assignment, an initial value), was outside what 1.8.9 verifies, and every
  obligation in it was `unsupported`, which is no issue. 1.8.10 decides them:
  those it does not prove are `unproved` issues under the rule of their kind,
  and one it shows to fail is a `definite-error` issue; an assertion among
  these is also a finding of the `Known_Assertion_Failure` check. A call to an
  instance is taken as a call whose effects are not known.
- **Two false-safes corrected.** A check after an iteration that is not over
  a discrete range or an array (`for E of Container`, `for C in Iterator`, in
  a loop or in a quantified expression) could be proved safe where the
  iterator's operations, or the `First`, `Next`, `Has_Element` or `Element`
  of an `Iterable` type, change state. So could a check in a subprogram that
  declares a package whose elaboration changes state: an initial value that
  calls a function with side effects, a package body with statements, an
  instance of a generic package. Both concern every release with `--verify`
  up to 1.8.9. They are now `unproved` issues. Regenerate imported `--verify`
  reports with 1.8.10.

## 1.8.9 - 2026-10-16

Aligned with AdaLang Analyzer 1.8.9, from 1.8.6: version 1.8.8 of the plugin
changed only its version number. The report formats, the kinds of obligation,
the methods, the reason codes, and the rules are those of 1.8.6, and the
plugin reads them with no change. Expect more proof-obligation issues in code
that uses access types, and fewer in SPARK code that passes records.

- **More issues in code that uses access types.** A subprogram that
  dereferences an access value, allocates, or declares an access type or has
  an anonymous one was outside what 1.8.8 verifies, and every obligation in it
  was `unsupported`, which is no issue. 1.8.9 decides them: those it does not
  prove are `unproved` issues under the rule of their kind.
- **Fewer `unproved` issues in SPARK code.** 1.8.7 proves more preconditions
  of calls given a record or a part of one, and more checks on a record whose
  subtype has a predicate. What it proves from a predicate holds where the
  predicate holds: `--verify` does not check a predicate where an object is
  assigned or passed, as GNATprove does, so code given `SPARK_Mode` that does
  not keep its predicates has to discount these.
- **Two false-safes corrected.** A check written with a record object `X` of
  a type that has a component `X`, given to a function, could be proved safe
  where it fails (1.8.2 to 1.8.7). So could a read of an explicitly aliased
  parameter after a write through an access value, or after a call that may
  write the object given for it (1.6.0 to 1.8.8). They are now `unproved`
  issues. Regenerate imported `--verify` reports with 1.8.9.
- **Two false errors corrected.** The second argument of `T'Read (Stream,
  Item)` was taken for a read, not a write: an `out` parameter or a local not
  yet assigned given to it was a `definite-error` issue under
  `proof-obligation:initialization-check`, and, with `--recommended` or
  `--spark`, a finding of the `Uninitialized_Output` check. Neither is
  reported now. The `initialization-check` at the exit of such an `out`
  parameter is still `unproved`.

## 1.8.6 - 2026-10-10

Aligned with AdaLang Analyzer 1.8.6. The report formats, the kinds of
obligation, and the rules are those of 1.8.5, and the plugin reads them with
no change.

- **Fewer `unproved` issues.** 1.8.6 raises the obligations 1.8.5 raised and
  decides more of them. Much of what 1.8.5 left `unproved` was written with a
  form it did not hand to its solvers: an `if` or a `case` expression, a
  component of a component, a discriminant, the element of an array at a known
  index, `X'Constrained`, an access value compared with `null`. 1.8.6 reads
  these.
- **Some issues change.** An obligation that stays `unproved` can give another
  reason for it, and one 1.8.5 could not decide can now be a `definite-error`,
  an issue of higher severity; an assertion among these is also a finding of
  the `Known_Assertion_Failure` check.
- **A false-safe corrected.** A component read in an element of an array,
  `Row (I).Count`, was one value for every element of the array. An assertion,
  precondition, postcondition, loop invariant or runtime check written with
  such a component, or standing under a condition written with one, could be
  proved safe where it does not hold, a division by a component that can be
  zero among them; it is now an `unproved` issue under the rule of its kind.
  Regenerate imported `--verify` reports with 1.8.6.

## 1.8.5 - 2026-10-09

Aligned with AdaLang Analyzer 1.8.5. The report formats, the kinds of
obligation, and the rules are those of 1.8.4, and the plugin reads them with
no change.

- **Fewer `unproved` issues.** 1.8.5 raises the obligations 1.8.4 raised and
  decides more of them: it knows that a constant, an `in` parameter and a loop
  parameter hold a value wherever they are read, what a call leaves of its
  actuals, and what the bounds of an array can be.
- **Some issues change.** An obligation that stays `unproved` can give another
  reason for it, and one 1.8.4 could not decide can now be a `definite-error`,
  an issue of higher severity; a precondition among these is also a finding of
  the `Known_Precondition_Failure` check.
- **Two false-safes corrected.** The read of an object after it was the `out`
  actual of a call was proved safe where the callee can return without writing
  the parameter; it is now an `unproved` issue under
  `proof-obligation:initialization-check`, or a `definite-error` one where the
  callee never writes the parameter. And a precondition, postcondition,
  assertion or loop invariant was proved through a function that is declared
  in one part of a package and completed by an expression function in another.
  Regenerate imported `--verify` reports with 1.8.5.

## 1.8.4 - 2026-10-09

Aligned with AdaLang Analyzer 1.8.4. Expect more proof-obligation issues after
upgrading from 1.8.3.

- **New rule `proof-obligation:length-check`.** 1.8.4 checks that an array
  given to a target has the target's length: in an assignment, an initial
  value, a returned value, an actual parameter, the operand of a conversion,
  and the operands of `and`, `or` and `xor` on arrays. The ones it does not
  prove are issues under the new rule. An assignment has its check at the
  value, at the `:=`, or one at each, depending on its target.
- **More issues under two rules there already were.** 1.8.4 also checks the
  range of the length of an array where it is converted to an integer type,
  under `proof-obligation:range-check`, and the precondition of an operator
  that a declaration defines, under `proof-obligation:precondition`.
- **Fixed:** the expression that blocked a proof is kept whole in the message
  of its issue when it is written on several lines of the source. In
  console-text output, which is what the plugin reads when it runs the
  analyzer itself, the lines after the first were dropped.

## 1.8.3 - 2026-10-08

Aligned with AdaLang Analyzer 1.8.3, from 1.8.0. Expect more proof-obligation
issues after upgrading; the totals are not comparable with those of 1.8.0.

- **Added `sonar.ada.adalang.gnatproveLogPaths`.** Given the log of a GNATprove
  run on the same sources, the analyzer sets GNATprove's verdict beside each of
  its own proof obligations. The verdict is in the message of the issue, and
  the counts of the verdicts are in the scanner log. The log adds and removes
  no issue.
- **Added the declaration of the object of an initialization check** as a
  secondary location of its issue, from JSON reports.
- **Three new rules**, `proof-obligation:termination`,
  `proof-obligation:data-dependencies`, and
  `proof-obligation:flow-dependencies`. The analyzer raises obligations where
  earlier versions raised none: that a function returns, that a subprogram
  respects its `Global` and `Depends` aspects, and the checks in expression
  functions, inside preconditions and postconditions, on actual parameters, on
  the bounds of a slice, and on `out` parameters at exit. No route proves a
  `Depends` aspect yet, so every `flow-dependencies` obligation is `unproved`,
  with the method `none`, and each `Depends` aspect has one such issue; a
  wrong aspect is reported by the `Depends_Contract_Mismatch` check as before.
- **False-safes and false errors corrected.** Earlier versions could report an
  obligation as proved safe that a legal execution violates, and a definite
  error where there is none (see the analyzer's changelog for 1.6.1 and for
  1.8.1 to 1.8.3). Regenerate imported `--verify` reports with 1.8.3:
  obligations that were wrongly proved safe then appear as unproved or
  definite-error issues.
