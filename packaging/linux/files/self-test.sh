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
# Checks that this host can run what the package holds. Needs Java 21 or later
# (JAVA_HOME, or java on PATH), as the scanner does.
set -uo pipefail
home=$(cd "$(dirname "$(readlink -f "${BASH_SOURCE[0]}")")" && pwd)
status=0

check() {
  local title=$1 output
  shift
  if output=$("$@" 2>&1); then
    echo "ok      $title"
  else
    echo "FAILED  $title"
    sed 's/^/        /' <<< "$output"
    status=1
  fi
}

intact() { cd "$home" && sha256sum --quiet -c SHA256SUMS; }

loads() {
  local report
  report=$(ldd -r "$home/native/libadalang_jni.so" 2>&1) || { echo "$report"; return 1; }
  ! grep -E 'not found|undefined symbol' <<< "$report"
}

# The analyzer exits with 1 when it has findings.
analyzes() {
  local report code
  report=$("$home/analyzer/bin/adalang_analyzer" --verify --format=json "$home/lib/self_test.adb" 2>/dev/null)
  code=$?
  (( code <= 1 )) && grep -q '"toolVersion"' <<< "$report" || { echo "exit code $code"; return 1; }
}

# In the conditions of a scan: see lib/sonar-scanner-linux.sh.
plugin_analyzes() {
  local java=${JAVA_HOME:+$JAVA_HOME/bin/}java java_home
  command -v "$java" >/dev/null || { echo "Java not found: set JAVA_HOME."; return 1; }
  java_home=$(dirname "$(dirname "$(readlink -f "$(command -v "$java")")")")
  [[ -f "$java_home/lib/libjsig.so" ]] || { echo "$java_home/lib/libjsig.so is missing."; return 1; }
  LD_PRELOAD="$java_home/lib/libjsig.so" LD_LIBRARY_PATH="$home/native" \
    "$java" -XX:+UseSignalChaining "-Djava.library.path=$home/native" \
    -cp "$home/lib/self-test.jar:$home/lib/sonar-plugin-api.jar" SelfTest "$home"/plugin/sonar-ada-plugin-*.jar "$home/lib/self_test.adb"
}

check "the files are intact" intact
check "the native libraries load" loads
for program in adalang_analyzer z3 cvc5; do
  check "$program runs" "$home/analyzer/bin/$program" --version
done
check "AdaLang Analyzer analyzes a file" analyzes
check "the plugin analyzes a file with Libadalang" plugin_analyzes
command -v gnatls >/dev/null ||
  echo "note    no GNAT toolchain on PATH: AdaLang Analyzer cannot resolve the types of
        the Ada run-time library, which weakens some checks."
exit "$status"
