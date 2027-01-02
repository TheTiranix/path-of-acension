"""Los tomos que enseñan recetas: lo que dicen, sus esquemas y sus dibujos. Que objeto enseña cada uno esta en data/saberes.json ("objetos"), que este guion no toca.

Escribe las paginas en saberes.json, los textos en los 8 idiomas, y las tapas y grabados. Uso: python tools/gen_tomos.py
"""
import json, math, os, random
import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources')
A = os.path.join(ROOT, 'assets/tcorigenes')
SABERES = os.path.join(ROOT, 'data/tcorigenes/saberes.json')

# id: (color de la tapa, color del dibujo, titulo, quien lo escribio, [paginas de texto], esquema (filas de objetos y '>' o '+'), pie del esquema, recetas que se muestran)
T = {}


def tomo(i, cover, ink, title, by, pages, rows, caption, show):
    T[i] = dict(cover=cover, ink=ink, title=title, by=by, pages=pages, rows=rows, caption=caption, show=show)


tomo('metalurgia_1', '#7a4a34', '#d8d2c4', ('Metalurgia I: el hierro', 'Metallurgy I: Iron'), ('Cuaderno de un herrero de Páter', 'Notebook of a smith of Pater'), [
    ('La piedra se parte y la madera se pudre. El hierro no hace ninguna de las dos cosas, y por eso los reinos se fundaron al lado de una veta y no al lado de un río.\n\nSe lo reconoce por las manchas color durazno en la roca gris. Cede con un pico de piedra; con uno de madera, la mena se deshace y no queda nada.',
     'Stone breaks and wood rots. Iron does neither, which is why kingdoms were founded next to a vein and not next to a river.\n\nYou can tell it by the peach-coloured spots on grey rock. It yields to a stone pickaxe; with a wooden one the ore crumbles and nothing is left.'),
    ('El mineral en bruto se derrite en cualquier horno que aguante carbón. Lo que sale es un lingote: blando todavía, pero obediente.\n\nRegla del taller: primero el cubo, después el pico, y recién al final la espada. Quien empieza por la espada termina pidiendo prestado el agua.',
     'Raw ore melts in any furnace that can take coal. What comes out is an ingot: still soft, but obedient.\n\nWorkshop rule: first the bucket, then the pickaxe, and only at the end the sword. Whoever starts with the sword ends up borrowing water.')],
    [['minecraft:raw_iron', '+', 'minecraft:coal', '>', 'minecraft:furnace', '>', 'minecraft:iron_ingot'], ['minecraft:raw_copper', '+', 'minecraft:coal', '>', 'minecraft:furnace', '>', 'minecraft:copper_ingot']],
    ('La fundición: una carga de carbón alcanza para ocho lingotes.', 'Smelting: one load of coal is enough for eight ingots.'), ['minecraft:bucket', 'minecraft:iron_pickaxe', 'minecraft:shears', 'minecraft:iron_sword'])

tomo('metalurgia_2', '#8a6a1e', '#f0d890', ('Metalurgia II: oro, plata y acero', 'Metallurgy II: Gold, Silver and Steel'), ('Atribuido a los forjadores de Deiros', 'Attributed to the forgers of Deiros'), [
    ('El oro es vanidoso: brilla, se raya y se encanta mejor que ningún otro. La plata es fría y no le gusta a los muertos. El bronce es humilde y dura el doble de lo que promete.\n\nNinguno reemplaza al otro. El herrero que dice lo contrario tiene un solo metal para vender.',
     'Gold is vain: it shines, it scratches, and it takes enchantments better than any other. Silver is cold and the dead dislike it. Bronze is humble and lasts twice what it promises.\n\nNone replaces the others. The smith who says otherwise has only one metal to sell.'),
    ('El acero no sale de la tierra: se hace. Es hierro al que se le enseñó a tener memoria, con carbón y con paciencia.\n\nSe nota en el sonido. El hierro golpeado se queja; el acero golpeado canta. Si no canta, vuelve al fuego.',
     'Steel does not come out of the ground: it is made. It is iron that was taught to have a memory, with coal and with patience.\n\nYou can hear it. Struck iron complains; struck steel sings. If it does not sing, back into the fire it goes.')],
    [['minecraft:raw_gold', '>', 'minecraft:furnace', '>', 'minecraft:gold_ingot'], ['minecraft:iron_ingot', '+', 'minecraft:coal', '>', 'mekanism:ingot_steel']],
    ('El oro se funde; el acero se cría.', 'Gold is melted; steel is raised.'), ['minecraft:golden_pickaxe', 'mekanismtools:steel_sword', 'iceandfire:silver_sword', 'minecraft:golden_chestplate'])

tomo('metalurgia_3', '#2f6f7a', '#a8f0f0', ('Metalurgia III: piedras que cortan', 'Metallurgy III: Stones That Cut'), ('Taller de lapidarios de Luna', 'Lapidary workshop of Luna'), [
    ('Un diamante no se funde: se convence. Hay que montarlo en frío, con el filo mirando hacia afuera, y no golpear nunca sobre la veta.\n\nEl zafiro es más caprichoso y más noble. Guarda la magia que se le presta y la devuelve cuando hace falta.',
     'A diamond is not melted: it is persuaded. It must be mounted cold, with the edge facing outwards, and never struck along the grain.\n\nSapphire is more capricious and more noble. It keeps the magic you lend it and gives it back when needed.'),
    ('El dark metal es otra cosa. Aparece en el End, y los mineros juran que la veta se corre cuando nadie la mira.\n\nPide una mesa mejor que la de siempre: la de segundo nivel. En una mesa común los pedazos no encajan, y no es culpa del herrero.',
     'Dark metal is another matter. It is found in the End, and miners swear the vein moves when nobody is looking.\n\nIt asks for a better table than the usual one: the second-tier table. On a common table the pieces do not fit, and it is not the smith\'s fault.')],
    [['minecraft:diamond', '+', 'minecraft:stick', '>', 'minecraft:diamond_sword'], ['minecraft:crafting_table', '>', 'testamentodelacarne:tier2_crafting_table']],
    ('Las piedras duras piden herramienta dura.', 'Hard stones ask for hard tools.'), ['minecraft:diamond_pickaxe', 'testamentodelacarne:sapphire_sword', 'testamentodelacarne:dark_metal_axe', 'minecraft:diamond_chestplate'])

