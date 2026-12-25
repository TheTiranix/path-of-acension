# Reinos y dimensiones (diseño de alejandr0)

Hay 9 reinos: 2 de Páter, 1 de Filis, 2 de Meidris, 2 de Deiros, 1 de Luna y 1 sin religión. El resto de asentamientos son pueblos.

**Implementado:** los 9 reinos generan ciudades propias (reemplazan a los campamentos de facción) con sus habitantes, guardias, razas y enemistades.
Faltan los elfos oscuros, los orcos y la ciudad de la dimensión Luna, porque esas razas y esa dimensión todavía no existen en el pack.

| Reino | Id | Estilo | Biomas |
|---|---|---|---|
| Páter I | `pater_1` | ciudad gótica amurallada | llanuras y praderas |
| Páter II | `pater_2` | archipiélago griego flotante con escalera hasta el suelo | montañas; Aether |
| Filis | `filis` | ciudad japonesa en cuadrícula | cerezos, costa, bosque de flores, abedules |
| Deiros I | `deiros_1` | ciudad maya desparramada, sin muralla | badlands, sabana |
| Deiros II | `deiros_2` | fortaleza infernal en estrella | desierto; Nether |
| Luna | `luna` | ciudad timúrida en medialuna sobre un lago | bosque oscuro, taiga, archwood |
| Meidris I | `meidris_1` | aldea celta con empalizada en una colina | bosque, taiga de pinos gigantes |
| Meidris II | `meidris_2` | ciudad élfica en los árboles | selva, pantano; Twilight Forest |
| Hereje | `hereje` | puerto vikingo con fiordo | nieve; Nether (warped), Twilight Forest nevado |

- Cada ciudad sale grande (50%), mediana (30%) o chica (20%); si el terreno no da, prueba con el tamaño menor.
- `/factionnpc locate <id>` busca la ciudad más cercana y `/factionnpc spawn <id> [guardia]` invoca un habitante.
- Los habitantes tienen más nivel cuanto más lejos del centro del mundo están. Los guardias llevan armas y armaduras del pack (`GuardGear.java`),
  y todos pelean contra los monstruos. Adentro de una ciudad no aparecen monstruos, ni
  dragones, ni mobs de Mowzie (`tags/entity_types/kingdom_intruders.json`): los que nacen con el terreno se sacan al cargarse (`KingdomEvents.java`) y los nidos
  y cuevas de dragón no se generan pegados a una ciudad. Quedan los domados, los que tienen nombre y los que invoca un jugador.
- Los materiales cambian según el bioma (`Regional.java`): la misma ciudad en un prado o en una llanura usa otra madera, otra piedra y otros colores.
- `Finish.java` repasa cada plano al final: cuelga de cadenas lo que quedó flotando, abre puertas y escaleras a los cuartos cerrados, pone losas en
  ventanas y cumbreras, y faroles donde falta luz. `tools/kingdom_preview/audit.sh <reino|todas> <tamaño|todos> <semillas>` cuenta lo que queda.
- Las torres de los castillos y de las murallas tienen puestos de tiro: troneras, mesa de flechas, blanco de práctica y arqueros que defienden sin bajar
  de su lugar (`Kit.archers`, `ShootFromPostGoal.java`).
- `Hollow.java` ahueca lo macizo y deja pisos de salas. `Flights.java` cambia las escaleras de mano por escaleras de verdad donde entran, y deshace la obra si corta un
  paso. `Finish.terraces` pone un escalón donde había que saltar. `Sewers.java` cava las alcantarillas de villas y capitales.
- `Interiors.java` parte y amuebla los interiores. Qué sala toca lo decide el ala (`Kit.wing`: real, sagrada o militar; sin ala, civil u hogar). Cada mueble o tabique
  se prueba y se deshace si deja algún lugar sin acceso.
