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
set -euo pipefail

# Builds, from their sources, the native libraries the plugin loads on
# GNU/Linux x86-64: libadalang_jni.so, libadalang.so and what they depend on.
# The output directory is ready to be the scanner's java.library.path
# (SONAR_ADA_NATIVE_PATH of sonar-scanner-linux.sh), on this host or another:
# every library finds the others beside it.
#
# The C library the result needs is that of the host that builds it, so build
# on the oldest distribution to support.
#
# Needs: alr 2.1 or later, a JDK 21 or later (JAVA_HOME), the GMP development
# files, patchelf, unzip, perl, and binutils. Alire downloads the compiler and
# the sources into the work directory; your own Alire settings are not used.

if (( $# < 2 || $# > 3 )); then
  cat >&2 <<USAGE
Usage: $0 PLUGIN_JAR OUTPUT_DIR [WORK_DIR]

  PLUGIN_JAR  the plugin JAR the libraries are for, as built by Maven
  OUTPUT_DIR  where to put the libraries; must be empty or not exist
  WORK_DIR    where to build; kept, and reused by a later run
              (default: a temporary directory, deleted at the end)
USAGE
  exit 2
fi

# The sources, pinned: the first 8 digits of the crate's hash are in the
# version of the Java bindings (see pom.xml), and must be those of the crate
# built here, or the JNI library does not match the bindings.
libadalang_version=26.0.0
libadalang_hash=75276b8d
gnat_version=15.3.1
gprbuild_version=26.0.1

fail() {
  echo "$(basename "$0"): $*" >&2
  exit 1
}

[[ "$(uname -s)-$(uname -m)" == Linux-x86_64 ]] || fail "this script builds on Linux x86-64 only."
for tool in alr ldd objdump patchelf perl readelf sha256sum strip unzip; do
  command -v "$tool" >/dev/null || fail "$tool is not on PATH."
done
[[ -x "${JAVA_HOME:-}/bin/javac" && -f "$JAVA_HOME/include/linux/jni_md.h" ]] ||
  fail "set JAVA_HOME to a JDK 21 or later."
[[ -f "$1" ]] || fail "no such plugin JAR: $1"

plugin_jar=$(realpath "$1")
mkdir -p "$2"
output_dir=$(realpath "$2")
[[ -z "$(ls -A "$output_dir")" ]] || fail "$output_dir is not empty."

if (( $# == 3 )); then
  mkdir -p "$3"
  work_dir=$(realpath "$3")
else
  work_dir=$(mktemp -d "${TMPDIR:-/tmp}/sonarada-native.XXXXXX")
  trap 'rm -rf "$work_dir"' EXIT
fi

# --- Sources and compiler -------------------------------------------------

export ALIRE_SETTINGS_DIR="$work_dir/alire"
crate_dir="$work_dir/libadalang_${libadalang_version}_${libadalang_hash}"

# Non-interactive, Alire takes the solution it has when the solver's time is up.
alr -n settings --global --set solver.timeout 3600
alr -n toolchain --select "gnat_native=$gnat_version" "gprbuild=$gprbuild_version"

if [[ ! -f "$crate_dir/.sonarada-pinned" ]]; then
  rm -rf "$crate_dir"
  (cd "$work_dir" && alr -n get --only "libadalang=$libadalang_version")
  [[ -d "$crate_dir" ]] ||
    fail "the libadalang $libadalang_version crate is not the one with hash $libadalang_hash."

  # Pin the dependencies too, indirect ones included: libraries of different
  # releases build together but may not load together.
  perl -pi -e 's/"\^26"/"=26.0.0"/' "$crate_dir/alire.toml"
  {
    printf '\n[[depends-on]]\n'
    for crate in adasat gnatcoll_minimal gprconfig_kb libgpr prettier_ada vss_text xmlada; do
      echo "$crate = \"=26.0.0\""
    done
  } >> "$crate_dir/alire.toml"
  (cd "$crate_dir" && alr -n update)
  touch "$crate_dir/.sonarada-pinned"
fi

# --- libadalang.so and its Ada dependencies -------------------------------

cd "$crate_dir"
alr -n build --stop-after=pre-build
alr -n exec -- gprbuild -j0 -p -P libadalang.gpr \
  -XLIBRARY_TYPE=relocatable \
  -XLIBADALANG_LIBRARY_TYPE=relocatable \
  -XLIBADALANG_BUILD_MODE=prod \
  -XGPR_LIBRARY_TYPE=relocatable \
  -XXMLADA_BUILD=relocatable
libadalang_lib_dir="$crate_dir/lib/relocatable/prod"
[[ -f "$libadalang_lib_dir/libadalang.so" ]] || fail "gprbuild did not make libadalang.so."

# --- libadalang_jni.so ----------------------------------------------------

# The JNI headers come from the bindings' Java source, compiled against the
# JARs of the plugin and changed as in install-local-libadalang.sh.
jni_dir="$work_dir/jni"
rm -rf "$jni_dir"
mkdir -p "$jni_dir/jars" "$jni_dir/include" "$jni_dir/classes"
unzip -qoj "$plugin_jar" 'META-INF/lib/*.jar' -d "$jni_dir/jars"
compgen -G "$jni_dir/jars/libadalang-*-$libadalang_hash-*.jar" >/dev/null ||
  fail "$plugin_jar does not contain the bindings of libadalang $libadalang_hash."

cp -R java/src/main/java "$jni_dir/src"
perl -pi -e \
  's/StandardCharsets\.UTF_32(BE|LE)/Charset.forName("UTF-32$1")/g' \
  "$jni_dir/src/com/adacore/libadalang/Libadalang.java"
find "$jni_dir/src" -name '*.java' > "$jni_dir/sources"
"$JAVA_HOME/bin/javac" -nowarn -proc:none --release 21 \
  -cp "$jni_dir/jars/*" -h "$jni_dir/include" -d "$jni_dir/classes" "@$jni_dir/sources"

alr -n exec -- gcc -shared -fPIC -O2 -Wall \
  -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/linux" \
  -I"$jni_dir/include" -Isrc \
  -o "$jni_dir/libadalang_jni.so" java/jni/jni_impl.c \
  -L"$libadalang_lib_dir" -ladalang

# --- Collect the libraries ------------------------------------------------

# Supplied by every host: the C library, and GCC's libgcc_s.
is_host_library() {
  case $1 in
    linux-vdso.so.*|*ld-linux-x86-64.so.*|libc.so.*|libm.so.*|libdl.so.*) return 0 ;;
    libpthread.so.*|librt.so.*|libutil.so.*|libresolv.so.*|libgcc_s.so.*) return 0 ;;
    *) return 1 ;;
  esac
}

# What a library is and its license, for the inventory. A library not listed
# here stops the build: its license has to be looked at before it is shipped.
component_of() {
  local gpl="GPL-3.0-or-later WITH GCC-exception-3.1"
  local apache="Apache-2.0 WITH LLVM-exception"
  case $1 in
    libadalang_jni.so*|libadalang.so*) echo "Libadalang | $apache" ;;
    liblangkit_support.so*) echo "Langkit support | $apache" ;;
    libadasat.so*) echo "AdaSAT | $apache" ;;
    libprettier_ada.so*) echo "Prettier Ada | $apache" ;;
    libgpr2.so*) echo "GPR2 | $apache" ;;
    libvss*.so*) echo "VSS | $apache" ;;
    libgpr.so*) echo "GPRbuild library | $gpl" ;;
    libgnatcoll*.so*) echo "GNATcoll | $gpl" ;;
    libxmlada*.so*) echo "XML/Ada | $gpl" ;;
    libgnat-*.so*|libgnarl-*.so*) echo "GNAT run-time library | $gpl" ;;
    libgmp.so*) echo "GNU MP | LGPL-3.0-or-later OR GPL-2.0-or-later" ;;
    libiconv.so*) echo "GNU libiconv | LGPL-2.1-or-later" ;;
    *) return 1 ;;
  esac
}

