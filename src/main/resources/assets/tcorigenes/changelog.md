# 0.5.0

## Dormir
- **Acostarse y despertarse:** ahora tienen animación. Te sentás en la cama y te recostás; al despertar mirás para arriba, adelante y a los costados, te sentás y recién ahí te levantás. A veces tu personaje piensa algo en voz alta. Con saltar la salteás.
- **Habilidades antes de dormir:** después de la pantalla de guardado se abre el árbol de habilidades. La noche te espera mientras elegís.
- **Árbol de habilidades:** al aplicar los cambios, la luz recorre los enlaces y cada nodo se enciende.

## La Luna
- **Templos ocultistas:** seis construcciones de piedra violeta, gris y negra. El gran templo mide más de cien bloques de lado; también hay un ídolo encapuchado, portales rotos, círculos de piedra, obeliscos y criptas con sus cofres. `/locate structure` los encuentra (`tcorigenes:moon_temple`, `moon_idol`, `moon_gate`, `moon_circle`, `moon_obelisk`, `moon_crypt`).
- **Bloques nuevos:** ladrillos, baldosas, pilares y glifos ocultistas.

## El Hombre Alargado
- Una criatura nueva que todavía no aparece en ningún lado: está solo con su huevo o con `/summon tcorigenes:hombre_alargado`. Primero te mira de lejos, después te acosa por la espalda, y al final corre.

## Las ciudades
- **Niños:** uno de cada cinco habitantes. Juegan a la mancha, tienen familia y sus propias charlas. Nadie los puede lastimar. En total hay un 10 % más de gente.
- **Nombres:** los rebeldes en negro, los creadores en blanco y los herejes en marrón, con el dios al que veneran entre paréntesis.
- **Librerías avanzadas:** en las ciudades lejanas aparecen las de Apotheosis. Romper una librería de un reino cuenta como robo, y los libros que suelta también.
- **Alarmas:** los guardias van a donde sonó, sin saber quién fue. Si te ven al lado del cofre, saben que fuiste vos; si estás lejos, quedan alerta, revisan gente y cuidan las salidas. La prueba puede empezar en cualquier momento dentro de 6 segundos.
- El click izquierdo ya no sirve para robar soportes de armadura.

## Sigilo
- **El ojo:** debajo de la mira, un ojo muestra cuánto te están viendo. Cerrado, nadie te ve. Se abre a medida que están por descubrirte, se pone ámbar cuando te perdieron y te buscan, y rojo cuando te detectan. Mira para el lado del que te ve. Agachado está siempre; parado aparece un momento cuando te detectan o te pierden.

## Los que pelean
- **Arqueros:** se mueven de lado a lado buscando ángulo, sin caerse, y corren para atrás cuando los alcanzás.
- **Escudos y coberturas:** contra las flechas se tapan con el escudo un poco más de lo que fallan. Muy de vez en cuando se cubren detrás de una pared.
- **Saltos precisos:** si no tienen camino hasta su enemigo, calculan un salto justo. Si no alcanza, rompen lo que los frena, y en última instancia suben o cruzan con tablones.
- **Gigantes rocosos:** tienen en cuenta su altura. En paz se agachan para pasar; peleando rompen lo que los frena.
- **Avanzadas:** el ataque termina solo cuando cae uno de los dos bandos. Los soldados que andan cerca se pueden sumar. El cofre privado pasa a ser del que gana, y ahora puede haber ballestas fijas.

## Las criaturas
- **Golpes:** todas lastiman cuando termina la animación, no cuando empieza, y se pueden esquivar. Las que lastiman al contacto siguen igual.
- **Zombie Bruiser:** tarda más en pegar y gira más lento.
- **Gulper Eel:** ya no lastima por rozarla.

## Armas y armaduras
- **Acero arcano y acero negro:** el 90 % de lo que hace y protege el dracgium. El 30 % del daño es de luz o lunar, y el set completo da +5 y un 20 % más de ese daño.
- **Durabilidad:** dracgium ×5, acero arcano y negro ×6, netherita y gravitita ×2, Sculk Sweeper y Dread Knight Sword ×4, Blade of Purity ×3. Bajan tide guardian (la mitad), yeti (60 %) y naga (40 %).
- **Nivel de minado:** diamante, dark metal, gravitita y netherita, fiery y wintry, y al final acero negro, acero arcano y dracgium.
- **Kimono inquietante:** set completo, con capucha, hakama y getas. Protege el 70 % de lo que protege el fiery.
- **Protección mágica y protección física:** dos atributos nuevos. La protección común ahora también frena la magia, salvo la que atraviesa armadura.
- Se fueron las katanas, lanzas y estoques repetidos de Valoria: los que tenías pasan a los equivalentes y conservan sus encantamientos.

## Recetas
- Las de Twilight Forest usan la forma de 5×5 de la mesa de nivel 3. Todo lo que se hacía en la de nivel 2 también se hace en la de nivel 3.
- Al buscar cómo se hace algo, las recetas de las mesas de nivel 2 y 3 salen primero.
- Cambiaron las del hacha improvisada y la armadura de espantapájaros. La de netherita para magos con un solo lingote ya no existe.

## Lo demás
- **Números de daño:** letra y animación nuevas, con el ícono de cada elemento. El daño común también sale así, sin la caja gris.
- **Puntos críticos:** siguen al cuerpo del monstruo cuando se mueve. Sirve para el hereje y para el ojo de halcón.
- **Rata humana ritualista:** ahora recibe su propio grimorio, con aliento venenoso, glotonería e invisibilidad.
- **Rata humana:** más angosta, con menos alcance, menos hambre y sed y el doble de estamina. Lo que lleva en la mano tiene su tamaño real. Los médicos y los guardias no la ayudan hasta conocerla.
- **Incansable:** efecto de poción nuevo. La estamina baja un 20 % más lento por nivel; desde el nivel 10 no baja.
- **Montar:** si matan a tu animal, caés y perdés 4 de vida. A los habitantes les pasa lo mismo.
- **Mundo nuevo:** aparecés en la frontera entre cuatro reinos. Si en ese mundo no se juntan cuatro, donde se junten tres o dos.
- **Tidal Ossuary:** más oscuro cuanto más profundo.
- **Ashen Realm:** no siempre hay polvo, y el calor borroso también se ve con shaders.
- **Máscara de gas:** ya no ocupa el lugar del casco. Va en la ranura Head de Curios, también con click derecho, y se puede usar junto con un casco.
- **Pantallas:** los botones de la izquierda del inventario se corren cuando abrís el panel de atributos o el libro de recetas, la frase de cada raza entra en su cuadro y el perfil muestra bien el elemento de la rata.
- **Comandos:** `/debug primal_caves` y `/debug overworld`.
- Romper bloques gasta tres veces menos estamina, los tentáculos del cielo son un 30 % más chicos y `/summon` de un meteorito ya cae.

## Instalación
Reemplazá `pathofascension-0.1.0.jar` en `mods/`. Las partes de la Luna que ahora tienen un templo se generan de nuevo en los mundos que ya existen; lo que había queda guardado en la carpeta del mundo, en `mapa_viejo_1`. Si construiste algo ahí, hacé antes una copia. Si venís de la 0.4.160 o de una anterior, el Tidal Ossuary y el Synthetic Wasteland también se generan de nuevo. Si venís de la 0.4.147 o de una anterior, copiá tu mundo: uno que abras con esta versión ya no abre con esas.