tomo('metalurgia_4', '#2a2430', '#c89af0', ('Metalurgia IV: los metales del final', 'Metallurgy IV: Metals of the End'), ('Sin firma. La última hoja está quemada', 'Unsigned. The last page is burnt'), [
    ('Netherite, black steel, arcane steel, escamas de dragón. No son metales: son pedazos de algo que alguna vez estuvo vivo, o que todavía lo está.\n\nSe trabajan de a poco y con testigos. Las piezas grandes se arman en la mesa de tercer nivel, de cinco por cinco, porque ninguna otra las sostiene.',
     'Netherite, black steel, arcane steel, dragon scales. They are not metals: they are pieces of something that was once alive, or still is.\n\nThey are worked slowly and with witnesses. Large pieces are assembled on the third-tier table, five by five, because no other can hold them.'),
    ('Hay una regla que se paga cara: la armadura elige al que la lleva, y no al revés. Una pechera de black steel sobre un cuerpo débil es un ataúd con buena terminación.\n\nAntes de forjar, pesar. Antes de pesar, preguntarse contra quién.',
     'There is a rule that is learned the hard way: the armour chooses its wearer, not the other way round. A black steel chestplate on a weak body is a well-finished coffin.\n\nBefore forging, weigh. Before weighing, ask against whom.')],
    [['minecraft:netherite_scrap', '+', 'minecraft:gold_ingot', '>', 'minecraft:netherite_ingot'], ['testamentodelacarne:tier2_crafting_table', '>', 'testamentodelacarne:tier3_crafting_table']],
    ('Cuatro pedazos y cuatro lingotes: ni uno menos.', 'Four scraps and four ingots: not one less.'), ['minecraft:netherite_ingot', 'testamentodelacarne:black_steel_katana', 'testamentodelacarne:arcane_sword', 'cataclysm:black_steel_sword'])

tomo('botanica_1', '#3f7a3a', '#d6f0b8', ('Botánica I: la huerta y la olla', 'Botany I: The Garden and the Pot'), ('Recetario de una abuela de Meidris', 'Recipe book of a grandmother of Meidris'), [
    ('Todo lo que crece sirve para algo; lo difícil es acordarse para qué. El trigo llena, la zanahoria aclara la vista y la remolacha mancha.\n\nLas hierbas se cortan a la mañana y se secan al humo, nunca al sol: el sol se come el sabor y también el remedio.',
     'Everything that grows is good for something; the hard part is remembering what. Wheat fills, carrots clear the sight, and beetroot stains.\n\nHerbs are cut in the morning and dried in smoke, never in the sun: the sun eats the flavour and the remedy too.'),
    ('Una planta sana tiene tres cosas: luz, agua cerca y alguien que le hable. Lo tercero no está probado, pero nadie se anima a dejar de hacerlo.\n\nLa comida caliente dura más en el cuerpo. La comida compartida, todavía más.',
     'A healthy plant has three things: light, water nearby and someone who talks to it. The third is not proven, but nobody dares to stop doing it.\n\nHot food lasts longer in the body. Shared food, longer still.')],
    [['minecraft:wheat_seeds', '>', 'minecraft:bone_meal', '>', 'minecraft:wheat', '>', 'minecraft:bread'], ['tcorigenes:plant_fiber', '>', 'minecraft:campfire', '>', 'tcorigenes:dried_herb', '>', 'tcorigenes:cigar']],
    ('De la semilla al pan, y de la fibra a la hierba seca.', 'From seed to bread, and from fibre to dried herb.'), ['tcorigenes:cigar', 'minecraft:golden_carrot', 'toughasnails:apple_juice', 'iceandfire:fire_stew'])

tomo('botanica_2', '#2f5a5a', '#c8e8a0', ('Botánica II: frascos y brebajes', 'Botany II: Flasks and Brews'), ('Copiado en el archivo de Nythros', 'Copied in the archive of Nythros'), [
    ('La diferencia entre un remedio y un veneno es la cuchara. Por eso el boticario mide dos veces y prueba una sola, y siempre en otro.\n\nLa base de casi todo es la verruga del Nether, hervida en agua hasta que deja de protestar. A esa base se le agrega la intención.',
     'The difference between a remedy and a poison is the spoon. That is why the apothecary measures twice and tastes once, and always on someone else.\n\nThe base of almost everything is nether wart, boiled in water until it stops protesting. To that base you add the intention.'),
    ('Azúcar para correr, melón brillante para sanar, ojo de araña para lo que no se cuenta. La pólvora hace que el frasco se pueda tirar; el polvo de piedra luminosa, que pegue más fuerte.\n\nLas vendas no son magia, y a veces salvan más.',
     'Sugar to run, glistering melon to heal, spider eye for what is not told. Gunpowder lets the flask be thrown; glowstone dust makes it hit harder.\n\nBandages are not magic, and sometimes they save more.')],
    [['minecraft:nether_wart', '+', 'minecraft:glass_bottle', '>', 'minecraft:brewing_stand', '>', 'minecraft:potion'], ['minecraft:blaze_powder', '>', 'minecraft:brewing_stand']],
    ('El soporte arde con polvo de blaze.', 'The stand burns blaze powder.'), ['minecraft:brewing_stand', 'minecraft:cauldron', 'valoria:alchemy_station_tier_1', 'minecraft:glistering_melon_slice'])

