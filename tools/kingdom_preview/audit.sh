#!/bin/bash
# Revisa cuartos sin entrada y bloques flotando. Uso: audit.sh <reino|todas> <tamaño|todos> <semillas> [detalle]
HERE="$(cd "$(dirname "$0")" && pwd -W)"; ROOT="$HERE/../.."
JDK=$(ls -d "$HOME"/.gradle/jdks/*/ | head -1); [ -x "$JDK/bin/javac.exe" ] || JDK=$(ls -d "$JDK"*/ | head -1)
OUT="${KP_OUT:-$ROOT/build/kingdom_audit}"; K="$ROOT/src/main/java/com/tcorigenes/tcorigenes/faction/kingdom"; mkdir -p "$OUT"
[ -n "$KP_NOCOMPILE" ] || "$JDK/bin/javac" -nowarn -encoding UTF-8 -d "$OUT" "$K"/{Blueprint,Kit,Walk,Town,Suburbs,OutpostPlan}.java "$K"/{Finish,Interiors,Hollow,Flights,Sewers,Smithy}.java "$K"/Cit*.java "$HERE/Audit.java" || exit 1
"$JDK/bin/java" -Xmx2g -cp "$(cygpath -w "$OUT")" com.tcorigenes.tcorigenes.faction.kingdom.Audit "$@"
