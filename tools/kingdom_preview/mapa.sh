#!/bin/bash
# Dibuja una ciudad entera desde arriba. Uso: mapa.sh <reino> <tamaño> <semilla> <salida.png> [barrios=15]
HERE="$(cd "$(dirname "$0")" && pwd -W)"; ROOT="${KP_ROOT:-$HERE/../..}"
JDK=$(ls -d "$HOME"/.gradle/jdks/*/ | head -1); [ -x "$JDK/bin/javac.exe" ] || JDK=$(ls -d "$JDK"*/ | head -1)
JAR="$HOME/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar"; OUT="${KP_OUT:-$ROOT/build/kingdom_audit}"; K="${KP_SRC:-$ROOT/src/main/java/com/tcorigenes/tcorigenes/faction/kingdom}"; mkdir -p "$OUT"
[ -n "$KP_NOCOMPILE" ] || "$JDK/bin/javac" -nowarn -encoding UTF-8 -d "$OUT" "$K"/{Blueprint,Kit,Walk,Town,Suburbs,Finish,Interiors,Hollow,Flights,Sewers}.java "$K"/Cit*.java "$HERE/Mapa.java" "$HERE/Audit.java" || exit 1
[ -z "$1" ] || "$JDK/bin/java" -Xmx2g -cp "$(cygpath -w "$OUT")" com.tcorigenes.tcorigenes.faction.kingdom.Mapa "$(cygpath -w "$JAR")" "$@"
