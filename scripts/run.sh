#!/usr/bin/env bash
# ------------------------------------------------------------------
# Starts the packaged application.
#
# Looks for the jar in the usual places, in order:
#   1. next to this script          (deployment package)
#   2. ../deployment/               (staged by build.sh)
#   3. ../target/                   (straight after a Maven build)
#
# Arguments are forwarded, e.g.  ./run.sh --seed
# ------------------------------------------------------------------
set -e

HERE="$(cd "$(dirname "$0")" && pwd)"
JAR_NAME="inventory-management-system.jar"

if ! command -v java >/dev/null 2>&1; then
  echo "java was not found on your PATH. Install a Java 17+ runtime and try again."
  exit 1
fi

for candidate in "$HERE/$JAR_NAME" "$HERE/../deployment/$JAR_NAME" "$HERE/../target/$JAR_NAME"; do
  if [ -f "$candidate" ]; then
    JAR="$candidate"
    break
  fi
done

if [ -z "${JAR:-}" ]; then
  echo "Could not find $JAR_NAME."
  echo "Build it first:  ./scripts/build.sh"
  exit 1
fi

echo "Starting $JAR_NAME ..."
exec java -jar "$JAR" "$@"
