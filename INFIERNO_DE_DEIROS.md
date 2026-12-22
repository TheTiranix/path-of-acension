# El Infierno de Deiros (dimensión `tcorigenes:hell`)

El cuerpo murió, el ojo no. Páter clavó a Deiros con su lanza y lo que quedó tirado es el Infierno: el cadáver de un ángel gigante, boca arriba, con
la cuenca vacía. Lo que se conoce como Deiros es el ojo, que se arrancó solo. Cuatro guardianes cuidan el cadáver y cada uno lleva un ojo suyo.

## El lugar
El cuerpo es igual en todos los mundos: mide unos 1.200 bloques y la lanza llega a y=539. La lava está en y=109. Se cae a los pies, y se entra por el
**tajo de la rodilla derecha**: la pierna está hueca y lleva a la cadera y al vientre.

| Zona | Guardián | Arena |
|---|---|---|
| El vientre | Caronte | lago de lava con una isla de 90 x 60 |
| Las costillas | Cerbero | 160 x 140 |
| La ciudad en la palma de la mano | Minos | 68 de diámetro |
| El nido al pie del ala, en el Bosque de Plumas | Alecto | 88 de diámetro |
| Adentro del cráneo | Deiros | la cuenca |

El Flegetonte, el río de lava, sale del vientre y une todas las zonas.

### El páramo
A unos 1.200 bloques del centro termina lo de Deiros y empieza lo de los otros ángeles que cayeron con él. **No tiene borde y es distinto en cada
mundo** (`hell/HellWastes.java`).

| Terreno | Qué hay |
|---|---|
| Ceniza | campos de estacas con jaulas, torres, fosas de almas, puertas sin salida, cráneos, costillares y manos gigantes, árboles que sangran |
| Mares de lava | islas de basalto, volcanes y ángeles atravesados por lanzas |
| Montañas de basalto | hasta y=300, con torres y volcanes |
| Páramo congelado | gigantes y condenados atrapados en el hielo |
| Tierra de carne | bocas con dientes, ojos que miran, manos |

Torres, cráneos y altares tienen cofre (`chests/hell_wastes`).

### Quiénes lo habitan
- **Almas condenadas:** lloran, suplican, se arrastran o caminan en fila con su cadena. No atacan. Si pasás cerca te piden ayuda; matarlas las libera.
- **Malebranche:** 160 de vida. Buscan almas y las azotan. Si ven a un jugador, van por él.
- **Diablillos:** 45 de vida. Vuelan alrededor y tiran fuego.

No aparecen en las arenas de los guardianes (`hell/HellLife.java`).

## Cómo se entra
Es el rito del Cielo hecho al revés: la **Memoria del Cielo** en el Altar de Páter, a cielo abierto, entre cuatro columnas de piedra negra con magma
encima (a 3 bloques en diagonal). Páter lo toma como un insulto y destierra a todos los que estén adentro. Se cae a los pies del cadáver, sin daño.

## Cómo se sale
Trepando la lanza por su escalera. Arriba de todo, en la empuñadura, se vuelve al lugar del que se salió.

## Los guardianes
Cada uno suelta un **legendario**: abre el camino al que sigue, sirve en cualquier dimensión y no se pierde al morir. Cada jugador tiene su propia
cuenta: el que llega después pelea su pelea y gana el suyo.

Cada guardián aparece recién cuando ese jugador venció a los anteriores.

1. **Caronte** → *Barca de Caronte*: navega cualquier líquido y el vacío (ahí cobra una pepita de oro cada 3 segundos).
2. **Cerbero** → *Colmillo de Cerbero*: en la mano, trepar paredes y techos. Usado contra una bestia enorme, quedar colgado de ella 8 segundos y pegarle.
3. **Minos** → *Mazo de Minos*: sin daño de caída con solo llevarlo; en la mano, caer es un mazazo que crece con la altura. Usado contra un enemigo lo
   sentencia 8 segundos: no se cura, no se teletransporta y casi no se mueve.
4. **Alecto** → *Pluma de Alecto*: en la mano se planea; usada en el aire, hasta 4 aletazos (con elytra, un impulso). Agachado marca a alguien y vuela
   hasta él.