- **Cofres privados** (`PrivateChestBlock`): en esas salas; botín en `loot_tables/chests/kingdom_private.json`. Abrirlos o romperlos es robar.
- Cada habitante tiene los números de su raza (`NpcRaces.java`; los elfos usan los del humano). Uno de cada cinco de los que están en la calle va montado
  (`Mounts.java`): caballo, moa, camello, caballo esqueleto, oso, hipogrifo o tusklin según el reino.
- **Reconstrucción** (`Repairs.java`, `RebuildGoal.java`): cada bloque que desaparece se compara con el plano de la ciudad; si era del reino, los constructores corren a reponerlo. El suelo cuenta hasta 3 bloques de profundidad; más abajo, y lo que construyó un jugador, no. Lo repuesto no suelta nada si
  se vuelve a romper, y los cofres vuelven vacíos.
- **Oficios** (`Blueprint.Job`): vecino, guardia, arquero, médico (`HealGoal.java`) y constructor (`RebuildGoal.java`, los únicos que reparan). La ropa la dibuja
  `JobLayer.java` y la pinta `tools/gen_job_outfits.py`.
- Población: los cupos `PEOPLE`, `INDOORS`, `GUARDS`, `ARCHERS`, etc. en `KingdomPiece.java` (unas 185 personas en una capital, un guardia de a pie cada cuatro o
  cinco vecinos). `Kit.crowd` solo pone los lugares posibles, no cuántos nacen. En las ciudades de antes sobra gente: se va sola al cargarlas (`isSurplus`).
- Una ciudad ya generada no cambia: hay que buscar una nueva.
- Planos: `faction/kingdom/City*.java`; para verlos sin abrir el juego, `tools/kingdom_preview`. Habitantes: `tools/npc_models` (con los `.bbmodel` de Blockbench).

### Cofres, alarma y encierros
- `Interiors.coffers`: secretos {1, 2, 4} en las salas menos expuestas (`openness`: macizos, palacio y templo, cerca del centro), con dos centinelas (`Job.SENTRY`,
  `PatrolGoal`) cada uno; prohibidos hasta {2, 5, 9} mas los que ya ponian los edificios; libres {1, 2, 3}. Botin en `tools/gen_kingdom_loot.py`; barriles en `Pantry`.
- `PrivateChestBlock.SECRET` elige textura, tabla y alarma. `Warnings` avisa antes de abrir (`/cofres aviso si|no`). Con Lootr la entidad es
  `compat/LootrPrivateChest`: la tabla no se gasta y cada jugador tiene su inventario; `LootrCompat.LOADED` se consulta aparte para no cargar esa clase sin el mod.
- `Alarm`: 35 segundos; avisa a todos los que pelean (`Mind.raise`) de a dos por tick, y mientras suena no hay limite de distancia ni hace falta que lo vean.
- `BreachGoal`: el guardia que persigue a un jugador y no tiene camino, o al que encerraron, rompe con la herramienta que toca en la otra mano. Respeta `mobGriefing`.
- `Ward` + `WardMixin`: adentro de una ciudad no se teletransporta un jugador. Se mira en `ServerPlayer` porque casi ningun mod dispara el evento; pasa lo que
  viene de comandos, puntos de guardado, FTB, diligencias y altares (por el nombre de la clase que llama).

### Entradas, soportes y estandartes (v0.4.143)

- **Puertas de la muralla:** oficio `WATCH` (`Kit.watch`): dos por puerta, siempre; `Repairs.relieve` repone al que falta. Son los primeros a los que `Customs` llama para revisar.
- **Soportes de armadura:** solo en unas pocas armerias (`Interiors.MOST_STANDS`). Tocarlos o pegarles tira la moneda (`faction/social/Stands`; desde la v0.4.146 de a una pieza y con 30 %): 15 % de ganar, y 30 % de que suene la alarma salga lo que salga. Perder lo traba para ese jugador.
- **Estandartes:** `Interiors.banners`: un par por sala (dos en los salones altos), colgados contra el techo y nunca de pie. En las ciudades viejas `Repairs.renew` saca los de pie que no tienen dibujo.
- **Barriles:** `Pantry`: 12 % con comida y 7 % con bebida como minimo.

