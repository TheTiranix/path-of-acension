"""Lo que conversan los habitantes. Lo usa gen_npc_lines.py, que lo pasa a los idiomas y a data/tcorigenes/charlas.json.

Cada texto es (ingles, español); {tu|vos}: forma con tuteo | con voseo. Sin genero para el jugador, que puede ser cualquiera.
quien: un caracter, un reino, un oficio (vecino, guardia, arquero, medico, constructor), una raza (human, angel, elf, demon, giant), un momento
(noche, lluvia, roto = le rompieron algo a la ciudad) o 'todos'.
"""

# id, quien, lo que dice, y tres respuestas: (efecto en el vinculo, lo que dice el jugador, lo que le contestan)
TOPICS = [
    # ---------------------------------------------------------------- caracter
    ('pan', 'amable', ('I baked too much bread again. I always do. Do you ever make more than you need, just in case someone shows up?',
                       'Otra vez horneé pan de más. Siempre me pasa. ¿{Tú|Vos} también {haces|hacés} de sobra, por si aparece alguien?'), [
        (4, ('Always. A shared table tastes better.', 'Siempre. La mesa compartida sabe mejor.'), ('I knew it. You have the face of someone who sets one more plate.', 'Lo sabía. {Tienes|Tenés} cara de poner un plato de más.')),
        (2, ('Out here I barely have enough for myself.', 'Allá afuera apenas me alcanza para mí.'), ('Then next time you pass by hungry, knock on my door.', 'Entonces, la próxima que pases con hambre, {golpea|golpeá} mi puerta.')),
        (-3, ('Whoever is hungry should work.', 'El que tiene hambre, que trabaje.'), ('Hunger does not ask who worked. I hope you never find out.', 'El hambre no pregunta quién trabajó. Ojalá nunca lo {descubras|descubras}.')),
    ]),
    ('gatos', 'amable', ('A cat had kittens under my bed. Six of them. The guards say I must throw them out.',
                         'Una gata tuvo cría abajo de mi cama. Seis. Los guardias dicen que los saque a la calle.'), [
        (4, ('Hide them. I saw nothing.', '{Escóndelos|Escondelos}. Yo no vi nada.'), ('Ha! One of them already has your name, then.', '¡Ja! Entonces uno ya lleva tu nombre.')),
        (3, ('Find them homes, one by one.', '{Búscales|Buscales} casa, de a uno.'), ('You are right. I will start with the neighbor who says he hates cats.', '{Tienes|Tenés} razón. Voy a empezar por el vecino que dice que odia a los gatos.')),
        (-3, ('The guards are right.', 'Los guardias tienen razón.'), ('Oh. I thought you would understand.', 'Ah. Pensé que ibas a entender.')),
    ]),
    ('goteras', 'grunon', ('The roof leaks, the neighbor sings and bread costs double. And you, what bad news do you bring?',
                           'Gotea el techo, el vecino canta y el pan sale el doble. ¿Y {tú|vos} qué mala noticia {traes|traés}?'), [
        (4, ('None. I came to complain too.', 'Ninguna. Yo también vengo a quejarme.'), ('Finally, someone with common sense. Sit down.', 'Por fin alguien con sentido común. {Siéntate|Sentate}.')),
        (-2, ('Cheer up! It is a beautiful day.', '¡Arriba ese ánimo! Es un día hermoso.'), ('It was, until you said that.', 'Lo era, hasta que dijiste eso.')),
        (2, ('Want me to talk to the neighbor?', '¿{Quieres|Querés} que hable con el vecino?'), ('No. If he stops singing, what do I complain about?', 'No. Si deja de cantar, ¿de qué me quejo?')),
    ]),
    ('juventud', 'grunon', ('In my day people came to this square to work. Now they come to stand around and look at the clouds.',
                            'En mi época a esta plaza se venía a trabajar. Ahora vienen a pararse y mirar las nubes.'), [
        (3, ('The clouds do not get mined by themselves.', 'Las nubes no se pican solas.'), ('Hmph. That was almost funny. Do not get used to it.', 'Hm. Casi tuvo gracia. No te {acostumbres|acostumbres}.')),
        (3, ('You are right. Nobody lasts a full day anymore.', '{Tienes|Tenés} razón. Ya nadie aguanta una jornada entera.'), ('That is what I say. That is exactly what I say!', 'Eso digo yo. ¡Eso mismo digo yo!')),
        (-3, ('Your day is over, old timer.', 'Tu época ya pasó.'), ('And yours has not even started. Out of my sight.', 'Y la tuya ni empezó. {Sal|Salí} de mi vista.')),
    ]),
    ('ruidos', 'timido', ('Last night... I heard steps on the roof. I did not dare to look. Do you think I imagined it?',
                          'Anoche... escuché pasos en el techo. No me animé a mirar. ¿{Crees|Creés} que me lo imaginé?'), [
        (4, ('No. If you want, I will take a look.', 'No. Si {quieres|querés}, me fijo yo.'), ('Would you do that? I... thank you. Nobody takes me seriously.', '¿Harías eso? Yo... gracias. Nadie me toma en serio.')),
        (2, ('It was surely a cat.', 'Seguro fue un gato.'), ('A cat. Yes. A cat with boots, maybe.', 'Un gato. Sí. Un gato con botas, puede ser.')),
        (-4, ('Maybe it is still up there.', 'A lo mejor sigue ahí arriba.'), ('Why would you say that? Now I will not sleep.', '¿Por qué me {dices|decís} eso? Ahora no voy a dormir.')),
    ]),
    ('versos', 'timido', ('I... write verses. Nobody knows. I do not know why I am telling you.',
                          'Yo... escribo versos. No lo sabe nadie. No sé por qué te lo cuento.'), [
        (5, ('Would you read me one?', '¿Me {lees|leés} uno?'), ('"The gods fell and the bread was still warm." That one is mine. Do not laugh.', '«Cayeron los dioses y el pan seguía tibio.» Ese es mío. No te {rías|rías}.')),
        (3, ('Your secret is safe with me.', 'Tu secreto está a salvo {conmigo|conmigo}.'), ('I know. You have the face of someone who keeps things.', 'Lo sé. {Tienes|Tenés} cara de guardar cosas.')),
        (-4, ('Verses will not stop an arrow.', 'Los versos no frenan una flecha.'), ('No. That is why I do not tell anybody.', 'No. Por eso no se lo cuento a nadie.')),
    ]),
    ('precio', 'codicioso', ('Everything has a price. Even you. How much for telling me where you got that gear?',
                             'Todo tiene precio. Hasta {tú|vos}. ¿Cuánto por contarme de dónde sacaste ese equipo?'), [
        (4, ('More than you carry on you.', 'Más de lo que {llevas|llevás} encima.'), ('Ha! Now that is how you negotiate.', '¡Ja! Así se negocia.')),
        (1, ('It is free: I fought for it.', 'Es gratis: peleé por él.'), ('Free. What an ugly word.', 'Gratis. Qué palabra tan fea.')),
        (-2, ('Money does not buy everything.', 'El dinero no compra todo.'), ('That is what people without money say.', 'Eso dice la gente sin dinero.')),
    ]),
    ('negocio', 'codicioso', ('I have a deal for you: you carry the stones, I count the emeralds. Half and half.',
                              'Te propongo un negocio: {tú|vos} {cargas|cargás} las piedras y yo cuento las esmeraldas. Mitad y mitad.'), [
        (4, ('Seventy for me and I choose who counts.', 'Setenta para mí, y yo elijo quién cuenta.'), ('I like you. I do not trust you at all, but I like you.', 'Me {caes|caés} bien. No me fío nada, pero me {caes|caés} bien.')),
        (2, ('Let me think about it.', '{Déjame|Dejame} pensarlo.'), ('Think fast. Emeralds hate to wait.', '{Piensa|Pensá} rápido. Las esmeraldas odian esperar.')),
        (-2, ('That sounds like a scam.', 'Eso suena a estafa.'), ('Scam is a very strong word. I prefer "opportunity".', 'Estafa es una palabra muy fuerte. Yo prefiero «oportunidad».')),
    ]),
    ('apuesta', 'bromista', ('I bet with a guard that I could make you laugh before sunset. Help me out, there is a cheese at stake.',
                             'Aposté con un guardia a que te hacía reír antes de que baje el sol. {Ayúdame|Ayudame}, hay un queso en juego.'), [
        (5, ('Ha! There. We split the cheese.', '¡Ja! Listo. El queso va a medias.'), ('Deal! You have just made an enemy in the guard, by the way.', '¡Trato! Te acabas de ganar un enemigo en la guardia, de paso.')),
        (3, ('Depends. What cheese?', 'Depende. ¿Qué queso?'), ('A person of principles. I like it.', 'Alguien con principios. Me gusta.')),
        (-2, ('I am in no mood for games.', 'No tengo tiempo para juegos.'), ('There goes my cheese. And your sense of humor, wherever it is.', 'Adiós queso. Y adiós a tu sentido del humor, donde sea que esté.')),
    ]),
    ('estatua', 'bromista', ('I put a hat on a statue. It took the guards three days to notice. Three days!',
                             'Le puse un sombrero a una estatua. Los guardias tardaron tres días en darse cuenta. ¡Tres!'), [
        (4, ('Next time, a mustache.', 'La próxima, un bigote.'), ('You are dangerous. Meet me at dawn. Bring charcoal.', '{Eres|Sos} un peligro. {Ven|Vení} al amanecer. {Trae|Traé} carbón.')),
        (2, ('And what did the statue say?', '¿Y qué dijo la estatua?'), ('That it was the wrong size.', 'Que le quedaba chico.')),
        (-3, ('Those statues are sacred.', 'Esas estatuas son sagradas.'), ('So was my hat. My grandfather wore it.', 'Mi sombrero también. Era de mi abuelo.')),
    ]),
    ('afuera', 'curioso', ('You come from outside. I have never gone past the last lamp. What is the strangest thing you have seen?',
                           '{Vienes|Venís} de afuera. Yo nunca pasé del último farol. ¿Qué es lo más raro que viste?'), [
        (4, ('A sky with arms.', 'Un cielo con brazos.'), ('With arms? Wait. Slower. I want to write that down.', '¿Con brazos? {Espera|Esperá}. Más despacio. Quiero anotarlo.')),
        (3, ('A boatman who crosses lava.', 'Un barquero que cruza la lava.'), ('And does he charge? Everybody charges for something.', '¿Y cobra? Todos cobran algo.')),
        (-2, ('Nothing you would understand.', 'Nada que vayas a entender.'), ('I would have liked to try.', 'Me hubiera gustado intentarlo.')),
    ]),
    ('libro', 'curioso', ('I found a book without a last page. How would you end it?',
                          'Encontré un libro sin la última página. ¿{Tú|Vos} cómo lo {terminarías|terminarías}?'), [
        (4, ('The gods come back and nobody opens the door.', 'Los dioses vuelven y nadie les abre la puerta.'), ('That is so sad. And so good. I will write it like that.', 'Qué triste. Y qué bueno. Lo voy a escribir así.')),
        (3, ('With a wedding and lots of food.', 'Con una boda y mucha comida.'), ('My mother would like you.', 'A mi madre le {caerías|caerías} bien.')),
        (0, ('I would leave it without an ending.', 'Lo dejaría sin final.'), ('Hmm. Then it is already finished.', 'Mmm. Entonces ya está terminado.')),
    ]),
    # ---------------------------------------------------------------- reinos
    ('campanas', 'pater_1', ('Every dawn the bells ring once for each one who did not come back from the war. Some of us still count them.',
                             'Cada amanecer las campanas suenan una vez por cada uno que no volvió de la guerra. Algunos todavía las contamos.'), [
        (4, ('I will count with you next time.', 'La próxima cuento {contigo|con vos}.'), ('It is a long count. Company makes it shorter.', 'Es una cuenta larga. Acompañado se hace más corta.')),
        (2, ('Is it worth remembering so much?', '¿Vale la pena recordar tanto?'), ('Whoever forgets the fall, falls again. That is what the priest says.', 'El que olvida la caída vuelve a caer. Eso dice el sacerdote.')),
        (-4, ('Your god dropped them.', 'Los dejó caer su dios.'), ('Lower your voice. In this city, that is not said.', '{Baja|Bajá} la voz. En esta ciudad, eso no se dice.')),
    ]),
    ('corona', 'pater_1', ('They say the royal rooms have a carpet so soft that the king gets lost in it. I have only seen the door.',
                           'Dicen que en los cuartos reales hay una alfombra tan blanda que el rey se pierde. Yo solo vi la puerta.'), [
        (3, ('One day you will step on it.', 'Algún día la vas a pisar.'), ('With muddy boots, I hope.', 'Con las botas embarradas, espero.')),
        (3, ('I would rather sleep by a fire.', 'Yo prefiero dormir al lado de un fuego.'), ('Now that is a rich person speaking.', 'Eso es hablar como alguien rico de verdad.')),
        (-2, ('Everyone in their place.', 'Cada uno en su lugar.'), ('Easy to say with that sword on your belt.', 'Fácil decirlo con esa arma al cinto.')),
    ]),
    ('altura', 'pater_2', ('Up here we do not say "good morning". We say "you are still up". It is a tradition.',
                           'Acá arriba no decimos «buen día». Decimos «{sigues|seguís} arriba». Es una tradición.'), [
        (4, ('Then: you are still up.', 'Entonces: {sigues|seguís} arriba.'), ('And you, traveler. And you.', 'Y {tú|vos}, viajero. Y {tú|vos}.')),
        (2, ('Has anyone fallen?', '¿Se cayó alguien?'), ('We do not say "fallen". We say "went down early".', 'No decimos «se cayó». Decimos «bajó temprano».')),
        (-3, ('I preferred the ground.', 'Yo prefería el suelo.'), ('Then the stairs are over there. All of them.', 'Entonces allá están las escaleras. Todas.')),
    ]),
    ('simetria', 'pater_2', ('Look at that arch and then at the other one. Not one stone of difference. Pater loves what is equal on both sides.',
                             '{Mira|Mirá} ese arco y después el otro. Ni una piedra de diferencia. Páter ama lo que es igual de los dos lados.'), [
        (4, ('It is beautiful. It almost hurts to walk through.', 'Es hermoso. Casi da pena pasar caminando.'), ('That is why we fly when we can.', 'Por eso volamos, cuando podemos.')),
        (1, ('And if one stone falls?', '¿Y si se cae una piedra?'), ('We take out the one opposite until both are fixed.', 'Sacamos la de enfrente hasta arreglar las dos.')),
        (-3, ('I like crooked things more.', 'A mí me gustan más las cosas torcidas.'), ('I will pretend I did not hear that. For your safety.', 'Voy a hacer como que no escuché. Por tu bien.')),
    ]),
    ('petalos', 'filis', ('The petals on the ground are not dirt. Each one is a day that somebody spent well.',
                          'Los pétalos del piso no son basura. Cada uno es un día que alguien pasó bien.'), [
        (4, ('Then I will step carefully.', 'Entonces voy a pisar con cuidado.'), ('Careful, yes. Fear, no. Filis likes footprints.', 'Con cuidado, sí. Con miedo, no. A Filis le gustan las huellas.')),
        (3, ('This street had a good year.', 'Esta calle tuvo un buen año.'), ('It did. And you came to see it.', 'Lo tuvo. Y {llegaste|llegaste} a verlo.')),
        (-3, ('They are dead leaves.', 'Son hojas muertas.'), ('Everything beautiful is, a little.', 'Todo lo lindo lo está, un poco.')),
    ]),
    ('te', 'filis', ('Before talking, tea. Before fighting, tea. After fighting, tea again. How do you do it in your land?',
                     'Antes de hablar, té. Antes de pelear, té. Después de pelear, otra vez té. ¿Cómo hacen en tu tierra?'), [
        (4, ('We do it wrong. Teach me.', 'Lo hacemos mal. {Enséñame|Enseñame}.'), ('First: sit down. Second: that is all, the rest is water.', 'Primero: {siéntate|sentate}. Segundo: ya está, el resto es agua.')),
        (2, ('We fight first.', 'Nosotros peleamos primero.'), ('That is why you all arrive so thirsty.', 'Por eso llegan todos con tanta sed.')),
        (-2, ('I do not have time for tea.', 'No tengo tiempo para el té.'), ('Nobody has. That is why it is drunk.', 'Nadie lo tiene. Por eso se toma.')),
    ]),
    ('sombra', 'deiros_1', ('Here shade is worth more than gold. My father left me two steps of it, against the pyramid.',
                            'Acá la sombra vale más que el oro. Mi padre me dejó dos escalones, contra la pirámide.'), [
        (4, ('A good inheritance. Take care of it.', 'Buena herencia. {Cuídala|Cuidala}.'), ('I share it, too. Whenever you want, one step is yours.', 'También la comparto. Cuando {quieras|quieras}, un escalón es tuyo.')),
        (2, ('And at night?', '¿Y de noche?'), ('At night we are all rich.', 'De noche somos todos ricos.')),
        (-2, ('I would have asked for the gold.', 'Yo hubiera pedido el oro.'), ('And you would have died very well dressed.', 'Y te hubieras muerto con muy buena ropa.')),
    ]),
    ('piramides', 'deiros_1', ('The pyramids were here before the gods. Whoever built them did not pray: they counted stones.',
                               'Las pirámides estaban antes que los dioses. El que las hizo no rezaba: contaba piedras.'), [
        (4, ('Then nobody can tear them down.', 'Entonces nadie las puede tirar.'), ('That is what the sand says. And the sand has seen everything.', 'Eso dice la arena. Y la arena lo vio todo.')),
        (3, ('What is inside?', '¿Qué hay adentro?'), ('Rooms, treasures and people who do not like that question.', 'Salas, tesoros y gente a la que no le gusta esa pregunta.')),
        (-3, ('Pater must have ordered them.', 'Las habrá mandado hacer Páter.'), ('Say that name with your mouth closed, foreigner.', 'Ese nombre se dice con la boca cerrada, forastero.')),
    ]),
    ('angel_caido', 'deiros_2', ('Deiros was an angel. He asked a question and they nailed him with a spear for it. Do you ask many questions?',
                                 'Deiros era un ángel. Hizo una pregunta y lo clavaron con una lanza. ¿{Tú|Vos} {haces|hacés} muchas preguntas?'), [
        (4, ('All the ones I can.', 'Todas las que puedo.'), ('Good. Here no one is nailed for that. For other things, yes.', 'Bien. Acá nadie termina clavado por eso. Por otras cosas, sí.')),
        (2, ('What did he ask?', '¿Qué preguntó?'), ('Nobody remembers. Only that nobody answered him.', 'Nadie se acuerda. Solo que nadie le contestó.')),
        (-4, ('He must have deserved it.', 'Se lo habrá merecido.'), ('Look at the lava and say it again. Slowly.', '{Mira|Mirá} la lava y {repítelo|repetilo}. Despacio.')),
    ]),
    ('calor', 'deiros_2', ('Is it cold, or is it me?', '¿Hace frío, o soy yo?'), [
        (4, ('A little. Shall we get closer to the lava?', 'Un poco. ¿Nos acercamos a la lava?'), ('You learn fast. You will do well here.', '{Aprendes|Aprendés} rápido. Te va a ir bien acá.')),
        (3, ('My boots are melting.', 'Se me están derritiendo las botas.'), ('That is how you know they are good boots.', 'Así se sabe que son buenas botas.')),
        (-2, ('You people are insane.', 'Están todos locos.'), ('Says the one who came walking.', 'Lo dice alguien que vino caminando.')),
    ]),
    ('tres_guerras', 'nythros_1', ('There were two wars of the gods. In the first one Deiros fell, and Nythros with him. In the second one they took the Earth. Do you know why nobody talks about the third?',
                                   'Hubo dos guerras de los dioses. En la primera cayó Deiros, y Nythros con él. En la segunda tomaron la Tierra. ¿{Sabes|Sabés} por qué nadie habla de la tercera?'), [
        (4, ('Because it has not started.', 'Porque no empezó.'), ('Because it is starting. You can hear it if everyone shuts up.', 'Porque está empezando. Se escucha, si se callan todos.')),
        (3, ('Who won the second one?', '¿Quién ganó la segunda?'), ('There were tens of thousands of years of peace. That is what they call it when nobody won.', 'Hubo decenas de miles de años de paz. Así le dicen cuando no ganó nadie.')),
        (-3, ('Those are tales.', 'Son cuentos.'), ('Everything is, until you find the page.', 'Todo es cuento, hasta que {encuentras|encontrás} la página.')),
    ]),
    ('primera_humanidad', 'nythros_1', ('We were not the first ones. Before us, Pater made other people, in a world full of machines. He did not find them perfect enough.',
                                        'No fuimos los primeros. Antes, Páter hizo otra gente, en un mundo lleno de máquinas. No le parecieron lo bastante perfectos.'), [
        (4, ('What happened to them?', '¿Qué les pasó?'), ('The lights are still on. That is the worst part.', 'Las luces siguen prendidas. Eso es lo peor.')),
        (2, ('And why keep that written?', '¿Y para qué guardarlo escrito?'), ('So that the next ones do not think they are the first either.', 'Para que los próximos tampoco crean que son los primeros.')),
        (-4, ('Pater does not make mistakes.', 'Páter no se equivoca.'), ('Then it was on purpose. Do you see how it gets worse?', 'Entonces fue a propósito. ¿{Ves|Ves} cómo empeora?')),
    ]),
    ('fondo_del_mar', 'nythros_2', ('There is an ocean with no shore, a thousand blocks deep. Nythros hid there what not even we are allowed to read.',
                                    'Hay un océano sin orillas, de mil bloques de hondo. Nythros escondió ahí lo que ni siquiera nosotros podemos leer.'), [
        (4, ('What is at the bottom?', '¿Qué hay en el fondo?'), ('Silence. And something that listens to it.', 'Silencio. Y algo que lo escucha.')),
        (3, ('Someone must have gone down.', 'Alguien habrá bajado.'), ('Many. The ocean remembers all of their faces.', 'Muchos. El océano se acuerda de las caras de todos.')),
        (-2, ('Better left there.', 'Mejor que quede ahí.'), ('That is what they said about us.', 'Lo mismo dijeron de nosotros.')),
    ]),
    ('el_elegido', 'nythros_2', ('Tempo bends the hours so that someone arrives where they have to arrive. We do not know if that person will want to.',
                                 'Tempo dobla las horas para que alguien llegue a donde tiene que llegar. Lo que no sabemos es si va a querer.'), [
        (4, ('And if that person says no?', '¿Y si dice que no?'), ('Then the balance tips anyway. That is what freedom is for.', 'Entonces la balanza se tuerce igual. Para eso está la libertad.')),
        (2, ('Are you looking at me?', '¿Me {estás|estás} mirando a mí?'), ('The three eyes, yes.', 'Con los tres ojos, sí.')),
        (-3, ('I do not believe in chosen ones.', 'No creo en los elegidos.'), ('That was written too.', 'Eso también estaba escrito.')),
    ]),
    ('eclipse', 'luna', ('The moon blinked last night. Only once. Did you see it?',
                         'Anoche la luna parpadeó. Una sola vez. ¿Lo viste?'), [
        (4, ('Yes. I thought I was the only one.', 'Sí. Pensé que era cosa mía.'), ('It never is. When she looks at two, those two meet.', 'Nunca lo es. Cuando mira a dos, esos dos se encuentran.')),
        (1, ('I was asleep.', 'Estaba durmiendo.'), ('At night? What a waste.', '¿De noche? Qué desperdicio.')),
        (-3, ('The moon is a rock.', 'La luna es una piedra.'), ('She heard you. I would not travel tonight.', 'Te escuchó. Yo que {tú|vos} no viajaba esta noche.')),
    ]),
    ('estrellas', 'luna', ('My grandmother counted the stars until one was missing. She never said which one.',
                           'Mi abuela contó las estrellas hasta que faltó una. Nunca dijo cuál.'), [
        (4, ('Maybe it came down here.', 'A lo mejor bajó acá.'), ('That is what I tell the children. Some of them look at the well.', 'Eso les digo a los chicos. Algunos miran el pozo.')),
        (3, ('Do you keep counting?', '¿{Sigues|Seguís} contando?'), ('Every night. Someone has to notice.', 'Todas las noches. Alguien se tiene que dar cuenta.')),
        (-2, ('She miscounted.', 'Contó mal.'), ('You did not know her. She did not miscount even the salt.', 'No la conociste. No contaba mal ni la sal.')),
    ]),
    ('roble', 'meidris_1', ('Before cutting a tree we ask permission. If a leaf falls, it is a yes. If a branch falls, it is a no.',
                            'Antes de talar pedimos permiso. Si cae una hoja, es que sí. Si cae una rama, es que no.'), [
        (4, ('And if nothing falls?', '¿Y si no cae nada?'), ('Then the tree is thinking. You wait. Sometimes for years.', 'Entonces el árbol está pensando. Se espera. A veces, años.')),
        (3, ('I will ask from now on.', 'De ahora en más voy a preguntar.'), ('They will like you. Trees remember voices.', 'Les vas a gustar. Los árboles recuerdan las voces.')),
        (-4, ('I cut down whole forests in a morning.', 'Yo talo un bosque entero en una mañana.'), ('Then do not sleep near one.', 'Entonces no {duermas|duermas} cerca de ninguno.')),
    ]),
    ('oso', 'meidris_1', ('That bear over there raised my brother when he got lost. She still scolds him.',
                          'Esa osa que anda por ahí crió a mi hermano cuando se perdió. Todavía lo reta.'), [
        (4, ('Family is whoever stays.', 'Familia es el que se queda.'), ('I am going to carve that over the door.', 'Eso lo voy a tallar arriba de la puerta.')),
        (2, ('Does your brother growl?', '¿Tu hermano gruñe?'), ('Only before breakfast.', 'Solo antes del desayuno.')),
        (-3, ('A beast is a beast.', 'Una bestia es una bestia.'), ('Tell her. I will wait here.', '{Díselo|Decíselo}. Yo espero acá.')),
    ]),
    ('apuro', 'meidris_2', ('You arrived today and you already want to leave. Humans live as if something were chasing them. What is it?',
                            'Llegaste hoy y ya te {quieres|querés} ir. Viven como si algo los corriera. ¿Qué es?'), [
        (4, ('Time. You have it, we do not.', 'El tiempo. Ustedes lo tienen, nosotros no.'), ('That is the first honest answer I have heard in eighty years.', 'Es la primera respuesta sincera que oigo en ochenta años.')),
        (3, ('Last week it was a creeper.', 'La semana pasada, un creeper.'), ('Ha. Well, that does justify it.', 'Ja. Bueno, eso sí lo justifica.')),
        (-3, ('You are just slow.', 'Ustedes son lentos, nada más.'), ('And yet here we are. Where are the fast ones?', 'Y sin embargo acá estamos. ¿Dónde están los rápidos?')),
    ]),
    ('semilla', 'meidris_2', ('I planted a tree the day I was born. Well, my mother did. It is a hundred and forty. It is still a child.',
                              'Planté un árbol el día que nací. Bueno, lo plantó mi madre. Tiene ciento cuarenta. Todavía es un niño.'), [
        (4, ('Introduce me to it.', '{Preséntamelo|Presentámelo}.'), ('It is the one leaning over to look at you.', 'Es ese que se inclina para mirarte.')),
        (2, ('You look younger.', 'Se te ve más joven.'), ('Flattery ages well too.', 'Los halagos también envejecen bien.')),
        (-3, ('It would make good planks.', 'Saldrían buenas tablas.'), ('I hope the wood you sleep on creaks forever.', 'Ojalá te cruja para siempre la madera donde {duermes|dormís}.')),
    ]),
    ('sin_dioses', 'hereje', ('Here we have no temples. We have walls, bread and each other. Do you pray to anyone?',
                              'Acá no hay templos. Hay muros, pan y vecinos. ¿{Tú|Vos} le {rezas|rezás} a alguien?'), [
        (5, ('To my sword, and it does not answer either.', 'A mi arma, y tampoco contesta.'), ('Ha! You could live here.', '¡Ja! {Podrías|Podrías} vivir acá.')),
        (1, ('Sometimes, when it gets dark.', 'A veces, cuando oscurece.'), ('We all did, once. Then we learned to light torches.', 'Todos lo hicimos alguna vez. Después aprendimos a prender antorchas.')),
        (-4, ('The gods protect me.', 'Los dioses me protegen.'), ('They protected my village too. Ask the ashes.', 'A mi pueblo también lo protegían. {Pregúntales|Preguntales} a las cenizas.')),
    ]),
    ('fuego', 'hereje', ('Everyone outside wants us dead: those of Pater, those of Deiros, those of the moon. We must be doing something right.',
                         'Afuera todos nos quieren muertos: los de Páter, los de Deiros, los de la luna. Algo estaremos haciendo bien.'), [
        (4, ('Whoever has no owner makes everyone nervous.', 'El que no tiene dueño pone nerviosos a todos.'), ('Exactly. Pass me the axe and stay for dinner.', 'Exacto. {Pásame|Pasame} el hacha y {quédate|quedate} a cenar.')),
        (2, ('And do you want them dead?', '¿Y ustedes a ellos?'), ('Only the ones who come. They come often.', 'Solo a los que vienen. Vienen seguido.')),
        (-3, ('Maybe they are right.', 'Quizás tengan razón.'), ('Maybe. The gate is where you came in.', 'Quizás. La puerta está por donde entraste.')),
    ]),
    # ---------------------------------------------------------------- oficios
    ('ronda', 'guardia', ('Twelve hours on my feet and the only thing I arrested today was a chicken.',
                          'Doce horas de pie y lo único que detuve hoy fue una gallina.'), [
        (4, ('What was it accused of?', '¿De qué la acusaban?'), ('Loitering. And it resisted.', 'De merodear. Y se resistió.')),
        (3, ('A quiet day is a good day.', 'Un día tranquilo es un buen día.'), ('You speak like someone who has stood guard.', '{Hablas|Hablás} como alguien que hizo guardia.')),
        (-3, ('So that is what they pay you for.', 'Así que para eso les pagan.'), ('For that, and for remembering faces. Yours, for example.', 'Para eso, y para recordar caras. La tuya, por ejemplo.')),
    ]),
    ('primera_vez', 'guardia', ('The first time a zombie came through that gate I forgot which end of the spear was which.',
                                'La primera vez que un zombi cruzó esa puerta me olvidé de qué lado iba la lanza.'), [
        (4, ('And you are still here. That counts.', 'Y {sigues|seguís} acá. Eso cuenta.'), ('It counts. Thank you.', 'Cuenta. Gracias.')),
        (3, ('My first time I ran.', 'Yo la primera vez salí corriendo.'), ('We all did. The ones who deny it ran the furthest.', 'Todos. El que lo niega fue el que más corrió.')),
        (-3, ('I hope you learned.', 'Espero que hayas aprendido.'), ('Stay after dark and you will find out.', '{Quédate|Quedate} hasta la noche y lo {averiguas|averiguás}.')),
    ]),
    ('torre', 'arquero', ('From up here you can see who comes in, who goes out and who has a hole in their hat.',
                          'Desde acá arriba se ve quién entra, quién sale y quién tiene el sombrero agujereado.'), [
        (4, ('Remind me never to owe you anything.', '{Recuérdame|Recordame} no deberte nunca nada.'), ('Wise. I never miss, and I never forget.', 'Sabia decisión. No erro nunca, y no olvido.')),
        (3, ('Do you not get bored?', '¿No te {aburres|aburrís}?'), ('I name the clouds. That one is called Roberto.', 'Les pongo nombre a las nubes. Aquella se llama Roberto.')),
        (-2, ('From up there anyone is brave.', 'Desde ahí arriba cualquiera es valiente.'), ('Come up and tell me when the arrows rain.', '{Sube|Subí} y {dímelo|decímelo} cuando lluevan flechas.')),
    ]),
    ('viento', 'arquero', ('The trick is not the bow. It is knowing what the wind is going to do before the wind knows.',
                           'El truco no es el arco. Es saber qué va a hacer el viento antes que el viento.'), [
        (4, ('And what is it going to do now?', '¿Y qué va a hacer ahora?'), ('Turn north. Wait... there. See?', 'Girar al norte. {Espera|Esperá}... ahí. ¿{Ves|Ves}?')),
        (3, ('I just get closer.', 'Yo me acerco y listo.'), ('That works too. Until it does not.', 'También sirve. Hasta que no sirve.')),
        (-2, ('Luck, you mean.', 'Suerte, {quieres|querés} decir.'), ('Stand over there with an apple and we will talk about luck.', '{Párate|Parate} allá con una manzana y hablamos de suerte.')),
    ]),
    ('vendas', 'medico', ('They come in saying "it is just a scratch" with an arrow through them. What do you say when it hurts?',
                          'Llegan diciendo «es un rasguño» con una flecha atravesada. ¿{Tú|Vos} qué {dices|decís} cuando te duele?'), [
        (4, ('That it hurts.', 'Que me duele.'), ('A miracle. You have just saved me half the work.', 'Un milagro. Me acabas de ahorrar la mitad del trabajo.')),
        (2, ('That it is just a scratch.', 'Que es un rasguño.'), ('Of course. Come in, sit down, do not stain anything.', 'Claro. {Pasa|Pasá}, {siéntate|sentate}, no {manches|manches} nada.')),
        (-2, ('I never get hurt.', 'A mí nunca me lastiman.'), ('That is what the one in bed three said.', 'Eso decía el de la cama tres.')),
    ]),
    ('raices', 'medico', ('Half of what cures and half of what kills grow in the same pot. The difference is one drop.',
                          'La mitad de lo que cura y la mitad de lo que mata crecen en la misma maceta. La diferencia es una gota.'), [
        (4, ('And who counts the drops?', '¿Y quién cuenta las gotas?'), ('I do. Three times. That is why my patients come back to say hello.', 'Yo. Tres veces. Por eso mis pacientes vuelven a saludar.')),
        (3, ('Have you ever been wrong?', '¿Alguna vez te equivocaste?'), ('Once. I know her name. I will always know it.', 'Una. Sé cómo se llamaba. Lo voy a saber siempre.')),
        (-3, ('I would like some of the other kind.', 'A mí {dame|dame} de la otra.'), ('I am going to forget you said that.', 'Voy a olvidarme de que dijiste eso.')),
    ]),
    ('muro', 'constructor', ('Everyone looks at the tower. Nobody looks at the stone at the bottom, which is the one that works.',
                             'Todos miran la torre. Nadie mira la piedra de abajo, que es la que trabaja.'), [
        (4, ('I did look at it. It is well laid.', 'Yo la miré. Está bien puesta.'), ('It is mine! Twenty years without moving a finger. The stone, I mean.', '¡Es mía! Veinte años sin mover un dedo. La piedra, digo.')),
        (3, ('Everything holds because of someone nobody sees.', 'Todo se sostiene por alguien que nadie ve.'), ('Careful, you are going to make me cry over the mortar.', '{Cuidado|Cuidado}, que me vas a hacer llorar arriba de la mezcla.')),
        (-2, ('A stone is a stone.', 'Una piedra es una piedra.'), ('And a roof is a roof, until it is on top of you.', 'Y un techo es un techo, hasta que lo {tienes|tenés} encima.')),
    ]),
    ('dragon', 'constructor', ('A dragon knocked down my best wall. I put it back up in one afternoon. I left it a little crooked, as a souvenir.',
                               'Un dragón me tiró la mejor pared. La levanté en una tarde. La dejé un poquito torcida, de recuerdo.'), [
        (4, ('Show me which one.', '{Muéstrame|Mostrame} cuál.'), ('If you cannot find it, I did a good job.', 'Si no la {encuentras|encontrás}, es que trabajé bien.')),
        (3, ('Need more stone?', '¿Te hace falta piedra?'), ('Always. A builder never says no to stone.', 'Siempre. A la piedra no se le dice que no.')),
        (-3, ('You should have made it stronger.', 'La {hubieras|hubieras} hecho más fuerte.'), ('And you should have been there holding it.', 'Y {tú|vos} {hubieras|hubieras} estado ahí sosteniéndola.')),
    ]),
    ('sueno', 'vecino', ('I dreamed that the whole city was twice as big and I could not find my house. What does it mean?',
                         'Soñé que la ciudad era el doble de grande y no encontraba mi casa. ¿Qué querrá decir?'), [
        (3, ('That you should paint the door red.', 'Que {pintes|pintes} la puerta de rojo.'), ('That is the most useful thing a dream has ever told me.', 'Es lo más útil que me dijo un sueño en la vida.')),
        (3, ('That you love your house.', 'Que {quieres|querés} mucho a tu casa.'), ('Yes. Even with that window that does not close.', 'Sí. Hasta con esa ventana que no cierra.')),
        (-2, ('Nothing. You ate too much.', 'Nada. Cenaste de más.'), ('What a boring way to be right.', 'Qué manera más aburrida de tener razón.')),
    ]),
    ('mercado', 'vecino', ('At the stall they swear the fish is from today. Today when, I ask.',
                           'En el puesto juran que el pescado es de hoy. De hoy de cuándo, digo yo.'), [
        (4, ('If it looks at you, do not buy it.', 'Si te mira, no lo {compres|compres}.'), ('It winked at me!', '¡Me guiñó un ojo!')),
        (2, ('Bring yours from the river.', '{Tráelo|Traelo} {tú|vos} del río.'), ('With my knees? The river is full of skeletons.', '¿Con mis rodillas? El río está lleno de esqueletos.')),
        (-1, ('I eat anything.', 'Yo como cualquier cosa.'), ('It shows. No offense.', 'Se nota. Sin ofender.')),
    ]),
    # ---------------------------------------------------------------- razas
    ('alas', 'angel', ('People always look at the wings first. Go ahead, ask. Everyone asks the same thing.',
                       'La gente siempre mira primero las alas. {Dale|Dale}, {pregunta|preguntá}. Todos preguntan lo mismo.'), [
        (4, ('How do you sleep with them?', '¿Cómo {duermes|dormís} con eso?'), ('Face down and far from the candles. I learned the second thing late.', 'Boca abajo y lejos de las velas. Lo segundo lo aprendí tarde.')),
        (3, ('I was looking at your boots.', 'Yo miraba tus botas.'), ('My boots! Thank you! They are new.', '¡Mis botas! ¡Gracias! Son nuevas.')),
        (-3, ('Why did you not fly when the gods fell?', '¿Por qué no volaron cuando cayeron los dioses?'), ('We did. That is why there are so few of us.', 'Volamos. Por eso quedamos tan pocos.')),
    ]),
    ('cuernos', 'demon', ('Relax. If I wanted your soul I would have asked for it already.',
                          'Tranquilidad. Si quisiera tu alma ya te la habría pedido.'), [
        (4, ('And how much would you give me?', '¿Y cuánto me {darías|darías}?'), ('For that one? Two emeralds and a used rug.', '¿Por esa? Dos esmeraldas y una alfombra usada.')),
        (3, ('I was looking at the horns. They suit you.', 'Miraba los cuernos. Te quedan bien.'), ('I polish them. Nobody ever notices.', 'Los lustro. Nunca nadie se da cuenta.')),
        (-3, ('All of you are the same.', 'Son todos iguales.'), ('Yes. And those who say that, even more so.', 'Sí. Y los que dicen eso, más todavía.')),
    ]),
    ('orejas', 'elf', ('I can hear your heart from here. It beats fast. Are you afraid, or did you climb stairs?',
                       'Desde acá escucho tu corazón. Late rápido. ¿{Tienes|Tenés} miedo, o subiste escaleras?'), [
        (4, ('Stairs. This city has too many.', 'Escaleras. Esta ciudad tiene demasiadas.'), ('They used to be ladders. Be thankful.', 'Antes eran de mano. {Agradece|Agradecé}.')),
        (3, ('What else can you hear?', '¿Qué más {escuchas|escuchás}?'), ('That you are hungry. And that you did not want to say it.', 'Que {tienes|tenés} hambre. Y que no lo {querías|querías} decir.')),
        (-2, ('Stop listening to me.', '{Deja|Dejá} de escucharme.'), ('Stop beating so loudly.', '{Deja|Dejá} de latir tan fuerte.')),
    ]),
    ('puertas', 'giant', ('You know what the worst thing about this city is? The doors.',
                          '¿{Sabes|Sabés} qué es lo peor de esta ciudad? Las puertas.'), [
        (4, ('How many have you broken?', '¿Cuántas {llevas|llevás} rotas?'), ('Doors, four. Foreheads, one. Many times.', 'Puertas, cuatro. Frentes, una. Muchas veces.')),
        (3, ('We should ask the builders for bigger ones.', 'Habría que pedirles más grandes a los constructores.'), ('I asked. They laughed. Then they looked up and stopped laughing.', 'Se las pedí. Se rieron. Después miraron para arriba y dejaron de reírse.')),
        (-2, ('Then bend down.', '{Agáchate|Agachate} y listo.'), ('My whole life they have told me that.', 'Toda la vida me dijeron eso.')),
    ]),
    # ---------------------------------------------------------------- momentos
    ('insomnio', 'noche', ('I cannot sleep. When it is this quiet, I think about the noise from before. Why are you not in bed?',
                           'No puedo dormir. Cuando hay tanto silencio me acuerdo del ruido de antes. ¿Y {tú|vos} por qué no {duermes|dormís}?'), [
        (4, ('I do not like silence either.', 'A mí tampoco me gusta el silencio.'), ('Then stay a while. Between two it is heard less.', 'Entonces {quédate|quedate} un rato. Entre dos se escucha menos.')),
        (2, ('At night you find the best things.', 'De noche se encuentran las mejores cosas.'), ('And the worst. They usually go together.', 'Y las peores. Suelen andar juntas.')),
        (-2, ('I have things to do.', 'Tengo cosas que hacer.'), ('At this hour? I would rather not know what.', '¿A esta hora? Prefiero no saber cuáles.')),
    ]),
    ('lluvia', 'lluvia', ('When it rains like this I think that up there somebody is sorry.',
                          'Cuando llueve así pienso que allá arriba alguien está arrepentido.'), [
        (4, ('Better late than never.', 'Más vale tarde que nunca.'), ('Yes. Even if it is only water.', 'Sí. Aunque sea solo agua.')),
        (3, ('Or that someone is washing the floor.', 'O que alguien está baldeando.'), ('Ha! With what they left down here, they had better wash.', '¡Ja! Con lo que dejaron acá abajo, más les vale.')),
        (-1, ('It is just rain.', 'Es lluvia, nada más.'), ('Of course. And you are just wet.', 'Claro. Y {tú|vos} solo te {estás|estás} mojando.')),
    ]),
    ('destrozo', 'roto', ('Did you see what they did to that wall? My children were playing there this morning.',
                          '¿Viste lo que hicieron con esa pared? Mis hijos jugaban ahí esta mañana.'), [
        (4, ('Are they all right?', '¿Ellos están bien?'), ('Yes. Thank you for asking that first.', 'Sí. Gracias por preguntar eso primero.')),
        (3, ('The builders are already on it.', 'Los constructores ya están en eso.'), ('They never sleep, poor things. Someone should bring them soup.', 'No duermen nunca, pobres. Alguien les tendría que llevar sopa.')),
        (-4, ('Walls get rebuilt.', 'Las paredes se levantan de nuevo.'), ('Walls, yes.', 'Las paredes, sí.')),
    ]),
]

