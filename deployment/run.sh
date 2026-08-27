#!/usr/bin/env bash
# ------------------------------------------------------------------
# Starts the Library Inventory Management System.
#
# Everything this package needs is in this folder. Arguments are
# passed on to the application, for example:  ./run.sh --seed
# ------------------------------------------------------------------
set -e

cd "$(dirname "$0")"
JAR_NAME="inventory-management-system.jar"

if ! command -v java >/dev/null 2>&1; then
  echo "java was not found on your PATH."
  echo "Install a Java 17 (or newer) runtime, then run this script again."
  exit 1
fi

if [ ! -f "$JAR_NAME" ]; then
  echo "$JAR_NAME is missing from this folder."
  echo "Copy it in from the build, or rebuild with scripts/build.sh in the project."
  exit 1
fi

exec java -jar "$JAR_NAME" "$@"
