#!/usr/bin/env bash
#
# Copyright (C) 2026 Spazio IT
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU General Public License as
# published by the Free Software Foundation, either version 3 of the
# License, or (at your option) any later version.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU General Public License for more details.
#
# You should have received a copy of the GNU General Public License
# along with this program.  If not, see <https://www.gnu.org/licenses/>.
#
# Assembles the ready-to-install archive for Linux x86-64: the plugin, the
# native libraries and AdaLang Analyzer. Runs on Linux or macOS.
set -euo pipefail
fail() { echo "make-archive.sh: $*" >&2; exit 1; }
if (( $# != 3 )); then
  cat >&2 <<USAGE
Usage: $0 NATIVE_LIBS_TAR ANALYZER_TAR OUTPUT_DIR

  NATIVE_LIBS_TAR  native-libs-linux-x86_64.tar.gz, from its workflow
  ANALYZER_TAR     adalang_analyzer-VERSION-linux-x86_64.tar.gz, as released
USAGE
  exit 2
fi
here=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
plugin=$(cd "$here/../.." && pwd)
# The project's version is the first one in the pom.
version=$(sed -n 's:^  <version>\(.*\)</version>$:\1:p' "$plugin/pom.xml" | head -n 1)
bindings=$(sed -n 's:.*<libadalang.version>\(.*\)</libadalang.version>.*:\1:p' "$plugin/pom.xml")
jar=$plugin/target/sonar-ada-plugin-$version.jar
[[ -n "$version" && -f "$jar" ]] || fail "no $jar: build the plugin first."
[[ -z "$(find "$plugin/src/main" "$plugin/pom.xml" -type f -newer "$jar")" ]] ||
  fail "$jar is older than the sources: build the plugin again."

name=sonar-ada-plugin-$version-linux-x86_64
mkdir -p "$3"
output=$(cd "$3" && pwd)
stage=$output/$name
[[ ! -e "$stage" ]] || fail "$stage exists already."
mkdir -p "$stage"/{plugin,native,analyzer,licenses}
cp -R "$here/files/." "$stage/"

cp "$jar" "$stage/plugin/"
cp "$plugin/scripts/sonar-scanner-linux.sh" "$plugin/scripts/ensure-libiconv-linux.sh" "$stage/lib/"
tar -xzf "$1" -C "$stage/native" --strip-components=1
tar -xzf "$2" -C "$stage/analyzer" --strip-components=1
[[ -f "$stage/native/libadalang_jni.so" ]] || fail "$1 has no libadalang_jni.so."
grep -qF "(${bindings:7:8})" "$stage/native/LIBRARIES.txt" ||
  fail "$1 is not built from the sources of the bindings, $bindings."
grep -qF "AdaLang Analyzer $version " "$stage/analyzer/THIRD-PARTY.md" ||
  fail "$2 is not AdaLang Analyzer $version."

classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
"${JAVA_HOME:+$JAVA_HOME/bin/}javac" --release 21 -d "$classes" "$here/selftest/SelfTest.java"
"${JAVA_HOME:+$JAVA_HOME/bin/}jar" --create --file "$stage/lib/self-test.jar" -C "$classes" .

# The scanner supplies this API to the plugin; the self-test has no scanner.
api=$(sed -n 's:.*<sonar.plugin.api.version>\(.*\)</sonar.plugin.api.version>.*:\1:p' "$plugin/pom.xml")
cp "$plugin/.m2/repository/org/sonarsource/api/plugin/sonar-plugin-api/$api/sonar-plugin-api-$api.jar" \
  "$stage/lib/sonar-plugin-api.jar"

cp "$plugin/LICENSE" "$plugin/COMMERCIAL-LICENSE.md" "$plugin/CHANGELOG.md" "$stage/"
cp "$stage"/analyzer/licenses/{gpl-3.0,lgpl-3.0,GCC-exception-3.1}.txt "$stage/licenses/"
cp "$plugin"/src/main/resources/META-INF/licenses/* "$stage/licenses/"

table=$(echo '| Library | Component | License |'; echo '| --- | --- | --- |'
  awk -F' [|] ' 'NF == 4 { printf "| `%s` | %s | %s |\n", $1, $2, $3 }' "$stage/native/LIBRARIES.txt")
VERSION=$version NATIVE=$table perl -pi -e 's/\@VERSION\@/$ENV{VERSION}/g; s/\@NATIVE\@/$ENV{NATIVE}/' \
  "$stage/README.md" "$stage/THIRD-PARTY.md"

chmod 755 "$stage"/{install.sh,self-test.sh,sonar-scanner-ada} "$stage"/lib/*.sh
(cd "$stage" && find . -type f ! -name SHA256SUMS -print0 | LC_ALL=C sort -z | xargs -0 sha256sum > SHA256SUMS)
# Without macOS's own attributes, which GNU tar warns about.
COPYFILE_DISABLE=1 tar -C "$output" -czf "$output/$name.tar.gz" "$name"
(cd "$output" && sha256sum "$name.tar.gz" | tee "$name.tar.gz.sha256")
