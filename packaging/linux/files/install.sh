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
# Installs the SonarQube Ada Plugin for the scanner host (Linux x86-64).
set -euo pipefail

usage() {
  cat <<USAGE
Usage: ./install.sh [--prefix DIR] [--sonarqube-home DIR]

  --prefix DIR          where to install (default: /opt/sonar-ada)
  --sonarqube-home DIR  also copy the plugin into this SonarQube server
USAGE
}
fail() { echo "install.sh: $*" >&2; exit 1; }

prefix=/opt/sonar-ada
sonarqube=
while (( $# > 0 )); do
  case $1 in
    --prefix) [[ $# -ge 2 ]] || fail "--prefix needs a directory"; prefix=$2; shift 2 ;;
    --sonarqube-home) [[ $# -ge 2 ]] || fail "--sonarqube-home needs a directory"; sonarqube=$2; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) usage >&2; exit 2 ;;
  esac
done

[[ "$(uname -s)-$(uname -m)" == Linux-x86_64 ]] || fail "this package is for Linux x86-64."
source_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
cd "$source_dir"
sha256sum --quiet -c SHA256SUMS || fail "the package is damaged: unpack it again."

plugin=$(basename "$source_dir"/plugin/sonar-ada-plugin-*.jar)
if [[ -n "$sonarqube" ]]; then
  plugins=$sonarqube/extensions/plugins
  [[ -d "$plugins" ]] || fail "$plugins does not exist: is $sonarqube a SonarQube server?"
  # SonarQube does not start with two versions of a plugin.
  for other in "$plugins"/sonar-ada-plugin-*.jar; do
    [[ ! -e "$other" || "$(basename "$other")" == "$plugin" ]] ||
      fail "remove the other version of the plugin first: $other"
  done
fi

if [[ -e "$prefix" ]]; then
  [[ -d "$prefix" && -z "$(ls -A "$prefix")" ]] ||
    fail "$prefix is not empty: remove the earlier installation, or choose another --prefix."
fi
mkdir -p "$prefix"
prefix=$(cd "$prefix" && pwd)
cp -R "$source_dir"/. "$prefix"/
echo "Installed in $prefix"

if [[ -n "$sonarqube" ]]; then
  cp "$source_dir/plugin/$plugin" "$plugins/"
  echo "Copied $plugin to $plugins: restart SonarQube."
fi
echo "Next: $prefix/self-test.sh, then scan with $prefix/sonar-scanner-ada"
