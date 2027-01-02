# Path of Ascension - todo lo que va FUERA del jar

El mod propio (`testamentodelacarne-0.1.0.jar`) trae el codigo y sus datos. Esta carpeta trae lo
demas que cambiamos del pack: **configs de mods ajenos, quests y scripts**. Asi todos juegan con
los mismos cambios. Los mods de terceros NO estan en este repo (ver `MODS.txt`).

## Como instalarlo

1. Instala los mods de `MODS.txt` (CurseForge / Modrinth). El pack usa **Just Enough Resources**
   (JER) para ver de que mob cae cada item.
2. Copia `testamentodelacarne-0.1.0.jar` (de `releases/` o de la Release de GitHub) a `mods/`.
3. Descomprime `PathOfAscension-configs-<version>.zip` (Release de GitHub) **encima de la carpeta
   de la instancia**: pisa los archivos de `config/` y `kubejs/`.
4. Abre el mundo de nuevo. Las quests y las configs de mods se leen al cargar.

## Que contiene

| Carpeta del repo | Va en la instancia | Que cambia |
|---|---|---|
| `config/toughasnails/` | `config/toughasnails/` | Sed al 10%, regeneracion sin depender de la sed, dano por temperatura extrema tras 1 dia |
| `config/apotheosis/` | `config/apotheosis/` | Bosses invasores tambien en Twilight Forest y The Aether |
| `config/twilightforest-common.toml` | `config/` | `cloudBlockPrecipitationDistance = 0`: con 32 miraba 32 bloques hacia arriba por cada criatura y cada tick |
| `config/shouldersurfing-client.toml` | `config/` | La mira de la camara al hombro busca a 64 bloques y no a 400: lo hace varias veces por cuadro |
| `config/modernfix-mixins.properties` | `config/` | `remove_spawn_chunks`: no mantiene cargados los 441 trozos del punto de aparicion. Prepararlos tardaba 80 a 90 segundos cada vez que se abria un mundo; ahora menos de uno. Una granja en el punto de aparicion ya no anda sola con los jugadores lejos |
| `config/tcorigenes-teclas.txt` | `config/` | Las teclas del pack, pensadas para un teclado 70%. El mod las pone una sola vez (`PackKeys`) y guarda las anteriores en `options_antes_de_las_teclas_1.txt`. Para que se vuelvan a poner en todos, subir el numero de `version` |
| `config/controlflex/radial_menu/` | `config/controlflex/radial_menu/` | Las 3 ruedas de funciones: Tab, Y y U |
| `legacy-kubejs/startup_scripts/ruedas_de_teclas.js` | `kubejs/startup_scripts/` | Hace que las ruedas funcionen con teclado: ControlFlex solo ejecuta lo elegido si hay un mando |
| `ftbquests/` | `config/ftbquests/` | Quests, con 1 punto de habilidad en las que dan XP |
| `fancymenu/` | `config/fancymenu/` | Menu principal tetrico (FancyMenu): fondo, logo, botones oscuros y ambiente sonoro en bucle. Recursos originales generados con `tools/gen_menu_assets.py` |
| `legacy-kubejs/` | `kubejs/` | Scripts de KubeJS |

## Para quien mantiene el repo

Si cambias una config (o cualquier cosa fuera del jar) en tu instancia, **copiala aqui y subela en
el mismo push**. Para generar el zip de una release: `python tools/make_release.py v0.2.0`.

## Licencia

El mod y los materiales de este repositorio son © 2026 Agustin (TheTiranix), todos los derechos reservados. Ver `LICENSE.txt` en la raiz. Las configs de mods ajenos que se incluyen aqui son solo los valores que elegimos; los mods en si pertenecen a sus autores (ver `MODS.txt`).