## Murallas, delitos, sueño y enfermería (v0.4.144)

- **Revisión en la muralla:** `Blueprint.wall` / `gates` y `Repairs.wall()` dicen a qué distancia está el muro y la puerta más cercana. `Customs.atWall`: por la puerta revisan al entrar y al salir; el que pasa por otro lado queda `sneaked` y, cuando un guardia lo ve, lo revisan, baja la fama y le dan un golpe que no mata (`slap`). El plano de la ciudad tarda en estar listo: hasta entonces se guarda el camino del jugador (`Visit.trail`) y se revisa después.
- **Delitos (`Crimes.menace`):** prender fuego, lava, dinamita, explosiones y huevos de monstruos, además de los tiros de ballesta pesada. Solo cuentan si alguien del reino lo ve.
- **Barrido:** `FactionNpcEntity.hurt` y `MobTargetHelperMixin`: un guardia no lastima a otro guardia, salvo que sea su blanco. A un vecino sí, por accidente.
- **Ballestas pesadas:** `HeavyCrossbowBlock.Tier.of(reino, riqueza, tamaño)` elige el material. El que la usa no se puede mover (`HeavyCrossbowRenderer.Trigger`). Texturas y modelos: `tools/gen_heavy_crossbow.py`.
- **Sueño (`SleepGoal`):** de noche los que no son guardias van a una cama libre a menos de 120 bloques de su casa. `Interiors.beds` pone las camas antes que los demás muebles; en ciudades viejas entran donde haya lugar (`KingdomPiece.fitsBed`).
- **Enfermería (`SeekCareGoal` y `HealGoal`):** con menos del 60 % de vida y sin pelea van a un catre; el sanador tarda de 3 a 5 segundos. Cada sanador se instala en una enfermería que no tenga otro (`HealGoal.attend`).
- **Ahorro de ticks (`FactionNpcEntity.tick`):** los que están lejos y quietos corren 1 de cada 4 ticks. La cuenta tiene que ser la del servidor (`getTickCount() + getId()`), la misma que usa `Mob.serverAiStep`: con `tickCount`, a la mitad le tocaban siempre los ticks en los que no se empieza ninguna tarea.
- **Grito (`compat/AgonyScream`):** solo por golpes que en 3 ticks sacan el 20 % de la vida o más; el fuego ya no lo dispara.
- **Cielos:** `tools/gen_heaven_sky.py` pinta las caras, los tentáculos y los rayos (`hell_bolts.png`); `RiftSky.lightning` los hace destellar. La niebla de cada bioma va con el color del horizonte que imprime el script.

## Constructores, robos de a una pieza, Cerbero y Cielo (v0.4.146)

