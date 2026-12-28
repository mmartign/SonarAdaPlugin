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
# Checks the results of the scan on the server.
set -euo pipefail
api() { curl -sS -u "$SONAR_TOKEN:" "$SONAR_HOST_URL/api/$1"; }
for _ in $(seq 60); do
  state=$(api 'ce/component?component=archive-test' | jq -r '(.queue|length|tostring) + " " + (.current.status // "none")')
  [[ "$state" == "0 none" || "$state" == [1-9]* || "$state" == *IN_PROGRESS || "$state" == *PENDING ]] || break
  sleep 2
done
echo "Background task: $state"
api 'issues/search?components=archive-test&ps=500' | jq -r '.issues[] | "\(.rule) \(.line) \(.message)"' | sort | tee /tmp/issues
api 'measures/component?component=archive-test&metricKeys=ncloc,functions,complexity' | jq -c '.component.measures' | tee /tmp/measures
grep -q ':ADA005 ' /tmp/issues || { echo "FAILED: no issue of the built-in rules (ADA005)"; exit 1; }
grep -qi '^external_' /tmp/issues || { echo "FAILED: no issue of AdaLang Analyzer"; exit 1; }
grep -q '"ncloc"' /tmp/measures || { echo "FAILED: no metrics"; exit 1; }
echo "Scan results are on the server."
