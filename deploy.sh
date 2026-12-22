#! /bin/sh
set -e

if [ -z "${CABL_HOME:-}" ]; then
  echo "ERROR: CABL_HOME is not defined." >&2
  exit 1
fi

cp -v openedge-plugin/target/sonar-openedge-plugin-*.jar "$CABL_HOME/sonarqube_extensions/downloads"