- **Constructores (`RebuildGoal`, `Repairs`):** se enteran a los 15 s de lo que se rompe cerca (24 bloques) y al minuto de lo demás. Brazo de 3,6 bloques desde los ojos, un bloque cada 14 a 22 ticks, siempre caminando. Si el camino no llega: columna de tablones (`Repairs.scaffold`, se desarma al bajar o se cae sola a los 60 s) o abren un paso en lo que sea de la ciudad (`Repairs.open`) y lo cierran al salir. Cargan 24 bloques y van a buscar más al lugar `deposito` del plano (o a la plaza).
- **Soportes (`Stands`):** se tironea 36 ticks de la pieza a la que se apunta y después la moneda (30 %). Sale de a una. Cada intento puede activar la alarma (30 %) o la alarga 15 s si ya suena.
- **Alarma (`Alarm`):** antes de sonar abre `SkillCheckScreen` (`SkillCheckPacket`, ida y vuelta): tres aciertos seguidos la frenan. `steadiness` la hace más fácil con la clase arquero, la suerte y la probabilidad de crítico. Si suena, el primer guardia sale a los 7 s y después uno cada medio segundo.
- **Salas (`Interiors.WALLED`):** con muralla, por lo menos dos salas de armas en los edificios principales y dos de curaciones. `tools/kingdom_preview/audit.sh salas 1` las cuenta.
- **Herrería (`Smithy`):** ocupa el terreno de una casa de `Kit.fillStreets`, así no se mueve nada más de la ciudad. Hay una por ciudad y dos en las capitales.
- **Escaleras (`Flights.isGallery`):** entre las columnas de una galería abierta queda la escalera de mano.
- **Cerbero (`CerberoEntity`):** los golpes van con un reloj propio (`clock`, en ticks de animación, desde -4 por la transición) y la animación al mismo paso (`tempo`). A mitad de vida `awaken`: se abre el ojo (controlador `ojo`, aparte) y suma `frenesi` y `mirada`. El modelo y las animaciones salen de `tools/hell_models/cerbero.py`.
- **Cielo:** `HeavenLights` dibuja las estrellas que titilan, las galaxias y las fugaces; `RiftMotes`, las partículas propias de cada bioma (no dependen del ajuste de partículas del juego, solo cambia la cantidad). `HeavenChunkGenerator` marca escaleras, vallas y muros para que se unan con sus vecinos.
- **Mesa celestial (`CraftingGate`):** nivel 4. Lo de Celestisynth solo sale ahí o en la starlit factory.
- **Armadura wintry (`WintryArmorItem`):** modelo de `tools/armor_models/wintry.py` (con un nombre de archivo al final dibuja una vista). `ArmorGlowLayer` es el brillo de todas las armaduras con modelo propio. Los íconos de arcane y black steel salen de `tools/gen_set_icons.py`.
- **Minerales (`tools/gen_ores.py`):** zafiro en pizarra profunda y dark metal en piedra del End.

## FPS en las ciudades
- `client/Sight` (con `EntitySightMixin` y `BannerSightMixin`): seres vivos de hasta 1,5 × 2,8 bloques y estandartes tapados por paredes no se dibujan. Doce rayos cada 4
  ticks. Jugadores, jefes y los que brillan se dibujan siempre.
- `CampfireSmokeMixin`: el humo de una fogata sale solo a menos de 48 bloques (12 si está bajo techo).
- `WeaponRegistryMixin`: guarda el nombre registrado de cada arma, que Better Combat buscaba varias veces por criatura en cada tick.
- Para medir: la misma ciudad recién hecha y asentada, alternando antes y después; con la ciudad recién generada los números no sirven.

### Riqueza según la distancia
- `kingdom/Riches`: escalón 0 (hasta 2500 bloques del spawn), 1 (2500), 2 (7500) y 3 (15000), en línea recta y sin escalar por dimensión. Lo mejor (black steel,
  arcane, netherite y gravitite: valen lo mismo en `WeaponBalance`) solo en el 3.
- Lo usan `GuardGear` (tres trajes por reino: común, bueno y mejor; `GEAR` sube la versión y re-viste a los guardias viejos al cargarlos), las ballestas (la de
  black steel se cambia por la de hierro al armar el plano) y el botín.
- Botín: `tools/gen_kingdom_loot.py` separa cada tabla por escalón con la condición `tcorigenes:riches`. Se evalúa al abrir, así que vale para cofres ya puestos.
  Los libros encantados salen de `minecraft:book`: a un `enchanted_book`, `enchant_with_levels` no le agrega nada.
- Arreglos a edificios de ciudades ya hechas: `Kit.redone(caja)` en el plano y `Repairs.renew` la repone una sola vez por chunk.
- `audit.sh` sube cada escalinata de `Kit.steps` por separado ("escalinatas cortadas").

### Combate, caminos y ballestas pesadas
- `kingdom/Routes`: mapa de pasos de la ciudad (sale de `Walk`, se arma con el plano fuera del hilo principal). Para perseguir a un jugador se cuenta una sola vez
  cuantos pasos faltan desde cada celda (1 ms) y todos lo siguen; `Repairs.route` lo pasa a un `Path` y lo descarta si algo ajeno tapa los primeros pasos.
  `CityNavigation` lo usa de lejos o entre pisos; de cerca y afuera de las ciudades busca como vanilla, sumando escaleras de mano, portones y tapas.