# quien, item, cantidad, por que lo pide (%s: "8x Carbon")
FAVORS = [
    ('vecino', 'minecraft:coal', 12, ('The stove went out and the house is freezing. Could you bring me %s?', 'Se me apagó la cocina y la casa está helada. ¿Me {traes|traés} %s?')),
    ('vecino', 'minecraft:white_wool', 6, ('Winter is coming and I am short of blankets. I need %s.', 'Se viene el frío y me faltan mantas. Necesito %s.')),
    ('vecino', 'minecraft:bread', 5, ('There is a sick neighbor who cannot go out. If you get me %s, I will take it to them.', 'Hay una vecina enferma que no puede salir. Si me {consigues|conseguís} %s, se lo llevo.')),
    ('vecino', 'minecraft:book', 2, ('I am teaching the children to read and I ran out of paper. Would you bring me %s?', 'Les enseño a leer a los chicos y me quedé sin material. ¿Me {traes|traés} %s?')),
    ('vecino', 'minecraft:candle', 3, ('Today someone would have had a birthday. I want to light %s.', 'Hoy alguien hubiera cumplido años. Quiero prender %s.')),
    ('vecino', 'minecraft:apple', 6, ('My grandmother left a pie recipe. I only lack %s and courage.', 'Mi abuela dejó una receta de tarta. Me faltan %s y coraje.')),
    ('vecino', 'minecraft:string', 8, ('The fishing nets are more hole than net. With %s I can fix them.', 'Las redes ya son más agujero que red. Con %s las arreglo.')),
    ('vecino', 'minecraft:leather', 5, ('My shoes laugh when I walk. I need %s for the soles.', 'Los zapatos se me ríen al caminar. Necesito %s para las suelas.')),
    ('guardia', 'minecraft:arrow', 24, ('Up in the towers they shoot more than they aim. Can you get me %s?', 'En las torres tiran más de lo que apuntan. ¿Me {consigues|conseguís} %s?')),
    ('guardia', 'minecraft:iron_ingot', 6, ('My shield has a hole the size of a fist. With %s the smith can fix it.', 'Mi escudo tiene un agujero como un puño. Con %s el herrero lo arregla.')),
    ('guardia', 'minecraft:cooked_beef', 4, ('The night shift eats cold soup. Bring me %s and you will have friends on the wall.', 'El turno de noche cena sopa fría. {Trae|Traé} %s y vas a tener amigos en la muralla.')),
    ('guardia', 'minecraft:bone', 10, ('The captain wants proof that the skeletons are fewer. %s should convince him.', 'El capitán quiere pruebas de que quedan menos esqueletos. Con %s se convence.')),
    ('guardia', 'minecraft:rotten_flesh', 12, ('Do not ask: the watchdogs eat it. Bring me %s.', 'No {preguntes|preguntes}: es para los perros de la guardia. {Tráeme|Traeme} %s.')),
    ('arquero', 'minecraft:feather', 12, ('An arrow without feathers is a stick. I need %s.', 'Una flecha sin plumas es un palo. Necesito %s.')),
    ('arquero', 'minecraft:flint', 10, ('I am running out of points, and I do not mean ideas. Can you bring me %s?', 'Me quedo sin puntas, y no hablo de ideas. ¿Me {traes|traés} %s?')),
    ('medico', 'minecraft:red_mushroom', 5, ('I have three with fever and an empty jar. I need %s.', 'Tengo tres con fiebre y el frasco vacío. Necesito %s.')),
    ('medico', 'minecraft:glass_bottle', 8, ('They always promise to bring the bottles back. Always. Can you get me %s?', 'Siempre prometen devolver los frascos. Siempre. ¿Me {consigues|conseguís} %s?')),
    ('medico', 'minecraft:sugar', 10, ('Children do not take the medicine if it tastes like medicine. Bring me %s.', 'Los chicos no toman el remedio si tiene gusto a remedio. {Tráeme|Traeme} %s.')),
    ('medico', 'minecraft:honey_bottle', 2, ('For burns there is nothing better than honey. With %s I can treat two.', 'Para las quemaduras no hay como la miel. Con %s atiendo a dos.')),
    ('constructor', 'minecraft:oak_log', 16, ('A beam cracked and I am holding up the roof with faith. I need %s.', 'Se rajó una viga y el techo aguanta de pura fe. Necesito %s.')),
    ('constructor', 'minecraft:stone_bricks', 32, ('The wall eats bricks like I eat bread. Would you bring me %s?', 'La muralla come ladrillos como yo como pan. ¿Me {traes|traés} %s?')),
    ('constructor', 'minecraft:torch', 24, ('Down in the tunnels you cannot see your own hands. I need %s.', 'Abajo, en los túneles, no te {ves|ves} ni las manos. Necesito %s.')),
    ('constructor', 'minecraft:clay_ball', 16, ('Without clay there are no tiles, and without tiles it rains inside. Bring me %s.', 'Sin arcilla no hay tejas, y sin tejas llueve adentro. {Tráeme|Traeme} %s.')),
]