tomo('construccion', '#8a7a62', '#4a3a2a', ('Albañilería: muros que se quedan', 'Masonry: Walls That Stay'), ('Gremio de constructores de los reinos', 'Builders\' guild of the kingdoms'), [
    ('Un muro bien hecho no se nota. El que se nota es el que se va a caer.\n\nPrimero la plomada, después la piedra, y por último el adorno. Los reinos que lo hicieron al revés hoy son ruinas muy lindas.',
     'A well-made wall goes unnoticed. The one you notice is the one about to fall.\n\nFirst the plumb line, then the stone, and last the ornament. The kingdoms that did it the other way round are very pretty ruins today.'),
    ('El vidrio de color se logra con metal molido en la mezcla. El hierro oxidado da los tonos de otoño, el cobre los del mar.\n\nY una costumbre del gremio: en cada obra se deja una piedra distinta, para que los dioses sepan que la hizo alguien.',
     'Coloured glass is achieved with ground metal in the mix. Rusted iron gives the tones of autumn, copper those of the sea.\n\nAnd a custom of the guild: in every work one different stone is left, so that the gods know somebody made it.')],
    [['minecraft:stone', '>', 'minecraft:stonecutter', '>', 'minecraft:chiseled_stone_bricks'], ['minecraft:sand', '>', 'minecraft:furnace', '>', 'minecraft:glass']],
    ('El cortapiedras no desperdicia nada.', 'The stonecutter wastes nothing.'), ['minecraft:quartz_bricks', 'minecraft:end_rod', 'quark:framed_glass', 'minecraft:oak_hanging_sign'])

tomo('mecanica_1', '#8a2f2a', '#ffb0a0', ('Mecánica I: el polvo rojo', 'Mechanics I: The Red Dust'), ('Instructivo de un guardia de puertas', 'Manual of a gatekeeper'), [
    ('El polvo rojo no piensa: obedece. Lleva una orden de un lugar a otro hasta que se cansa, y se cansa a los quince pasos.\n\nPara que llegue más lejos hay que repetirla. Para que llegue más tarde, también.',
     'The red dust does not think: it obeys. It carries an order from one place to another until it tires, and it tires after fifteen steps.\n\nTo make it reach farther, the order must be repeated. To make it arrive later, too.'),
    ('Un pistón empuja, un dispensador escupe, una tolva traga. Con esos tres verbos se construyó cada trampa de este mundo.\n\nConsejo de la casa: dejar siempre una palanca del lado de adentro.',
     'A piston pushes, a dispenser spits, a hopper swallows. With those three verbs every trap in this world was built.\n\nHouse advice: always leave a lever on the inside.')],
    [['minecraft:lever', '>', 'minecraft:redstone', '>', 'minecraft:repeater', '>', 'minecraft:piston'], ['minecraft:chest', '>', 'minecraft:hopper', '>', 'minecraft:furnace']],
    ('Una orden, su camino y su resultado.', 'An order, its path and its result.'), ['minecraft:piston', 'minecraft:hopper', 'minecraft:repeater', 'minecraft:dispenser'])

tomo('mecanica_2', '#a0763a', '#fff0c0', ('Mecánica II: la rueda y el eje', 'Mechanics II: The Wheel and the Shaft'), ('Escuela de ingenieros, tercera edición', 'School of Engineers, third edition'), [
    ('Todo movimiento se puede prestar. Un río mueve una rueda, la rueda un eje, y el eje a mil bestias de madera que no comen.\n\nLa rueda grande mueve a la chica más rápido; la chica mueve a la grande con más fuerza. No hay más secreto que ese, y alcanzó para levantar ciudades.',
     'All motion can be lent. A river moves a wheel, the wheel a shaft, and the shaft a thousand wooden beasts that do not eat.\n\nThe large wheel drives the small one faster; the small one drives the large one with more strength. There is no other secret, and it was enough to raise cities.'),
    ('La aleación de andesita es la madre de todas las piezas: barata, terca y fácil de reemplazar. El latón viene después, para las máquinas que tienen que decidir.\n\nSi algo no gira, mirar el eje. Si el eje gira, mirar al ingeniero.',
     'Andesite alloy is the mother of all parts: cheap, stubborn and easy to replace. Brass comes later, for the machines that must decide.\n\nIf something does not turn, check the shaft. If the shaft turns, check the engineer.')],
    [['create:water_wheel', '>', 'create:shaft', '>', 'create:cogwheel', '>', 'create:millstone'], ['minecraft:andesite', '+', 'minecraft:iron_nugget', '>', 'create:andesite_alloy']],
    ('Del río a la harina.', 'From the river to the flour.'), ['create:andesite_alloy', 'create:cogwheel', 'create:water_wheel', 'create:mechanical_press'])

tomo('ferrocarril', '#4a4a52', '#f0c060', ('Rieles y carruajes', 'Rails and Carriages'), ('Compañía de caminos de hierro', 'Iron Roads Company'), [
    ('El mundo es ancho y las piernas son dos. El riel resuelve la primera parte; la segunda no tiene arreglo.\n\nLa vía se tiende derecha y de a tramos, dejando lugar para que el metal respire. En verano crece; en invierno se arrepiente.',
     'The world is wide and legs are only two. The rail solves the first part; the second has no remedy.\n\nTrack is laid straight and in sections, leaving room for the metal to breathe. In summer it grows; in winter it regrets it.'),
    ('Una caldera es una olla enojada. Agua, fuego y una válvula: sin la válvula, es una bomba con chimenea.\n\nCada compañía pinta sus chapas de un color. Quien sepa armar una sabe armarlas todas.',
     'A boiler is an angry pot. Water, fire and a valve: without the valve, it is a bomb with a chimney.\n\nEach company paints its plates a different colour. Whoever knows how to build one knows how to build them all.')],
    [['minecraft:iron_ingot', '+', 'minecraft:stick', '>', 'minecraft:rail', '>', 'minecraft:minecart'], ['minecraft:coal', '+', 'minecraft:water_bucket', '>', 'create:steam_engine']],
    ('Vapor: agua con apuro.', 'Steam: water in a hurry.'), ['minecraft:rail', 'minecraft:minecart', 'minecraft:powered_rail', 'stagecoach:oak_stagecoach'])

