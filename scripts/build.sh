#!/usr/bin/env bash
# ------------------------------------------------------------------
# Builds the application and stages the deployment package.
#
#   1. checks that a JDK and Maven are available
#   2. runs "mvn clean package", which compiles, runs the tests and
#      produces target/inventory-management-system.jar
#   3. copies that jar next to the run scripts in deployment/
#
# Run it from anywhere: it works out the project root from its own
# location, so there are no machine-specific paths in this file.
# ------------------------------------------------------------------
set -e

PROJECT_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
JAR_NAME="inventory-management-system.jar"

cd "$PROJECT_ROOT"

echo "== Checking the toolchain =="
if ! command -v java >/dev/null 2>&1; then
  echo "FAILED: java was not found on your PATH. Install JDK 17 or newer."
  exit 1
fi
java -version 2>&1 | head -1

if ! command -v mvn >/dev/null 2>&1; then
  echo "FAILED: mvn was not found on your PATH."
  echo "        Maven is needed to build. Install it from https://maven.apache.org"
  echo "        or run scripts/run-from-source.sh, which builds with javac only."
  exit 1
fi
mvn -version 2>&1 | head -1

echo
echo "== Building (compile + tests + package) =="
if ! mvn clean package; then
  echo
  echo "BUILD FAILED - see the Maven output above."
  exit 1
fi

if [ ! -f "target/$JAR_NAME" ]; then
  echo "BUILD FAILED - target/$JAR_NAME was not produced."
  exit 1
fi

echo
echo "== Staging the deployment package =="
mkdir -p deployment
cp "target/$JAR_NAME" "deployment/$JAR_NAME"

echo
echo "BUILD SUCCESS"
echo "  jar:        target/$JAR_NAME"
echo "  deployment: deployment/ (jar, run scripts and README)"
echo "  start it:   ./scripts/run.sh"
