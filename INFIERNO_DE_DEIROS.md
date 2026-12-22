# El Infierno de Deiros (dimensión `tcorigenes:hell`)

El cuerpo murió, el ojo no. Páter clavó a Deiros con su lanza y lo que quedó tirado es el Infierno: el cadáver de un ángel gigante, boca arriba, con
la cuenca vacía. Lo que se conoce como Deiros es el ojo, que se arrancó solo. Cuatro guardianes cuidan el cadáver y cada uno lleva un ojo suyo.

## El lugar
Es igual en todos los mundos. El cuerpo mide unos 1.200 bloques y la lanza llega a y=539. La lava está en y=109.

| Zona | Guardián | Arena |
|---|---|---|
| El vientre | Caronte | lago de lava con una isla de 90 x 60 |
| Las costillas | Cerbero | 160 x 140 |
| La ciudad en la palma de la mano | Minos | 68 de diámetro |
| El nido al pie del ala, en el Bosque de Plumas | Alecto | 88 de diámetro |
| Adentro del cráneo | Deiros | la cuenca |

El Flegetonte, el río de lava, sale del vientre y une todas las zonas.

## Cómo se entra
Es el rito del Cielo hecho al revés: la **Memoria del Cielo** en el Altar de Páter, a cielo abierto, entre cuatro columnas de piedra negra con magma
encima (a 3 bloques en diagonal). Páter lo toma como un insulto y destierra a todos los que estén adentro. Se cae a los pies del cadáver, sin daño.

## Cómo se sale
Trepando la lanza por su escalera. Arriba de todo, en la empuñadura, se vuelve al lugar del que se salió.

## Los guardianes
Cada uno suelta un **legendario**: abre el camino al que sigue, sirve en cualquier dimensión y no se pierde al morir. Cada jugador tiene su propia
cuenta: el que llega después pelea su pelea y gana el suyo.

1. **Caronte** → *Barca de Caronte*: navega cualquier líquido y el vacío (ahí cobra una pepita de oro cada 3 segundos).
2. **Cerbero** → *Colmillo de Cerbero*: trepar paredes y techos, y engancharse a bestias gigantes. (próximamente)
3. **Minos** → *Mazo de Minos*: caer sin daño con onda de choque, y sentenciar a un enemigo. (próximamente)
4. **Alecto** → *Pluma de Alecto*: aletear en el aire y volar hacia una presa marcada. (próximamente)

### Caronte
- **Primera parte, la barca.** Da vueltas a la isla y lo que se golpea es la barca (60.000 de vida). Ataques: *remazo* si estás cerca de la orilla;
  *almas* que te persiguen (se deshacen contra las costillas rotas de la isla); *marea*, un anillo de fuego que hay que saltar; y *embestida*: marca
  el camino, cruza la isla y queda encallado 6 segundos recibiendo la mitad más de daño.
- **Segunda parte, él.** Al romperse la barca se la queda cada jugador, y Caronte (90.000) flota en la lava. Hay que perseguirlo navegando. Escapa,
  se hunde y sale en otro lado, y hace saltar géiseres donde vas a estar.
- Ningún golpe le saca más del 3% de la vida. Si no queda nadie peleando, empieza de nuevo.

## Los modelos
`tools/hell_models/`: un generador por jefe (`caronte.py`, `cerbero.py`, `minos.py`, `alecto.py`) sobre `taller.py`, y los `.bbmodel` para abrirlos en
Blockbench. De dónde sale cada uno: Caronte de Doré, Miguel Ángel y el Charun etrusco; Cerbero de Blake y los vasos griegos; Minos de Doré y Miguel
Ángel; Alecto de Bouguereau y los vasos griegos.

## Para tocarlo
`hell/HellShape.java` dibuja todo sin clases de Minecraft, 1,75 veces más grande que sus medidas de diseño. `INFIERNO=-Dinfierno=true
tools/heaven_preview/render.sh` lo muestra sin abrir el juego. Lo que ya esté generado en un mundo no cambia: para ver cambios del terreno hay que borrar
`dimensions/tcorigenes/hell` de ese mundo.
