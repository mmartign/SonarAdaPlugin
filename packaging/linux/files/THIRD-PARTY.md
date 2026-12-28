# Third-party components

The plugin and AdaLang Analyzer are copyright Spazio IT - Soluzioni
Informatiche s.a.s. The components below keep their own licenses, whose texts
are in `licenses`.

- `plugin`: see `META-INF/THIRD-PARTY.md` in the plugin JAR.
- `analyzer`: see `analyzer/THIRD-PARTY.md`.
- `lib/sonar-plugin-api.jar`: SonarQube Plugin API, copyright SonarSource,
  LGPL-3.0-or-later, unmodified, only for the self-test. Its source is at
  <https://github.com/SonarSource/sonar-plugin-api>.
- `native`: the libraries below, built from unmodified sources.
  `libadalang_jni.so` is Libadalang's own JNI source, compiled.

@NATIVE@

GNU MP is the build of Ubuntu 22.04 (package `libgmp10`), used as a separate
shared library that you can replace. Its source is at
<https://packages.ubuntu.com/source/jammy/gmp> and <https://gmplib.org>. The
sources of the other libraries are in the Alire community index
(`alr get <crate>=26.0.0`; GNAT: `gnat_native=15.3.1`).
