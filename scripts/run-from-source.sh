#!/usr/bin/env bash
# ------------------------------------------------------------------
# Compiles the application into out/ and starts it (no Maven required).
# Arguments are forwarded to the program, e.g.  ./run-from-source.sh --seed
#
# -sourcepath lets javac pull in every class Main depends on, so the
# whole project builds from this one command.
# ------------------------------------------------------------------
set -e

cd "$(dirname "$0")/.."     # the project root, one level up

if ! command -v javac >/dev/null 2>&1; then
  echo "javac was not found on your PATH. Install a JDK (8 or newer) and try again."
  exit 1
fi

echo "Compiling..."
javac -d out -sourcepath src/main/java src/main/java/com/library/Main.java

echo "Starting the Library Book Inventory..."
java -cp out com.library.Main "$@"
