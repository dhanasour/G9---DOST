#!/usr/bin/env sh
# Compiles the Java sources into ./out (works with any JDK 17+; no Maven or Gradle needed).
set -e
cd "$(dirname "$0")"
rm -rf out && mkdir -p out
if command -v javac >/dev/null 2>&1; then
  javac -d out $(find src/main/java -name '*.java')
else
  java -m jdk.compiler/com.sun.tools.javac.Main -d out $(find src/main/java -name '*.java')
fi
echo "Built into ./out"