### Caronte
- **Primera parte, la barca.** Da vueltas a la isla y lo que se golpea es la barca (60.000 de vida). Ataques: *remazo* si estás cerca de la orilla;
  *almas* que te persiguen (se deshacen contra las costillas rotas de la isla); *marea*, un anillo de fuego que hay que saltar; y *embestida*: marca
  el camino, cruza la isla y queda encallado 6 segundos recibiendo la mitad más de daño.
- **Segunda parte, él.** Al romperse la barca se la queda cada jugador, y Caronte (90.000) flota en la lava. Hay que perseguirlo navegando. Escapa,
  se hunde y sale en otro lado, y hace saltar géiseres donde vas a estar. A distancia usa magia de fuego: a flote tira ráfagas de *bolas de fuego* con el
  farol, y sumergido (ahí no se lo puede golpear) nada por debajo mientras de la lava salen *bombas* que caen donde está marcado.
- **En la isla.** Cada 20 segundos, si hay alguien en la isla, sube de un salto (el lugar se marca; al caer sale un anillo de fuego) y pelea a pie unos 16
  segundos, con remazos y golpes al suelo. Es el mejor momento para pegarle. Después vuelve a la lava, antes si todos se fueron de la isla.
- Si no queda nadie peleando, empieza de nuevo.

### Cerbero
- 180.000 de vida. Hasta la mitad pelea **encadenado** al esternón: no llega a los bordes de la arena. Después corta la cadena y es mucho más rápido.
- *Mordida* de frente, *zarpazo* ancho que empuja, *salto* a donde vas a estar (al caer suelta un anillo que hay que saltar) y *fuego* con las tres
  cabezas, que deja el piso ardiendo. Después del fuego queda jadeando 3,5 segundos y recibe la mitad más de daño.

### Minos
- 220.000 de vida. Lento, y cada golpe avisa. *Mazazo* que parte el piso en cinco grietas, *barrido* que empuja hacia el borde de la mano, *pisotón*
  con anillo de fuego y *coletazo* en línea que te trae hasta sus pies.
- *Sentencia*: lee la tabla y durante unos segundos le caen mazazos del cielo a cada jugador, donde esté parado. Con la mitad de la vida son más.

### Alecto
- 200.000 de vida. Vuela alrededor de su presa a poca altura. *Picada* (si no le pega a nadie queda clavada 4 segundos y recibe la mitad más de daño),
  *antorchazo*, *plumas* en abanico y *grito*, que marca a un jugador: durante 10 segundos solo lo persigue a él.

### Deiros
- Los cuatro ojos de la frente del cadáver se cierran con cada guardián vencido. Con los cuatro, Deiros aparece cuando entrás al cráneo por la cuenca.
- Si todos mueren o se van, se esconde y hay que volver a entrar. Al morir se abre la garganta, para volver caminando al vientre.

## Para probar
`/hell caronte`, `/hell cerbero`, `/hell minos`, `/hell alecto` y `/hell deiros` (con trucos) dejan en la puerta de cada uno y dan los legendarios
anteriores. `hell/Guardian.java` tiene lo que comparten los cuatro.

## Los modelos
`tools/hell_models/`: un generador por jefe (`caronte.py`, `cerbero.py`, `minos.py`, `alecto.py`) sobre `taller.py`, y los `.bbmodel` para abrirlos en
Blockbench. De dónde sale cada uno: Caronte de Doré, Miguel Ángel y el Charun etrusco; Cerbero de Blake y los vasos griegos; Minos de Doré y Miguel
Ángel; Alecto de Bouguereau y los vasos griegos. Las almas y los demonios están en `condenados.py`, sobre los Malebranche de Doré.

## Para tocarlo
`hell/HellShape.java` dibuja todo sin clases de Minecraft, 1,75 veces más grande que sus medidas de diseño. `INFIERNO=-Dinfierno=true
tools/heaven_preview/render.sh` lo muestra sin abrir el juego. Si cambia el terreno, sumar uno en `hell/MapUpdate.java`: los mundos que ya lo tenían lo generan
de nuevo y lo anterior queda en `dimensions/tcorigenes/hell/mapa_viejo_N`.

Los sonidos salen de `tools/gen_dimension_sounds.py`.
