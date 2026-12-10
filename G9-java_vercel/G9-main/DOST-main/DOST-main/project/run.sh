#!/usr/bin/env sh
# Builds and starts the site at http://localhost:8080  (change with PORT=9090 ./run.sh)
set -e
cd "$(dirname "$0")"
./build.sh
exec java -Ddost.root=. -cp out ph.gov.dost.App