- `Talent` (sale del UUID): cambia vida, ataque, paso, velocidad de golpe y ganas de esquivar. `Reflexes`: escudo entre golpes y paso al costado.
- `GuardGear.giveOffhand`: escudo o segunda arma sin pasar de 100 en `WeaponWeights`, igual que un jugador; con un arma de dos manos, nada.
- Magos (`Job.MAGE`, `CastGoal`, `siege/Element`, `SpellBoltEntity`): {1, 4, 8} por ciudad, sin armadura.
- Ballesta pesada (`siege/HeavyCrossbowBlock` y su entidad): daño {12, 18, 26} segun el material, 3% real. `Interiors.batteries` pone {2, 5, 10} por ciudad con su
  ballestero (`Job.GUNNER`) atras y saca el antepecho de adelante. `ManCrossbowGoal` la usa; un guardia comun solo si no tiene como llegar a pie.
  Modelo: `tools/block_models/heavy_crossbow.bbmodel` y `tools/gen_heavy_crossbow.py`.

### Trato con los habitantes (`faction/social`)

- **Crímenes** (`Crimes.java`): robar, golpear y matar. Solo se entera quien lo ve (de frente, sin paredes). El valiente encara al culpable; el miedoso corre a
  avisar a los guardias (`CallForHelpGoal`). Recién cuando los guardias lo saben baja la reputación: −15 robo, −8 golpe, −35 muerte. Si el testigo muere
  antes de avisar y nadie ve esa muerte, no pasó nada.
- **Memoria** (`Mind.java`): cada habitante guarda el vínculo con cada jugador (−100 a 100), lo peor que le vio hacer y si ya lo contó. No se borra con el
  tiempo. Si el jugador muere dejan de cazarlo, pero lo recuerdan; se perdona con regalos hasta volver a 0, salvo una muerte.
- **Reputación** (`Reputation.java`): por jugador y reino, compartida por todas sus ciudades. Con −60 o menos los guardias atacan al verlo.
- **Charla** (`Dialogue.java`, `TalkScreen.java`): clic derecho. La lleva el servidor: cada paso es una frase y una lista de respuestas (clic o su número).
  - *Charlar*: un tema con tres respuestas; cuál cae bien depende de con quién se habla (carácter, reino, oficio, raza, y si es de noche, llueve o le rompieron
    algo a la ciudad). No repite temas hasta agotarlos; cuatro por día.
  - *Preguntar*: quién es, su familia, dónde queda un lugar (con chispas que marcan el camino, `Guide.java`), rumores ciertos del modpack, qué piensa del jugador y
    la historia del reino. Las alcantarillas se las cuenta solo a un amigo.
  - *Favores*: pide algo de su oficio; al traerlo, +12 de vínculo, +5 de reputación y esmeraldas. Uno por día y habitante.
  - El médico cura (gratis con vínculo 15, si no por 2 esmeraldas); se le puede regalar, contar un chiste, pedir perdón o que acompañe (vínculo 40; un guardia, 60;
    hasta 3 a la vez). A un amigo le guarda algo cada tres días.
- **Vida propia** (`Mind.java`, `Kin.java`, `Mood.java`): ánimo del día, pareja, hermanos (mismo apellido), amigos y rivales, que son otros habitantes de verdad de
  la ciudad; si uno muere, el otro queda tres días de luto. Cada vecino tiene un oficio (`Dialogue.trade`).