# cosas ciertas del modpack: el que pregunta se lleva una pista
RUMORS = [
    ('They say that in Pater\'s heaven there are four bells. Whoever rings all four wakes him up.', 'Dicen que en el cielo de Páter hay cuatro campanas. El que las toca todas, lo despierta.'),
    ('The boatman of hell hides behind his boat. First break the boat, then we will talk.', 'El barquero del infierno se esconde atrás de su barca. Primero {rompe|rompé} la barca, después hablamos.'),
    ('The dog with three heads gets tired after breathing fire. A hunter told me before going back for revenge.', 'El perro de tres cabezas se cansa después de escupir fuego. Me lo contó un cazador, antes de volver por la revancha.'),
    ('The fury of hell gets stuck in the ground when she dives and hits nobody. That is the moment, says my cousin. My cousin did not come back.', 'La furia del infierno, si pica y no le pega a nadie, queda clavada en el piso. Ese es el momento, dice mi primo. Mi primo no volvió.'),
    ('To cross into the Aether, water is not enough. The portal asks for a consecrated tear.', 'Para cruzar al Aether no alcanza con agua. El portal pide una lágrima consagrada.'),
    ('Under the big cities there are tunnels. Look for wooden hatches in the street.', 'Abajo de las ciudades grandes hay túneles. {Busca|Buscá} las tapas de madera en la calle.'),
    ('If someone sees you steal and manages to tell, the whole kingdom knows by nightfall.', 'Si alguien te ve robar y llega a contarlo, a la noche lo sabe el reino entero.'),
    ('A good gift erases almost any offense. A death, never.', 'Un buen regalo borra casi cualquier ofensa. Una muerte, nunca.'),
    ('Some stones keep memories inside. Every now and then a miner takes out a fragment and stops talking for days.', 'Hay piedras que guardan recuerdos. Cada tanto un minero saca un fragmento y no habla por días.'),
    ('The guards of Pater kill demons on sight. Those of Deiros and Luna, angels and elves. Think about who you travel with.', 'Los guardias de Páter matan demonios apenas los ven. Los de Deiros y Luna, ángeles y elfos. {Fíjate|Fijate} con quién {viajas|viajás}.'),
    ('The dragons no longer dare to enter the cities. Outside is another story.', 'Los dragones ya no se animan a entrar a las ciudades. Afuera es otra historia.'),
    ('If a guard gets to trust you, he will leave his post to go with you. I have seen it.', 'Si un guardia llega a confiar en {ti|vos}, deja su puesto para acompañarte. Yo lo vi.'),
    ('To go up to Pater\'s heaven everything around the altar must be equal on both sides. He is very particular.', 'Para subir al cielo de Páter, todo lo que rodea al altar tiene que ser igual de los dos lados. Es muy especial con eso.'),
    ('The healers cure anyone they like. If you are bleeding, look for the red cross.', 'Los médicos curan a cualquiera que les caiga bien. Si {sangras|sangrás}, {busca|buscá} la cruz roja.'),
    ('In heaven and in hell even the smallest bug hits like a bear. Do not go with borrowed boots.', 'En el cielo y en el infierno hasta el bicho más chico pega como un oso. No {vayas|vayas} con botas prestadas.'),
    ('In the snow there is a city built around an eye. They keep there everything Pater ordered to be forgotten.', 'En la nieve hay una ciudad construida alrededor de un ojo. Guardan ahí todo lo que Páter mandó olvidar.'),
    ('They say that in the End there is a city like the one Pater has in the sky, but dark. The ones who lost the second war live there.', 'Dicen que en el End hay una ciudad como la que Páter tiene en el cielo, pero a oscuras. Viven ahí los que perdieron la segunda guerra.'),
]

