#!/bin/sh
# Usage:  DB_USER=root DB_PASS=secret ./run.sh [port]
cd "$(dirname "$0")"
CJ=8.4.0
if ! ls lib/*.jar >/dev/null 2>&1; then
  echo "Downloading MySQL Connector/J $CJ ..."
  mkdir -p lib && curl -fL -o lib/mysql-connector-j-$CJ.jar \
    https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/$CJ/mysql-connector-j-$CJ.jar \
    || { echo "Download failed. Get mysql-connector-j-$CJ.jar from https://dev.mysql.com/downloads/connector/j/ and put it in lib/"; exit 1; }
fi
mkdir -p out && javac -d out -cp "lib/*" $(find src -name "*.java") && java -cp "out:lib/*" com.busbook.Main "$@"
