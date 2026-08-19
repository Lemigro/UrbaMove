#!/usr/bin/env bash
set -euo pipefail

aqui="$(cd "$(dirname "$0")" && pwd)"
jdk21="/c/Program Files/Java/jdk-21"

if [ ! -x "$jdk21/bin/java" ]; then
  echo "JDK 21 nao encontrado em $jdk21" >&2
  exit 1
fi

export JAVA_HOME="$jdk21"
export PATH="$JAVA_HOME/bin:$PATH"

echo "Usando JAVA_HOME=$JAVA_HOME (somente nesta janela; o Java 8 do sistema nao muda)"
java -version

cd "$aqui"
exec ./mvnw spring-boot:run
