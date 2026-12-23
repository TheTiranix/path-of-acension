# El Cielo de Páter (dimensión `tcorigenes:heaven`)

Páter busca lo perfecto, y para él lo perfecto es simétrico. Después de la Caída cerró el cielo: el centro quedó intacto y sin un solo error;
alrededor flotan los pedazos de lo que Deiros rompió.

## El lugar
Hasta el Umbral es igual en todos los mundos. Desde el centro hacia afuera:

| Zona | Distancia | Qué hay |
|---|---|---|
| El Trono de Páter | 0 a 165 | palacio con cúpula y un único trono, a la medida de Páter, mirando a la entrada |
| Los Jardines Perfectos | hasta 505 | cuatro templos con campana, cuatro laberintos con cofres y árbol dorado, ocho glorietas, muralla con puertas |
| Las Ruinas de la Caída | hasta 890 | islas rotas, quemaduras de Deiros, ocho tipos de ruinas con cofres |
| El Umbral del Cielo | hasta 1250 | la isla de llegada (0, 960), con el Pozo de la Caída |
| El archipiélago | sin fin | islas distintas en cada mundo: praderas con cascadas, bosques dorados, ruinas, cristales, cementerios de espadas, templos enteros, picos y aros para pasar volando. Ballenas y animales del Aether |

Los jardines son simétricos bloque a bloque en ocho partes. Lo único sin reflejo es el trono.

El cielo es propio: oscuro, pintado, con tentáculos grises y blancos que se mueven; Hell tiene el mismo en cian pálido (`client/RiftSky.java`; los pinta `tools/gen_heaven_sky.py`).

## Cómo se sube
1. Altar de Páter en el Overworld, a cielo abierto.
2. Cuatro columnas a 3 bloques en diagonal del altar: tres bloques de cuarzo y uno de oro encima.
3. Todo lo que rodea al altar (4 bloques a cada lado, 5 de alto) tiene que ser simétrico. Si no lo es, Páter marca el error con un rayo.
4. Click derecho en el altar con la **Memoria del Cielo** (no se gasta). Suben todos los que estén entre las columnas.

## Cómo se vuelve
Del Cielo no se sale: se cae. Quien salta al vacío o al Pozo cae sobre el mundo, encima del altar por el que subió, sin daño.

## Reglas
- **Lo perfecto no se toca:** romper o poner bloques adentro de la muralla está prohibido y trae un rayo. Las ruinas se pueden minar.
- **Las cuatro campanas:** cada una llama guardianes. Con las cuatro, Páter despierta en su trono; al morir, las campanas se callan y se puede repetir.
- **Guardianes** (mod HolyHell): ángeles, querubines y espíritus en los jardines; herejes, kamikazes y resucitados en las ruinas. Nivel base +25.

## Para tocarlo
`heaven/HeavenShape.java` dibuja todo sin clases de Minecraft. `tools/heaven_preview/render.sh` lo muestra con las texturas reales sin abrir el
juego, y con `prueba` revisa la simetría y que se llegue caminando a las campanas. El archipiélago
está en `heaven/HeavenIsles.java`. Si cambia el terreno, ver `hell/MapUpdate.java`.
