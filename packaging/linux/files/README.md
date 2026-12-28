# SonarQube Ada Plugin @VERSION@ for Linux x86-64

Everything the plugin needs on the scanner host, built and tested together.
Nothing has to be compiled.

| Directory | Contents |
| --- | --- |
| `plugin` | the plugin, for the SonarQube server |
| `native` | the native Libadalang libraries, for the scanner host |
| `analyzer` | AdaLang Analyzer @VERSION@, with the Z3 and CVC5 solvers |
| `licenses`, `THIRD-PARTY.md` | the components and their licenses |

## Requirements

- Linux x86-64: Red Hat Enterprise Linux 9 (tested on 9.9), Debian 12, Ubuntu
  22.04, or later.
- Java 21 or later, and SonarScanner, on the scanner host.
- Recommended: a GNAT toolchain on `PATH`. Without it, AdaLang Analyzer cannot
  resolve the types of the Ada run-time library, which weakens some checks.

## Install

On the scanner host:

    ./install.sh
    /opt/sonar-ada/self-test.sh

`--prefix DIR` installs elsewhere than `/opt/sonar-ada`. On the SonarQube
server, copy `plugin/sonar-ada-plugin-@VERSION@.jar` to `extensions/plugins`,
remove any other version of it there, and restart the server. When server and
scanner are on the same host, `./install.sh --sonarqube-home DIR` copies it.

## Scan

In the project's directory, in place of `sonar-scanner`:

    /opt/sonar-ada/sonar-scanner-ada

Set `JAVA_HOME` and `SONAR_SCANNER_BIN` if Java or `sonar-scanner` is not
found. To run AdaLang Analyzer in the scan, add to `sonar-project.properties`:

    sonar.ada.adalang.enabled=true
    sonar.ada.adalang.preset=verify

## Support

Spazio IT - Soluzioni Informatiche s.a.s., <info@spazioit.com>
