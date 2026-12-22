#!/bin/sh
# Builds ghub.jar and ghub_mock.jar, runs the self-test, copies the jars into ado/ and writes
# the fingerprint lists. Needs only a JDK (11.0.16 or newer, 17.0.3 or newer, or 19 and newer).
# It needs no Stata and no sfi-api.jar: ghub looks up Stata's functions by name when it runs.
# Usage: sh java/build.sh
#
# The jars are built the same way every time (a reproducible build): the files go in in
# alphabetical order, every file carries one fixed date, and no manifest is written (it would
# name the JDK). The same source and the same JDK version give jars with the same SHA-256
# fingerprint. CHANGELOG.md names the JDK used for each release.
set -e
export LC_ALL=C
FIXED_DATE=2026-01-01T00:00:00Z
mkjar() { # mkjar <classes folder> <jar file> <package folder>
  (cd "$1" && find "$3" -type f | sort > ../jarlist.txt && jar --create --no-manifest --date=$FIXED_DATE --file "$2" @../jarlist.txt)
}
cd "$(dirname "$0")"
rm -rf build dist && mkdir -p build/main build/mock build/test dist

# release jar: compiled for Java 11, no outside library
javac -encoding UTF-8 --release 11 -Xlint:all -Werror -d build/main $(find src -name '*.java' | sort)
mkjar build/main ../../dist/ghub.jar ghub

# practice server jar: compiled for Java 11, no dependency on ghub or Stata
javac -encoding UTF-8 --release 11 -Xlint:all -Werror -d build/mock $(find mock -name '*.java' | sort)
mkjar build/mock ../../dist/ghub_mock.jar ghubmock

# self-test: every command against the practice server, with stand-ins for Stata (testsfi/)
javac -encoding UTF-8 --release 11 -nowarn -d build/test $(find testsfi src mock test -name '*.java' | sort)
java -cp build/test ghub.SelfTest

# the jars must hold nothing but ghub's own classes
if jar --list --file dist/ghub.jar | grep -v '^ghub/' | grep -q .; then echo "ghub.jar holds files outside ghub/"; exit 1; fi
if jar --list --file dist/ghub.jar | grep -q 'com/stata'; then echo "ghub.jar holds Stata stand-ins"; exit 1; fi
if jar --list --file dist/ghub_mock.jar | grep -v '^ghubmock/' | grep -q .; then echo "ghub_mock.jar holds files outside ghubmock/"; exit 1; fi

# into the package folder, with fingerprints to check an installed copy against
cp dist/ghub.jar dist/ghub_mock.jar ../ado/
# net install leaves .txt files out, so the fingerprints travel in a small ado-file
VER=$(sed -n 's/.*String VERSION = "\(.*\)".*/\1/p' src/ghub/Version.java)
DAT=$(sed -n 's/.*String DATE = "\(.*\)".*/\1/p' src/ghub/Version.java)
{
  echo "*! _ghub_sums $VER  $DAT  Fahad Mirza"
  echo "*! Written by java/build.sh: the fingerprints (SHA-256) of the jar files in this version"
  echo "program define _ghub_sums, rclass"
  echo "    version 17"
  echo "    return local ghub_jar \"$(sha256sum dist/ghub.jar | cut -d' ' -f1)\""
  echo "    return local ghub_mock_jar \"$(sha256sum dist/ghub_mock.jar | cut -d' ' -f1)\""
  echo "end"
} > ../ado/_ghub_sums.ado
(cd .. && sha256sum $(find ado -type f | sort) > SHA256SUMS.txt)
echo "Built ado/ghub.jar and ado/ghub_mock.jar (fingerprints in ado/_ghub_sums.ado and SHA256SUMS.txt)"