gnat_lib_dir=$(dirname "$(alr -n exec -- gcc -print-libgcc-file-name)")/adalib
search_path=$(find "$work_dir" -name '*.so*' -path '*relocatable*' -printf '%h\n' | sort -u | paste -sd:)
search_path="$libadalang_lib_dir:$gnat_lib_dir:$search_path"

cp "$jni_dir/libadalang_jni.so" "$output_dir/"
dependencies=$(LD_LIBRARY_PATH="$search_path" ldd "$jni_dir/libadalang_jni.so")
while read -r soname arrow path _; do
  is_host_library "$soname" && continue
  [[ "$arrow" == "=>" && -f "$path" ]] || fail "cannot find $soname, which libadalang_jni.so needs."
  cp -L "$path" "$output_dir/$soname"
done <<< "$dependencies"

for library in "$output_dir"/*.so*; do
  chmod 755 "$library"
  strip --strip-debug "$library"
  patchelf --set-rpath '$ORIGIN' "$library"
done

# --- Check them as another host would load them ---------------------------

inventory="$output_dir/LIBRARIES.txt"
{
  echo "Native libraries of the SonarQube Ada Plugin for GNU/Linux x86-64"
  echo
  echo "Libadalang $libadalang_version ($libadalang_hash), GNAT $gnat_version"
  echo "Needs the GNU C library $(
    for library in "$output_dir"/*.so*; do objdump -T "$library"; done |
      grep -oE 'GLIBC_[0-9.]+' | sort -Vu | tail -n1 | cut -d_ -f2) or later"
  echo
} > "$inventory"

for library in "$output_dir"/*.so*; do
  name=$(basename "$library")
  component=$(component_of "$name") || fail "$name is not in this script's list of known libraries."

  # -r also resolves the symbols, and reports those no library defines. That
  # is for the library Java loads, which brings in all the others: alone,
  # libgnarl does not name the libgnat it needs.
  ldd_options=()
  [[ "$name" != libadalang_jni.so ]] || ldd_options=(-r)
  report=$(env -u LD_LIBRARY_PATH -u LD_PRELOAD ldd "${ldd_options[@]}" "$library" 2>&1) || true
  if grep -E 'not found|undefined symbol' <<< "$report" >&2; then
    fail "$name does not load."
  fi
  while read -r soname arrow path _; do
    [[ "$arrow" == "=>" ]] || continue
    is_host_library "$soname" || [[ "$(dirname "$(realpath "$path")")" == "$output_dir" ]] ||
      fail "$name loads $soname from $path, not from $output_dir."
  done <<< "$report"

  echo "$name | $component | sha256:$(sha256sum "$library" | cut -d' ' -f1)" >> "$inventory"
done

cat "$inventory"
