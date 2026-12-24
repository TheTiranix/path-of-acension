#!/bin/bash
# Compila los planos y dibuja un reino. Uso: render.sh <reino[@bioma]> <tamaño 0-2> <semilla> <salida.png> [giro inclinacion distancia x y z]...
HERE="$(cd "$(dirname "$0")" && pwd -W)"; ROOT="$HERE/../.."
JDK=$(ls -d "$HOME"/.gradle/jdks/*/ | head -1); [ -x "$JDK/bin/javac.exe" ] || JDK=$(ls -d "$JDK"*/ | head -1)
G="$HOME/.gradle/caches"; GSON="$G/modules-2/files-2.1/com.google.code.gson/gson/2.10.1/b3add478d4382b78ea20b1671390a858002feb6c/gson-2.10.1.jar"
JAR="$G/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar"; OUT="${KP_OUT:-$ROOT/build/kingdom_preview}"
K="$ROOT/src/main/java/com/tcorigenes/tcorigenes/faction/kingdom"
mkdir -p "$OUT"
if [ -z "$KP_NOCOMPILE" ]; then "$JDK/bin/javac" -nowarn -encoding UTF-8 -d "$OUT" -cp "$(cygpath -w "$GSON")" "$K/Blueprint.java" "$K/Kit.java" "$K/Walk.java" "$K/Finish.java" "$K/Regional.java" "$K/Interiors.java" "$K/Hollow.java" "$K/Flights.java" "$K/Sewers.java" "$K/Smithy.java" "$K/Town.java" "$K/Suburbs.java" "$K/OutpostPlan.java" "$K"/Cit*.java "$HERE/Preview.java" || exit 1; fi
[ -z "$1" ] || "$JDK/bin/java" -Xmx2g -cp "$(cygpath -w "$GSON");$(cygpath -w "$OUT")" com.tcorigenes.tcorigenes.faction.kingdom.Preview "$(cygpath -w "$JAR")" "$@"