- **En voz alta** (`Speech.java`, `Chatter.java`, `ChatterGoal`, `faction/client/Bubbles.java`): charlan entre ellos y le hablan al que pasa, con globos.
- **Barrios** (`Town.java`, `Suburbs.java`, `Atlas.java`): cada ciudad es el casco (`Cities.build`) más hasta cuatro barrios, uno por cuadrante, que la llevan al
  doble de lado con el mismo contorno. Lo propio de cada reino (casas, campos, muralla, lugares) está en el método `suburb` de cada `City*`. Un barrio no es
  una pieza de la estructura, porque una estructura llega solo a 8 chunks de su inicio: se arma preguntándole a `Atlas` qué ciudades hay cerca, sin cargar
  su chunk. Lo averiguado se guarda en `data/tcorigenes_atlas.dat` (si cambia cómo se elige el lugar de una ciudad hay que subir `Atlas.RULES`), y desde el hilo
  del juego se pregunta siempre sin esperar. Donde el terreno no da no hay barrio (`KingdomStructure.quarters`). Las ciudades de antes no tienen. Para verla entera desde arriba:
  `tools/kingdom_preview/mapa.sh`; un barrio solo se pide como `reino+3` en `audit.sh` y `render.sh`.
- **Territorios** (`Territory.java`, `Borders.java`): cada ciudad de superficie reclama la tierra de alrededor (`REACH`, según el tamaño) y donde se tocan dos manda la
  que queda más cerca para su tamaño; lejos de todas y entre dos en guerra (`EVEN`) no es de nadie. Sale solo de `Atlas`, así que se sabe sin generar el terreno; lo único que se guarda son las avanzadas que cambiaron de manos.
  Al cruzar sale un cartel, en la línea hay mojones y `/territorio` dibuja el mapa.
- **Avanzadas** (`Outposts.java`, `OutpostPlan.java`): puestos chicos cerca de las fronteras entre reinos en guerra (`Kingdom.isAtWar`:
  Páter, Filis y Meidris contra Deiros y Luna, y los Herejes contra todos). Se construyen como la parte 5
  de un `KingdomPiece`. Para dibujar una: `render.sh reino+5`.
- **Guerra** (`realm/War.java`, `MarchGoal.java`, `StormGoal.java` para subir a la torre): con un jugador cerca, el rival manda tropa a tomar la avanzada; si la aguanta 8 segundos sin defensores, cambia la
  bandera y con ella la frontera. También salen patrullas. Las ciudades no se atacan. Se apaga con `doPatrolSpawning`.
- **Robos** (`Stolen.java`): lo que sale de un cofre prohibido, lo que suelta un bloque valioso (tag `valuables`) y lo que se fabrique con eso llevan la marca
  `pa_robado`, también adentro de una bolsa o mochila. Un guardia a menos de 7 bloques sospecha de a poco; la marca se va a más de 100 bloques.
- **Revisión** (`Customs.java`, `InspectGoal`): en villas y capitales, un guardia al entrar y otro al salir. Irse sin dejarse revisar es como robar.
- Los textos: `tools/gen_npc_lines.py` (frases cortas) y `tools/npc_topics.py` (temas, favores, rumores, chistes). El primero escribe los 8 idiomas y
  `data/tcorigenes/charlas.json`.

| # | Dios / bando | Dimensiones | Composición | Relaciones |
|---|---|---|---|---|
| 1 | Deiros (rebelde) | Overworld | mayormente humanos; a futuro elfos oscuros; en menor medida demonios y gigantes rocosos | buena con los reinos del panteón rebelde. Matan a cualquier ángel o elfo de luz, salvo un jugador con favor positivo hacia el panteón rebelde |
| 2 | Deiros (rebelde) | Overworld y Nether | mayormente demonios; algunos humanos, elfos oscuros y orcos (a futuro) y algunos gigantes rocosos | igual que el 1 |
| 3 | Páter (creador) | Overworld | mayormente humanos; menos ángeles; incluye elfos de luz y gigantes rocosos | buena con el panteón creador. Matan a cualquier demonio, troll, goblin, orco o elfo oscuro que se acerque, salvo un jugador con favor positivo con el panteón creador |
| 4 | Páter (creador) | Overworld y Aether | solo humanos y mayormente ángeles | igual que el 3 |
| 5 | Filis | Overworld | cualquier raza menos demonios, mayormente humanos; muy raro ver elfos oscuros | |
| 6 | Meidris | Overworld | cualquier raza menos demonios, mayormente humanos; muy raro ver elfos oscuros | |
| 7 | Meidris | Overworld y Twilight Forest | mayormente elfos de luz | |
| 8 | Luna | Overworld y Luna | igual composición que el reino 1 | ataca a las mismas razas que el reino 1 |
| 9 | Hereje | todas las que sea | todas las razas, mayormente humanos | hostil a todos los demás reinos |