tomo('ingenieria', '#3a5a7a', '#b0f0d0', ('Ingeniería: calor y corriente', 'Engineering: Heat and Current'), ('Hallado en una fábrica vacía del Synthetic Wasteland', 'Found in an empty factory of the Synthetic Wasteland'), [
    ('La primera humanidad no rezaba para tener luz: la fabricaba. De esa gente quedan las máquinas, y las máquinas no cuentan qué pasó.\n\nToda planta empieza igual: un infusor metalúrgico, una fuente de energía y mucho cable.',
     'The first humanity did not pray for light: it manufactured it. Of those people only the machines remain, and the machines do not tell what happened.\n\nEvery plant starts the same way: a metallurgic infuser, a source of energy and a lot of cable.'),
    ('El circuito es el alma; la carcasa de acero, el cuerpo. Se mejora de a un escalón: básico, avanzado, élite, definitivo. Saltearse uno se paga con humo.\n\nAl margen, con otra letra: «No le pidan perfección. Él también la pedía».',
     'The circuit is the soul; the steel casing, the body. You improve one step at a time: basic, advanced, elite, ultimate. Skipping one is paid for in smoke.\n\nIn the margin, in another hand: "Do not ask it for perfection. He asked for it too."')],
    [['minecraft:redstone', '>', 'mekanism:metallurgic_infuser', '>', 'mekanism:alloy_infused', '>', 'mekanism:basic_control_circuit'], ['mekanismgenerators:heat_generator', '>', 'mekanism:basic_universal_cable', '>', 'mekanism:steel_casing']],
    ('Energía, cable, máquina.', 'Energy, cable, machine.'), ['mekanism:metallurgic_infuser', 'mekanism:steel_casing', 'mekanismgenerators:heat_generator', 'mekanism:basic_universal_cable'])

tomo('viajero', '#6a5a34', '#f0e0b0', ('Manual del viajero', 'The Traveller\'s Manual'), ('Muchas manos, muchos caminos', 'Many hands, many roads'), [
    ('Se vuelve con lo que entra en la mochila. Por eso la mochila se hace primero, y se le van cosiendo bolsillos con los años.\n\nEl agua pesa, pero la sed pesa más. Una cantimplora de cuero alcanza para un día; una de metal, para volver.',
     'You come back with what fits in the backpack. That is why the backpack is made first, and pockets are sewn onto it over the years.\n\nWater is heavy, but thirst is heavier. A leather canteen is enough for one day; a metal one, enough to return.'),
    ('Las piedras de paso recuerdan a quien las toca. Dos piedras que se conocen no tienen distancia entre ellas.\n\nLa brújula dice dónde está el norte. Dónde está la casa lo dice otra cosa, y no se fabrica.',
     'Waystones remember whoever touches them. Two stones that know each other have no distance between them.\n\nThe compass tells where north is. Where home is, something else tells you, and it cannot be crafted.')],
    [['minecraft:iron_ingot', '+', 'minecraft:redstone', '>', 'minecraft:compass', '>', 'minecraft:map'], ['sophisticatedbackpacks:backpack', '>', 'sophisticatedbackpacks:iron_backpack', '>', 'sophisticatedbackpacks:gold_backpack']],
    ('Cada bolsillo nuevo es un viaje más largo.', 'Every new pocket is a longer journey.'), ['minecraft:compass', 'waystones:waystone', 'sophisticatedbackpacks:iron_backpack', 'minecraft:spyglass'])

tomo('arcana_1', '#4a3a8a', '#e0d0ff', ('Arcana I: las primeras letras', 'Arcana I: First Letters'), ('Cartilla para aprendices', 'Primer for apprentices'), [
    ('Un hechizo es una frase dicha con exactitud. La tinta importa, el papel importa, y el silencio de antes importa más que los dos.\n\nEl encantamiento se paga con experiencia: lo que uno vivió pasa a vivir en el metal.',
     'A spell is a sentence spoken with precision. The ink matters, the paper matters, and the silence before it matters more than both.\n\nEnchantment is paid for with experience: what one has lived goes to live in the metal.'),
    ('Rodear la mesa de libros no es decoración. La mesa los lee. Quince estantes alcanzan para que diga cosas que valga la pena escuchar.\n\nNo se copian runas de memoria. Nunca. La lista de los que lo intentaron está al final, y es larga.',
     'Surrounding the table with books is not decoration. The table reads them. Fifteen shelves are enough for it to say things worth hearing.\n\nRunes are not copied from memory. Ever. The list of those who tried is at the end, and it is long.')],
    [['minecraft:bookshelf', '>', 'minecraft:enchanting_table', '>', 'minecraft:enchanted_book'], ['minecraft:lapis_lazuli', '+', 'minecraft:experience_bottle', '>', 'minecraft:enchanting_table']],
    ('La mesa lee; el lapislázuli escribe.', 'The table reads; lapis lazuli writes.'), ['minecraft:enchanting_table', 'ars_nouveau:novice_spell_book', 'irons_spellbooks:scroll_forge', 'minecraft:ender_chest'])

