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
set -uo pipefail

# Checks that this Linux host can run the native Libadalang libraries and
# AdaLang Analyzer: run by linux-hosts.yml in a container of each distribution
# to support. Every check runs, and any failure makes the script fail.

if (( $# != 4 )); then
  echo "Usage: $0 NATIVE_DIR ANALYZER_DIR TEST_DIR ADA_SOURCE" >&2
  echo "  TEST_DIR holds classes, test-classes, deps and junit.jar" >&2
  exit 2
fi
native=$1 analyzer=$2/bin test_dir=$3 source=$4
status=0

check() {
  local title=$1
  shift
  echo "== $title"
  if "$@"; then echo "   ok"; else echo "   FAILED: $title"; status=1; fi
}

loads() {
  local report
  report=$(ldd -r "$1" 2>&1)
  if grep -E 'not found|undefined symbol' <<< "$report"; then return 1; fi
}

# The analyzer exits with 1 when it has findings.
analyzes() {
  local report code
  report=$("$analyzer/adalang_analyzer" --verify --format=json "$source")
  code=$?
  echo "   exit code $code, ${#report} characters of report"
  (( code <= 1 )) && grep -q '"toolVersion"' <<< "$report"
}

grep PRETTY_NAME /etc/os-release
ldd --version | head -n1
check "libadalang_jni.so loads" loads "$native/libadalang_jni.so"
for program in adalang_analyzer z3 cvc5; do
  check "$program runs" "$analyzer/$program" --version
done
check "AdaLang Analyzer analyzes a file" analyzes
# Without the libraries, the tests must fail, not be skipped.
export SONAR_ADA_REQUIRE_NATIVE=true
check "the plugin analyzes Ada with Libadalang" \
  java "-Djava.library.path=$native" -jar "$test_dir/junit.jar" execute \
  --disable-banner --details=tree --fail-if-no-tests \
  --class-path "$test_dir/classes:$test_dir/test-classes:$(printf '%s:' "$test_dir"/deps/*.jar)" \
  --select-class com.spazioit.sonarada.analysis.LibadalangAnalyzerTest
exit "$status"
