# Third-party notices

SonarQube Ada Plugin is copyright Spazio IT – Soluzioni Informatiche s.a.s.
You may use it under the GNU General Public License, version 3 or later
(`META-INF/LICENSE`), or under a commercial license from Spazio IT
(`META-INF/COMMERCIAL-LICENSE.md`).

The plugin JAR also bundles the third-party libraries below, in
`META-INF/lib`, where each file name gives the version. Each library stays
under its own license, which neither of the plugin's licenses changes. The
texts of those licenses are in `META-INF/licenses`.

| Library | Maven artifact | Copyright | License |
| --- | --- | --- | --- |
| Libadalang Java API | `com.adacore:libadalang` | Copyright (C) 2014-2025, AdaCore | Apache License 2.0 with LLVM Exceptions (`Apache-2.0 WITH LLVM-exception`): `licenses/Apache-2.0-WITH-LLVM-exception.txt` |
| Langkit Java support | `com.adacore:langkit_support` | Copyright (C) 2014-2025, AdaCore | Apache License 2.0 with LLVM Exceptions (`Apache-2.0 WITH LLVM-exception`): `licenses/Apache-2.0-WITH-LLVM-exception.txt` |
| GraalVM Polyglot API | `org.graalvm.polyglot:polyglot` | Copyright (c) 2019, 2024, Oracle and/or its affiliates | Universal Permissive License 1.0 (`UPL-1.0`): `licenses/UPL-1.0.txt` |
| GraalVM SDK collections | `org.graalvm.sdk:collections` | Copyright (c) 2019, 2024, Oracle and/or its affiliates | Universal Permissive License 1.0 (`UPL-1.0`): `licenses/UPL-1.0.txt` |
| GraalVM SDK Native Image API | `org.graalvm.sdk:nativeimage` | Copyright (c) 2019, 2024, Oracle and/or its affiliates | Universal Permissive License 1.0 (`UPL-1.0`): `licenses/UPL-1.0.txt` |
| GraalVM SDK word | `org.graalvm.sdk:word` | Copyright (c) 2019, 2024, Oracle and/or its affiliates | Universal Permissive License 1.0 (`UPL-1.0`): `licenses/UPL-1.0.txt` |
| Truffle API | `org.graalvm.truffle:truffle-api` | Copyright (c) 2019, 2024, Oracle and/or its affiliates | Universal Permissive License 1.0 (`UPL-1.0`): `licenses/UPL-1.0.txt` |

## Changes to the Libadalang and Langkit libraries

The two AdaCore libraries are built from the Libadalang and Langkit sources
by
[`scripts/install-local-libadalang.sh`](https://github.com/mmartign/SonarAdaPlugin/blob/main/scripts/install-local-libadalang.sh),
which changes them as follows:

- both are compiled for Java 21 instead of Java 24;
- in `com/adacore/libadalang/Libadalang.java`, the
  `StandardCharsets.UTF_32BE` and `StandardCharsets.UTF_32LE` constants,
  which Java 21 does not have, are replaced by `Charset.forName("UTF-32BE")`
  and `Charset.forName("UTF-32LE")`;
- in the same file, the call that loads Langkit's `langkit_sigsegv_handler`
  native library is removed: the plugin loads that library itself on macOS,
  where it is needed.

The GraalVM libraries are bundled unchanged, as published on Maven Central.

## Not bundled

The native Libadalang libraries (`adalang_jni` and the libraries it depends
on) are not in the JAR: the scanner host supplies them. The SonarQube Plugin
API is provided by the SonarQube server and scanner at run time.