tomo('arcana_2', '#5a1a2a', '#f0a0a0', ('Arcana II: círculos y sangre', 'Arcana II: Circles and Blood'), ('Prohibido por orden de Páter', 'Forbidden by order of Pater'), [
    ('Lo que en el primer tomo se paga con experiencia, en este se paga con sangre. Conviene que sea la propia: la ajena trae a los parientes.\n\nLas runas se graban con el nombre de lo que piden. Una runa de fuego no calienta: tiene hambre.',
     'What is paid for with experience in the first volume is paid for with blood in this one. Better that it be your own: somebody else\'s brings relatives.\n\nRunes are engraved with the name of what they ask for. A fire rune does not warm: it hungers.'),
    ('Las túnicas de los altos magos se cosen alrededor de una ya gastada, con la runa arriba y el metal en las esquinas. El centro tiene que haber visto algo.\n\nQuien llegó hasta acá ya sabe que este libro también lo lee a uno.',
     'The robes of the high mages are sewn around one already worn, with the rune above and the metal in the corners. The centre must have seen something.\n\nWhoever got this far already knows that this book reads you too.')],
    [['irons_spellbooks:blank_rune', '+', 'minecraft:blaze_rod', '>', 'irons_spellbooks:fire_rune'], ['bloodmagic:altar', '>', 'bloodmagic:blankslate', '>', 'bloodmagic:blankrune']],
    ('Una runa vacía es una boca abierta.', 'A blank rune is an open mouth.'), ['irons_spellbooks:arcane_anvil', 'irons_spellbooks:archevoker_chestplate', 'bloodmagic:altar', 'irons_spellbooks:netherite_mage_chestplate'])

tomo('caza', '#6a3a20', '#f0d0a0', ('Tratado de caza mayor', 'Treatise on Big Game'), ('Dictado por alguien con una sola mano', 'Dictated by someone with one hand'), [
    ('De la presa se usa todo. La escama es armadura, el hueso es mango, el cuerno es aviso para los demás.\n\nUn dragón dormido vale más que uno despierto, y uno despierto vale más que el cazador. Hacer la cuenta antes de entrar a la cueva.',
     'Every part of the prey is used. The scale is armour, the bone is a handle, the horn is a warning to others.\n\nA sleeping dragon is worth more than one awake, and one awake is worth more than the hunter. Do the sum before entering the cave.'),
    ('Las escamas se cosen con el color hacia afuera. No es vanidad: el que la ve sabe que ya se mató a uno.\n\nCada bestia tiene un momento en que se cansa. Todo este oficio consiste en seguir vivo hasta ese momento.',
     'Scales are sewn with the colour facing out. It is not vanity: whoever sees it knows one was already killed.\n\nEvery beast has a moment when it tires. This whole trade consists of still being alive when that moment comes.')],
    [['iceandfire:dragonscales_red', '>', 'testamentodelacarne:tier3_crafting_table', '>', 'iceandfire:armor_red_chestplate'], ['iceandfire:dragonbone', '+', 'iceandfire:witherbone', '>', 'iceandfire:dragonbone_sword']],
    ('De la bestia a la espalda.', 'From the beast to your back.'), ['iceandfire:armor_red_chestplate', 'iceandfire:dragon_flute', 'alexsmobs:roadrunner_boots', 'cataclysm:black_steel_targe'])

tomo('carne', '#7a2a30', '#f0c0b0', ('De la carne y el hueso', 'Of Flesh and Bone'), ('Las tapas están tibias', 'The covers are warm'), [
    ('Hay materiales que siguen vivos después de cortados. Crecen de noche, muy poco, para el lado de la puerta.\n\nSe trabajan con herramienta fría y sin guantes: el guante aprende.',
     'There are materials that stay alive after being cut. They grow at night, very little, towards the door.\n\nThey are worked with cold tools and without gloves: the glove learns.'),
    ('Con hueso se levantan paredes, con tendón se atan vigas y con dientes se hace casi cualquier filo. No es crueldad: es lo que había.\n\nLos muebles hechos así conviene saludarlos. No contestan, pero se nota cuando se ofenden.',
     'With bone you raise walls, with sinew you tie beams, and with teeth you make almost any edge. It is not cruelty: it is what there was.\n\nFurniture made this way should be greeted. It does not answer, but you can tell when it takes offence.')],
    [['macabre:blood_clot', '>', 'minecraft:crafting_table', '>', 'macabre:blood_clot_shovel'], ['macabre:dried_stick', '+', 'macabre:teeth', '>', 'macabre:teething_pickaxe']],
    ('Lo blando sostiene lo filoso.', 'The soft holds the sharp.'), ['macabre:teething_pickaxe', 'macabre:toothy_chest', 'macabre:marrow_wings', 'sculkhorde:infestation_ward_block'])

tomo('abismo', '#1a3a5a', '#90d0f0', ('Lo que hay abajo', 'What Lies Below'), ('Bitácora encontrada en el Tidal Ossuary', 'Logbook found in the Tidal Ossuary'), [
    ('Abajo de las cuevas hay otras cuevas, y cada una se cree el mundo entero. Una es de azúcar, otra tiene sol propio, otra brilla de un verde que enferma.\n\nTraje de protección para la verde. Hambre, para la de azúcar. Suerte, para las demás.',
     'Beneath the caves there are other caves, and each believes itself the whole world. One is made of sugar, another has its own sun, another glows with a green that sickens.\n\nA protective suit for the green one. Hunger for the sugar one. Luck for the rest.'),
    ('El imán atrae lo que el hierro olvida. Con galena y paciencia se levantan casas que flotan un palmo sobre el piso.\n\nÚltima entrada: «La presión no baja. Las caras del fondo se parecen a nosotros. Seguimos bajando».',
     'The magnet draws what iron forgets. With galena and patience you can raise houses that float a hand above the floor.\n\nLast entry: "The pressure does not drop. The faces at the bottom look like us. We keep going down."')],
    [['minecraft:map', '>', 'alexscaves:cave_tablet', '>', 'alexscaves:cave_codex'], ['alexscaves:raw_scarlet_neodymium', '>', 'minecraft:furnace', '>', 'alexscaves:scarlet_neodymium_ingot']],
    ('Primero el mapa, después el miedo.', 'First the map, then the fear.'), ['alexscaves:hazmat_mask', 'alexscaves:primordial_helmet', 'alexscaves:raygun', 'seadwellers:depth_sword'])