## Progresión dimensional (versión vigente, de alejandr0)
- **Nivel 1: Overworld básico.** Supervivencia, algo de exploración, equipaciones básicas y primer contacto con los reinos. Océano y dark metal.
- **Nivel 2: Nether (infierno superficial) y Aether (cielo superficial).** Netherite o gravitite para mejorar (upgradear) los ítems de dark metal.
- **Nivel 3: Twilight Forest (dimensión de humanoides y magia de Meidris) y Alex's Caves (dimensión primitiva y de carne de Meidris).** Fiery o wintry para mejorar los ítems de netherite o gravitite.
- **Nivel 4: End, exploración más avanzada del Overworld y dragones.** Al matar al Ender Dragon se adquiere el conocimiento sobre los dragones: se descubre cómo extraer sangre y escamas para crafteos (dragon scale y dragonmetal) y se puede domesticarlos.
- **Nivel 5: Macabre y Valoria.**
- **Nivel 6: Tidal Ossuary y Synthetic Wasteland.** Sus criaturas arrancan en nivel 50.
- **Nivel 7: Luna y Ashen Realm.** Sus criaturas arrancan en nivel 100.
- **Nivel 8: Heaven y Hell**, donde residen los dioses. Arrancan en nivel 150. Ver `CIELO_DE_PATER.md` e `INFIERNO_DE_DEIROS.md`.

### Las cuatro dimensiones sin fin
Por ahora está hecho el aspecto: terreno, bloques, cielo, sonido y criaturas. Falta la jugabilidad (cómo se llega, jefes, recompensas); hoy se entra con `/tidal_ossuary`, `/synthetic_wasteland`, `/luna` y `/ashen_realm` (operador).

| Dimensión | Cómo es | Criaturas |
|---|---|---|
| Tidal Ossuary | Mar negro casi sin islas, arrecifes que brillan, fosas y una ciudad hundida. Cada tanto se abre un ojo en el cielo | Rape abisal, pez pelícano, medusa corona |
| Synthetic Wasteland | Placas de circuito, torres con núcleo, bobinas, fábricas y chatarra | Centinela, chatarrero |
| Luna | Cráteres, mares de basalto y lo que dejaron los que se fueron. Black steel: 11,6 bloques por chunk contra 14,6 de diamante en el Overworld | Traje vacío, tardígrado gigante |
| Ashen Realm | Arena blanca y roja, pirámides, cristales y cactus. El día y la noche duran el triple; de día quema, de noche hiela; dos lunas | Escorpión solar, manta de arena |

- **Código:** `realm/`. Cada dimensión se dibuja en su `*Shape.java`; el cielo y la luz están en `client/RealmSky.java`; las criaturas, en `RealmCreature.java`.
- **Se generan con** `tools/gen_realm_blocks.py`, `tools/gen_realm_sky.py`, `tools/gen_dimension_sounds.py` y `tools/realm_models/criaturas.py`.
- **Para verlas sin abrir el juego:** `REINO=luna SEMILLA=0 bash tools/heaven_preview/render.sh salida.png -256 -256 256 256 30 25 160 0 100 0`.
- **Un mundo que abrió estas dimensiones no abre con una versión del mod anterior a ellas.** `tools/quitar_dimensiones.py` se las saca del `level.dat`.

Estado de implementación: ya existen los lingotes de Phoenix/Valkyrie (mejora de netherite/gravitite en la mesa de herrería), el set wintry y la nueva receta del fiery ingot. Pendiente: mejora de dark metal con netherite/gravitite, mejora de netherite/gravitite con fiery/wintry, y el "conocimiento de dragones" tras el Ender Dragon (extracción de sangre y escamas, y domesticación).
