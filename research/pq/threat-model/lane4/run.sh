#!/usr/bin/env bash
# Builds and runs Lane4.scala: sigma-state 6.0.7 and scalac 2.12.18, fetched by coursier (cs). Prints one CASE line an input.
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CS=$(command -v cs || echo "$HOME/.local/bin/cs")
CP=$("$CS" fetch --classpath org.scala-lang:scala-library:2.12.18 org.scorexfoundation:sigma-state_2.12:6.0.7 org.slf4j:slf4j-nop:1.7.36)
SC=$("$CS" fetch --classpath org.scala-lang:scala-compiler:2.12.18)
mkdir -p "$DIR/target"
java -cp "$SC" scala.tools.nsc.Main -nowarn -usejavacp -cp "$CP" -d "$DIR/target" "$DIR/Lane4.scala"
java -cp "$DIR/target:$CP" lane4.Lane4 | grep CASE