tomo('celestial', '#c8b878', '#fffbe0', ('Lo que cayó del cielo', 'What Fell from the Sky'), ('Himnario sin música', 'Hymnal without music'), [
    ('El Aether es el cielo de los que no llegaron al cielo. Sus piedras pesan menos de lo que deberían, y sus maderas se acuerdan del viento.\n\nEl zanite se endurece con el uso. La gravitite cae para arriba. Ninguna de las dos se deja llevar en un bolsillo con agujeros.',
     'The Aether is the heaven of those who did not reach heaven. Its stones weigh less than they should, and its woods remember the wind.\n\nZanite hardens with use. Gravitite falls upwards. Neither lets itself be carried in a pocket with holes.'),
    ('La mesa celestial no acepta manos apuradas. Lo que se arma en ella no se rompe nunca, y eso es una responsabilidad.\n\nAl pie: «Quien vista lo divino, que recuerde que antes lo vistió alguien que cayó».',
     'The celestial table does not accept hurried hands. What is assembled on it never breaks, and that is a responsibility.\n\nAt the foot: "Whoever wears the divine, remember that it was first worn by someone who fell."')],
    [['aether:zanite_gemstone', '+', 'aether:skyroot_stick', '>', 'aether:zanite_sword'], ['aether:gravitite_ore', '>', 'aether:altar', '>', 'aether:enchanted_gravitite']],
    ('El altar cobra en ambrosium.', 'The altar charges in ambrosium.'), ['aether:altar', 'aether:zanite_sword', 'holyhell:holy_shield', 'aether:gravitite_chestplate'])

LEVEL = dict(metalurgia_1=0, botanica_1=0, construccion=0, mecanica_1=0, viajero=0, metalurgia_2=1, botanica_2=1, mecanica_2=1, ferrocarril=1, arcana_1=1, caza=1, carne=1, metalurgia_3=2, ingenieria=2, abismo=2, celestial=2, arcana_2=2, metalurgia_4=3)


# ---------------------------------------------------------------- dibujos

def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, k):
    return tuple(int(x + (y - x) * k) for x, y in zip(a, b))


