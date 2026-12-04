# Commercial & OEM Licensing — Spazio IT

SonarAdaPlugin is dual-licensed. You may use it under either of two
licenses:

1. **The GNU General Public License, version 3 or (at your option) any later
   version** (`GPL-3.0-or-later`), whose full text is in [LICENSE](LICENSE).
   It is free of charge, and it lets anyone use, study, modify and
   redistribute the plugin, provided that what they distribute stays under
   the GPL with its source code available.
2. **A commercial license from Spazio IT – Soluzioni Informatiche s.a.s.**,
   agreed in writing. A commercial license grants the plugin on negotiated
   terms, without the GPL's copyleft obligations.

Nothing in this file limits the rights the GPL already gives you. If the
GPL's terms suit you, you do not need a commercial license.

## Who needs a commercial license

A commercial license is meant for organizations that:

- want to distribute, bundle or embed SonarAdaPlugin in proprietary
  commercial products, installers, or cloud or on-premise platforms without
  the GPL-3.0 copyleft requirements;
- require corporate procurement terms, commercial warranties,
  indemnification, tool qualification support under DO-178C/DO-330, ECSS,
  ISO 26262 or EN 50128, or technical support with a guaranteed service
  level (SLA).

## License tiers

Each commercial license is quoted for the organization, deployment and term
it covers. There is no public price list: ask Spazio IT for a quote.

| Tier | What it covers |
| --- | --- |
| **Enterprise Team / Site License** | For organizations whose procurement requires a commercial agreement: commercial terms, warranty, indemnification and SLA support for deployment across CI/CD runners and development teams. |
| **DO-178C / Safety-Critical Assurance Pack** | The Enterprise Team / Site License, plus tool qualification support under DO-178C/DO-330, ECSS, ISO 26262 or EN 50128 (see the [qualification and validation kits](https://mmartign.github.io/AdaLang_Analyzer/commercial-offering.html) that Spazio IT supplies for AdaLang Analyzer), compliance reporting, custom rule development, and verification artifacts. |
| **OEM / Distribution License** | Non-exclusive rights to package, brand, or distribute the binaries within third-party commercial toolchains. |

## Scope

- **Copyright.** Spazio IT – Soluzioni Informatiche s.a.s. holds the
  copyright in the plugin's source code in this repository. The copyright
  notices in the source files that name "Spazio IT" refer to this company.
  Outside contributors keep the copyright in their contributions, and grant
  Spazio IT the right to offer them under its commercial licenses as well
  (see [CONTRIBUTING.md](CONTRIBUTING.md#license)).
- **Third-party components.** A commercial license covers Spazio IT's code.
  Third-party components keep their own licenses, which allow proprietary
  redistribution with their notices. The plugin JAR bundles the Libadalang
  and Langkit Java bindings (Apache License 2.0 with LLVM Exceptions) and
  the GraalVM Polyglot, SDK and Truffle libraries they need (Universal
  Permissive License 1.0). The JAR's `META-INF/THIRD-PARTY.md` lists them,
  with their copyright notices and the changes made to the Libadalang and
  Langkit bindings, and `META-INF/licenses` holds their license texts. The
  SonarQube Plugin API is provided by the SonarQube server at run time and
  is not bundled.
- **External tools.** AdaLang Analyzer, AdaControl, GNATtest and GNATprove
  are separate programs. The plugin runs them or reads their reports, and
  each is under its own license, which a commercial license for the plugin
  does not change.

## Contact

**Spazio IT – Soluzioni Informatiche s.a.s.**<br>
Via Manzoni 40, 46051 San Giorgio Bigarello (MN), Italy<br>
Email: [info@spazioit.com](mailto:info@spazioit.com?subject=SonarAdaPlugin%20commercial%20license) | Web: <https://spazioit.com>