JOKES = [
    ('What does a creeper say at a party? Nothing. It leaves with a bang.', '¿Qué dice un creeper en una fiesta? Nada. Se va a lo grande.'),
    ('A skeleton did not go to the ball. It had no body to go with.', 'Un esqueleto no fue al baile. No tenía cuerpo para eso.'),
    ('My sword and I broke up. She said I was not sharp enough.', 'Mi espada y yo terminamos. Dice que me falta filo.'),
    ('How many guards does it take to light a torch? Two: one lights it and the other fines him.', '¿Cuántos guardias hacen falta para prender una antorcha? Dos: uno la prende y el otro lo multa.'),
    ('The gods fell... and nobody asked them if they were all right.', 'Se cayeron los dioses... y nadie les preguntó si se lastimaron.'),
    ('I met a zombie poet. All his verses ended in brains.', 'Conocí a un zombi poeta. Todos los versos le terminaban en «cerebro».'),
    ('I bought a map of the Nether. It was already burnt.', 'Me compré un mapa del Nether. Ya vino quemado.'),
    ('Why does the enderman never play hide and seek? Nobody dares to look for him.', '¿Por qué el enderman nunca juega a las escondidas? Nadie lo quiere mirar.'),
    ('An angel, a demon and a giant walk into a tavern. The giant pays for the door.', 'Entran a la taberna un ángel, un demonio y un gigante. El gigante paga la puerta.'),
]