def emblem(d, i, c, dark, s=1):
    """El dibujo de la tapa, en una caja de 16x16 por s."""
    L = lambda pts, w=1, f=c: d.line([(x * s, y * s) for x, y in pts], fill=f, width=max(1, int(w * s)))
    P = lambda pts, f=c, o=dark: d.polygon([(x * s, y * s) for x, y in pts], fill=f, outline=o)
    E = lambda x0, y0, x1, y1, f=c, o=dark: d.ellipse([x0 * s, y0 * s, x1 * s, y1 * s], fill=f, outline=o)
    R = lambda x0, y0, x1, y1, f=c, o=dark: d.rectangle([x0 * s, y0 * s, x1 * s, y1 * s], fill=f, outline=o)
    soft = mix(c, dark, 0.45)
    if i == 'metalurgia_1':        # yunque
        P([(2, 5), (13, 5), (13, 7.5), (10, 8.5), (9.5, 10.5), (12, 12.5), (12, 14), (4, 14), (4, 12.5), (6.5, 10.5), (6, 8.5), (2, 6.5)]); L([(6, 3), (11, 1)], 1.2, soft); R(9.5, 0.2, 12.5, 2.6, soft)
    elif i == 'metalurgia_2':      # lingotes apilados
        for x, y in ((1.5, 9.5), (8, 9.5), (4.8, 4.5)): P([(x + 1.2, y), (x + 5.2, y), (x + 6.4, y + 4), (x, y + 4)]); L([(x + 1.6, y + 1.2), (x + 4.6, y + 1.2)], 0.5, soft)
    elif i == 'metalurgia_3':      # gema tallada
        P([(4, 2), (12, 2), (15, 6), (8, 15), (1, 6)]); L([(1, 6), (15, 6)], 0.5, dark); L([(4, 2), (6, 6), (8, 15), (10, 6), (12, 2)], 0.5, dark); L([(6, 6), (8, 2), (10, 6)], 0.5, soft)
    elif i == 'metalurgia_4':      # espada sobre una corona partida
        P([(7, 0), (9, 0), (9.4, 10), (6.6, 10)]); R(4, 10, 12, 11.4, soft); R(7.2, 11.4, 8.8, 15.4); P([(1, 9), (2, 4), (4, 7), (5.4, 4.6), (5.4, 9)], soft); P([(15, 9), (14, 4), (12, 7), (10.6, 4.6), (10.6, 9)], soft)
    elif i == 'botanica_1':        # espiga
        L([(8, 15.5), (8, 3)], 0.8)
        for k in range(5):
            y = 3 + k * 2.2
            for q in (-1, 1): P([(8, y + 1.6), (8 + q * 3.6, y - 0.6), (8 + q * 1.4, y + 2.4)])
        E(7, 0.6, 9, 3.4)
    elif i == 'botanica_2':        # frasco
        R(6.4, 1, 9.6, 5, soft); R(5.6, 0.2, 10.4, 1.6); E(2.5, 4.6, 13.5, 15.4); d.chord([3.4 * s, 5.4 * s, 12.6 * s, 14.6 * s], 10, 170, fill=soft); [E(x, y, x + 1.6, y + 1.6, c) for x, y in ((6, 11.4), (9, 10.6), (7.8, 13))]
    elif i == 'construccion':      # arco de piedra
        P([(1, 15), (1, 6), (4, 2), (8, 0.6), (12, 2), (15, 6), (15, 15), (11, 15), (11, 8), (8, 5.4), (5, 8), (5, 15)]); [L(q, 0.5, dark) for q in (((1, 9), (5, 9)), ((11, 9), (15, 9)), ((1, 12), (5, 12)), ((11, 12), (15, 12)), ((8, 0.6), (8, 5.4)), ((3, 3.4), (5.6, 7)), ((13, 3.4), (10.4, 7)))]
    elif i == 'mecanica_1':        # palanca con chispa
        R(3, 11, 13, 14.6, soft); L([(8, 11.4), (11.4, 3.4)], 1.4); E(10, 1, 13.4, 4.4); [L(q, 0.6) for q in (((2, 4), (5, 6)), ((3.4, 1.4), (5.6, 4)), ((1.4, 8), (4.6, 8.4)))]
    elif i == 'mecanica_2':        # engranaje
        for k in range(8): a = k * math.pi / 4; L([(8 + 4 * math.cos(a), 8 + 4 * math.sin(a)), (8 + 7.4 * math.cos(a), 8 + 7.4 * math.sin(a))], 2.4)
        E(2.8, 2.8, 13.2, 13.2); E(5.8, 5.8, 10.2, 10.2, dark); E(7, 7, 9, 9, soft)
    elif i == 'ferrocarril':       # locomotora de frente
        P([(3, 3), (13, 3), (14, 11), (2, 11)]); E(4.6, 3.6, 11.4, 10.4, soft); E(6.8, 5.8, 9.2, 8.2); R(6.6, 0.2, 9.4, 3); P([(2, 11), (14, 11), (12, 15), (4, 15)], soft); [L([(x, 11.4), (x * 0.7 + 2.4, 15)], 0.5, dark) for x in (5, 7, 9, 11)]
    elif i == 'ingenieria':        # rayo dentro de un circuito
        R(2.5, 2.5, 13.5, 13.5, soft); [L(q, 0.8) for x in (5, 8, 11) for q in (((x, 0), (x, 2.5)), ((x, 13.5), (x, 16)), ((0, x), (2.5, x)), ((13.5, x), (16, x)))]; P([(9, 3.4), (4.8, 9), (7.6, 9), (6.6, 12.8), (11.2, 7), (8.4, 7)])
    elif i == 'viajero':           # rosa de los vientos
        E(1, 1, 15, 15, soft); P([(8, 1.4), (9.8, 8), (8, 14.6), (6.2, 8)]); P([(1.4, 8), (8, 6.4), (14.6, 8), (8, 9.6)]); E(7, 7, 9, 9, dark)
    elif i == 'arcana_1':          # ojo en un triangulo
        P([(8, 1), (15.4, 14.4), (0.6, 14.4)], soft); P([(3.8, 10), (8, 6.8), (12.2, 10), (8, 13)]); E(6.6, 8.2, 9.4, 11.4, dark); [L(q, 0.5) for q in (((8, 1), (8, 5.4)),)]
    elif i == 'arcana_2':          # circulo con gota
        E(0.8, 0.8, 15.2, 15.2, None, c); E(2.4, 2.4, 13.6, 13.6, None, soft); [L([(8 + 7 * math.sin(k * 2 * math.pi / 5 * 2), 8 - 7 * math.cos(k * 2 * math.pi / 5 * 2)), (8 + 7 * math.sin((k + 1) * 2 * math.pi / 5 * 2), 8 - 7 * math.cos((k + 1) * 2 * math.pi / 5 * 2))], 0.5, soft) for k in range(5)]; P([(8, 4), (10.4, 8.6), (9.6, 11), (6.4, 11), (5.6, 8.6)])
    elif i == 'caza':              # craneo con cuernos
        P([(4.6, 5), (11.4, 5), (11, 10), (9.4, 15), (6.6, 15), (5, 10)]); P([(4.6, 5.6), (1, 4), (0.4, 0.4), (3, 2.4), (6, 4.6)]); P([(11.4, 5.6), (15, 4), (15.6, 0.4), (13, 2.4), (10, 4.6)]); E(5.4, 7, 7.4, 9.4, dark); E(8.6, 7, 10.6, 9.4, dark); L([(7.4, 13), (7.4, 14.6)], 0.4, dark); L([(8.6, 13), (8.6, 14.6)], 0.4, dark)
    elif i == 'carne':             # mano de hueso
        for k in range(5): x = 3.2 + k * 2.4; L([(8 + (x - 8) * 0.4, 11), (x, 6 - (2 - abs(k - 2)) * 1.1), (x, 2.4 - (2 - abs(k - 2)) * 0.9)], 1.2); E(x - 0.9, 5 - (2 - abs(k - 2)), x + 0.9, 6.6 - (2 - abs(k - 2)))
        P([(5, 10), (11, 10), (10, 13.4), (6, 13.4)]); R(6.6, 13.4, 9.4, 15.8)
    elif i == 'abismo':            # ojo que mira desde una grieta
        P([(8, 0), (10, 4), (15.6, 8), (10, 12), (8, 16), (6, 12), (0.4, 8), (6, 4)], soft); E(3.6, 4.6, 12.4, 11.4); E(6, 6, 10, 10, soft); L([(8, 5.8), (8, 10.2)], 1, dark)
    elif i == 'celestial':         # sol con alas
        E(5, 4, 11, 10); [P([(5 if q < 0 else 11, 5 + k * 1.6), (8 + q * (7.8 - k), 2.6 + k * 2.4), (8 + q * (6.4 - k), 5.6 + k * 2)], soft if k % 2 else c) for q in (-1, 1) for k in range(3)]; L([(8, 10.4), (8, 15.6)], 0.8); L([(5.6, 12.6), (10.4, 12.6)], 0.8); [L([(8 + 3.6 * math.cos(a), 7 + 3.6 * math.sin(a)), (8 + 5 * math.cos(a), 7 + 5 * math.sin(a))], 0.4) for a in (-2.2, -1.57, -0.94)]


def lay(image, corners, size):
    """Acuesta un dibujo cuadrado sobre las cuatro esquinas dadas (arriba-izquierda, arriba-derecha, abajo-derecha, abajo-izquierda)."""
    w, h = image.size; rows = []; want = []
    for (x, y), (u, v) in zip(corners, ((0, 0), (w, 0), (w, h), (0, h))):
        rows += [[x, y, 1, 0, 0, 0, -u * x, -u * y], [0, 0, 0, x, y, 1, -v * x, -v * y]]; want += [u, v]
    return image.transform((size, size), Image.PERSPECTIVE, np.linalg.solve(np.array(rows, float), np.array(want, float)), Image.BICUBIC)


