#!/bin/bash
# Con "prueba" en vez de camaras revisa simetria y caminos: render.sh x.png -512 -512 512 1000 prueba
# Con REINO=luna adelante (o tidal_ossuary, synthetic_wasteland, ashen_realm) dibuja esa dimension; SECO=true le saca el agua y SEMILLA=n es la del mundo.
# Con INFIERNO=-Dinfierno=true adelante dibuja el Infierno.
# Dibuja un pedazo del Cielo. Uso: render.sh <salida.png> <xMin> <zMin> <xMax> <zMax> [giro inclinacion distancia x y z]...
HERE="$(cd "$(dirname "$0")" && pwd -W)"; ROOT="$HERE/../.."
JDK=$(ls -d "$HOME"/.gradle/jdks/*/ | head -1); [ -x "$JDK/bin/javac.exe" ] || JDK=$(ls -d "$JDK"*/ | head -1)
G="$HOME/.gradle/caches"; GSON="$G/modules-2/files-2.1/com.google.code.gson/gson/2.10.1/b3add478d4382b78ea20b1671390a858002feb6c/gson-2.10.1.jar"
JAR="$G/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar"; OUT="$ROOT/build/heaven_preview"
K="$ROOT/src/main/java/com/tcorigenes/tcorigenes/heaven"
mkdir -p "$OUT"
"$JDK/bin/javac" -nowarn -encoding UTF-8 -d "$OUT" -sourcepath "$(cygpath -w "$ROOT/src/main/java")" -cp "$(cygpath -w "$GSON")" "$K/HeavenCanvas.java" "$K/Sight.java" "$K/HeavenShape.java" "$K/HeavenIsles.java" "$K/../hell/HellShape.java" "$K/../hell/HellWastes.java" "$K"/../realm/{Brush,Realm,MoonShape,MoonTemples,TidalShape,SyntheticShape,AshenShape}.java "$HERE/Preview.java" || exit 1
[ -n "$1" ] && "$JDK/bin/java" -Xmx3g $INFIERNO ${REINO:+-Dreino=$REINO -Dseco=${SECO:-false} -Dsemilla=${SEMILLA:-0} "-Dpropios=$ROOT/src/main/resources/assets/tcorigenes"} -cp "$(cygpath -w "$GSON");$(cygpath -w "$OUT")" com.tcorigenes.tcorigenes.heaven.Preview "$(cygpath -w "$JAR")" "$ROOT"/libs/aether-*.jar "$@"