# quien, y tres frases que se dicen entre dos: empieza uno, contesta el otro y cierra el primero
EXCHANGES = [
    ('todos', ('Did you hear? They say it will rain frogs.', '¿Supiste? Dicen que van a llover ranas.'), ('Who says?', '¿Quién dice?'), ('The frogs.', 'Las ranas.')),
    ('todos', ('You owe me a bucket.', 'Me {debes|debés} un balde.'), ('I gave it back.', 'Te lo devolví.'), ('With a hole!', '¡Con un agujero!')),
    ('todos', ('Did you sleep?', '¿Dormiste?'), ('With one eye.', 'Con un ojo.'), ('And the other?', '¿Y el otro?')),
    ('todos', ('The soup came out salty again.', 'Me salió otra vez salada la sopa.'), ('It was the tears of the cook.', 'Serán las lágrimas de quien cocina.'), ('You are eating it anyway.', 'Igual te la vas a comer.')),
    ('todos', ('What are we celebrating today?', '¿Hoy qué se festeja?'), ('That nobody attacked us.', 'Que no nos atacó nadie.'), ('The day is not over yet.', 'Todavía no terminó el día.')),
    ('todos', ('Your cousin is looking for you.', 'Te anda buscando tu primo.'), ('Tell him I died.', '{Dile|Decile} que me morí.'), ('He says you owe him for the funeral, then.', 'Dice que entonces le {debes|debés} el velorio.')),
    ('todos', ('I saw a wing in the clouds.', 'Vi un ala entre las nubes.'), ('One or two?', '¿Una o dos?'), ('One. That is what worries me.', 'Una. Eso es lo que me preocupa.')),
    ('todos', ('How are the children?', '¿Los chicos?'), ('Growing. I tell them not to, but they insist.', 'Creciendo. Les digo que no, pero insisten.'), ('Mine started talking. I miss the silence.', 'El mío ya habla. Extraño el silencio.')),
    ('guardia', ('Anything on the north side?', '¿Novedades por el norte?'), ('A cow. It had no papers.', 'Una vaca. Sin papeles.'), ('And you let it in?', '¿Y la dejaste pasar?')),
    ('guardia', ('My shift ended an hour ago.', 'Mi turno terminó hace una hora.'), ('Mine ended yesterday.', 'El mío terminó ayer.'), ('...I will get you some soup.', '...Te traigo una sopa.')),
    ('constructor', ('Who laid this stone?', '¿Quién puso esta piedra?'), ('You did.', '{Tú|Vos}.'), ('It is a very good stone.', 'Es una piedra muy buena.')),
    ('constructor', ('Pass me the level.', '{Pásame|Pasame} el nivel.'), ('We sold it.', 'Lo vendimos.'), ('Ah. That explains the tower.', 'Ah. Eso explica la torre.')),
    ('medico', ('Say "ah".', '{Di|Decí} «ah».'), ('Ah.', 'Ah.'), ('Perfect. I have no idea what you have.', 'Perfecto. No tengo idea de lo que {tienes|tenés}.')),
    ('noche', ('Why do you walk around at this hour?', '¿Qué {haces|hacés} en la calle a esta hora?'), ('Same as you.', 'Lo mismo que {tú|vos}.'), ('Then neither of us saw the other.', 'Entonces ninguno vio al otro.')),
    ('lluvia', ('I left the clothes out to dry.', 'Dejé la ropa colgada.'), ('Now it is washed twice.', 'Ahora está lavada dos veces.'), ('I hate you.', 'Te odio.')),
    ('roto', ('Look at that hole.', '{Mira|Mirá} ese agujero.'), ('It has better light now.', 'Ahora entra más luz.'), ('It was a storeroom.', 'Era un depósito.')),
]