def icon(i, t):
    """El libro del inventario, acostado en diagonal como los de vanilla: la tapa con el dibujo grabado."""
    c, k = rgb(t['cover']), mix(rgb(t['cover']), (12, 8, 10), 0.6); face = Image.new('RGBA', (96, 96), c); d = ImageDraw.Draw(face)
    d.rectangle([0, 0, 95, 95], outline=mix(c, (255, 255, 255), 0.18), width=4); d.rectangle([0, 0, 13, 95], fill=mix(c, (0, 0, 0), 0.3)); [d.rectangle([0, y, 13, y + 6], fill=mix(c, rgb(t['ink']), 0.5)) for y in (14, 74)]
    e = Image.new('RGBA', (64, 64)); emblem(ImageDraw.Draw(e), i, rgb(t['ink']), k, 4); face.alpha_composite(e, (24, 17))
    # las mismas esquinas que el libro de vanilla: el lado largo sube hacia la derecha, el lomo queda atras y las hojas se ven en los dos cantos de adelante
    left, top, right, low, deep = (5, 56), (78, 7), (123, 46), (46, 100), 15; down = lambda p: (p[0], p[1] + deep)
    big = Image.new('RGBA', (128, 128)); d = ImageDraw.Draw(big); d.polygon([left, low, down(low), down(left)], fill=(232, 222, 196)); d.polygon([low, right, down(right), down(low)], fill=(200, 186, 156))
    for n in (5, 10):
        d.line([(left[0], left[1] + n), (low[0], low[1] + n)], fill=(196, 182, 150), width=2); d.line([(low[0], low[1] + n), (right[0], right[1] + n)], fill=(164, 148, 120), width=2)
    d.line([down(left), down(low), down(right)], fill=k, width=6); d.line([left, down(left)], fill=k, width=5); d.line([right, down(right)], fill=k, width=2)
    big.alpha_composite(lay(face, (top, right, low, left), 128)); d.polygon([left, top, right, low], outline=k, width=3); return big.resize((32, 32), Image.LANCZOS)


def engraving(i, t):
    """La lamina de la portada: el mismo dibujo en grande, rayado como un grabado en sepia."""
    W = 96; S = 4; e = Image.new('RGBA', (W * S, W * S)); emblem(ImageDraw.Draw(e), i, (236, 222, 188), (58, 38, 24), W * S / 16 * 0.8)
    art = Image.new('RGBA', (W * S, W * S)); art.alpha_composite(e, (int(W * S * 0.1), int(W * S * 0.1))); art = art.resize((W, W), Image.LANCZOS); out = Image.new('RGBA', (W, W)); p, q = art.load(), out.load(); r = random.Random(i)
    for y in range(W):
        for x in range(W):
            u, v = (x - 47.5) / 47.5, (y - 47.5) / 47.5; edge = max(abs(u), abs(v)); a = p[x, y]; base = (222, 204, 164)
            if edge > 0.985 or 0.93 < edge < 0.955: q[x, y] = (92, 62, 38, 255); continue
            lum = (a[0] * .3 + a[1] * .6 + a[2] * .1) / 255 if a[3] > 90 else 1.0
            hatch = (x + y) % 4 == 0 and lum < 0.92 - 0.2 * ((x * 7 + y * 3) % 5 == 0) or (x - y) % 4 == 0 and lum < 0.62 or lum < 0.34
            sky = a[3] <= 90 and (y % 5 == 0) and math.hypot(u, v) > 0.72 + 0.1 * r.random()
            c = (74, 48, 30) if a[3] > 90 and hatch else (232, 216, 178) if a[3] > 90 else (176, 150, 108) if sky else base
            q[x, y] = tuple(max(0, min(255, int(z + r.randint(-5, 5)))) for z in c) + (255,)
    return out


def main():
    data = json.load(open(SABERES, encoding='utf8')); texts = {}
    os.makedirs(A + '/textures/gui/tomo', exist_ok=True); os.makedirs(A + '/models/item', exist_ok=True)
    for i, t in T.items():
        d = data.setdefault(i, {'objetos': []}); d['nivel'] = LEVEL[i]; d['textos'] = len(t['pages']); d['esquema'] = t['rows']; d['recetas'] = t['show']
        name = f'item.tcorigenes.tomo_{i}'; k = f'pa.tomo.{i}'
        texts[name] = t['title']; texts[k + '.autor'] = t['by']; texts[k + '.pie'] = t['caption']
        for n, page in enumerate(t['pages']): texts[f'{k}.{n}'] = page
        icon(i, t).save(f'{A}/textures/item/tomo_{i}.png'); engraving(i, t).save(f'{A}/textures/gui/tomo/{i}.png')
        json.dump({'parent': 'item/generated', 'textures': {'layer0': f'tcorigenes:item/tomo_{i}'}}, open(f'{A}/models/item/tomo_{i}.json', 'w', newline='\n'), indent=2)
    json.dump(data, open(SABERES, 'w', encoding='utf8', newline='\n'), ensure_ascii=False, indent=0)
    for f in os.listdir(A + '/lang'):
        p = f'{A}/lang/{f}'; raw = open(p, encoding='utf8', newline='').read(); nl = '\r\n' if '\r\n' in raw else '\n'; o = json.loads(raw); o.update({k: v[1 if f == 'en_us.json' else 0] for k, v in texts.items()})
        open(p, 'w', encoding='utf8', newline='').write((json.dumps(o, indent=2, ensure_ascii=False) + '\n').replace('\n', nl))
    print(len(T), 'tomos,', sum(len(data[i]['objetos']) for i in T), 'objetos,', len(texts), 'textos')


if __name__ == '__main__':
    main()
