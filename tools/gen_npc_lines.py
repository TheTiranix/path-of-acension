"""Textos del trato con los habitantes (faction.social); las conversaciones largas estan en npc_topics.py. Escribe las claves en los 8 idiomas
y data/tcorigenes/charlas.json, que dice a quien le toca cada una y que efecto tiene. {tu|vos}: forma con tuteo | con voseo. %s = el jugador."""
import json, os, re

from npc_topics import EXCHANGES, FAVORS, JOKES, RUMORS, TOPICS

LANG = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/tcorigenes/lang')
VOSEO = ('es_ar', 'es_uy')

UI = {
    'pa.fama.cambio': ('Your reputation with %s is now %s', 'Tu reputación con %s ahora es %s'),
    'pa.frontera.nadie': ("No man's land", 'Tierra de nadie'),
    'pa.frontera.tierras': ('Lands of %s', 'Tierras de %s'),
    'pa.frontera.enemigo': ('They attack your kind on sight', 'Acá te atacan apenas te ven'),
    'pa.frontera.mal': ('They do not trust you', 'Acá desconfían de {ti|vos}'),
    'pa.frontera.amigo': ('They know you as a friend', 'Acá te conocen como amigo'),
    'pa.frontera.paz': ('They let you pass in peace', 'Te dejan pasar en paz'),
    'pa.frontera.sin': ('No kingdom disputes the land here', 'Acá ningún reino se disputa la tierra'),
    'pa.frontera.mapa': ('Lands around you (each square is %s blocks, north is up)', 'Las tierras a tu alrededor (cada cuadro son %s bloques, el norte es arriba)'),
    'pa.frontera.leyenda': ('□ nobody  ⚑ outpost  ✦ you', '□ nadie  ⚑ avanzada  ✦ {tú|vos}'),
    'pa.guerra.barra': ('Attack of %s on an outpost of %s', 'Ataque de %s a una avanzada de %s'),
    'pa.guerra.ataque': ('⚔ Troops of %1$s are attacking an outpost of %2$s, %3$s blocks to the %4$s', '⚔ Tropas de %1$s atacan una avanzada de %2$s, a %3$s bloques hacia el %4$s'),
    'pa.guerra.tomada': ('⚑ The outpost now belongs to %1$s: %2$s lost ground', '⚑ La avanzada ahora es de %1$s: retrocede la frontera de %2$s'),
    'pa.guerra.defendida': ('⚑ The outpost of %1$s held against %2$s', '⚑ La avanzada de %1$s resistió el ataque de %2$s'),
    'pa.guerra.gracias': ('You are rewarded for your help, in the name of %s', 'Te recompensan por tu ayuda, en nombre de %s'),
    'pa.guerra.rumbo.norte': ('north', 'norte'), 'pa.guerra.rumbo.sur': ('south', 'sur'), 'pa.guerra.rumbo.este': ('east', 'este'), 'pa.guerra.rumbo.oeste': ('west', 'oeste'),
    'pa.guerra.rumbo.noreste': ('northeast', 'noreste'), 'pa.guerra.rumbo.noroeste': ('northwest', 'noroeste'), 'pa.guerra.rumbo.sureste': ('southeast', 'sureste'),
    'pa.guerra.rumbo.suroeste': ('southwest', 'suroeste'),
    'pa.robado.marca': ('Stolen from %s', 'Robado en %s'),
    'pa.robado.sospecha': ('%s is eyeing your things… %s', '%s te mira las cosas… %s'),
    'pa.robado.libre': ('You are far enough: nobody can tell those things were stolen.', 'Ya {estás|estás} lejos: nadie puede saber que eso era robado.'),
    'pa.revision.aviso': ('%s wants to inspect you. Stay where you are: running away counts as stealing.', '%s te quiere revisar. {Quédate|Quedate} ahí: si te {vas|vas}, es como haber robado.'),
    'pa.revision.mirando': ('%s is going through your things…', '%s te está revisando…'),
    'pa.revision.negado': ('You refused the inspection!', '¡No te dejaste revisar!'),
    'pa.revision.entrada.0': ('Halt! Nobody enters without an inspection.', '¡Alto! Nadie entra sin revisión.'),
    'pa.revision.entrada.1': ('Hey, you. Let me see what you are carrying.', 'Eh, {tú|vos}. A ver qué {traes|traés}.' ),
    'pa.revision.entrada.2': ('Stop right there. Routine check.', '{Detente|Pará} ahí. Revisión de rutina.'),
    'pa.revision.salida.0': ('Before you leave, let me look at your things.', 'Antes de irte, {muéstrame|mostrame} lo que {llevas|llevás}.'),
    'pa.revision.salida.1': ('Leaving already? Pockets out.', '¿Ya te {vas|vas}? A ver esos bolsillos.'),
    'pa.revision.salida.2': ('Nobody leaves without an inspection.', 'Nadie sale sin revisión.'),
    'pa.revision.colado.0': ('You there! You did not come in through the gate.', '¡Eh, {tú|vos}! Por la puerta no entraste.'),
    'pa.revision.colado.1': ('Climbing our walls? Come here!', '¿Así que saltando la muralla? ¡{Ven|Vení} para acá!'),
    'pa.revision.colado.2': ('Intruder! Hands where I can see them!', '¡Un colado! ¡Las manos donde las vea!'),
    'pa.revision.golpe.0': ('That is for being a fool. Next time, use the gate.', 'Eso es por bobo. La próxima, por la puerta.'),
    'pa.revision.golpe.1': ('There is a gate for a reason!', '¡Para algo hay una puerta!'),
    'pa.revision.golpe.2': ('You carry nothing of ours. But you earned that one.', 'Nuestro no {llevas|llevás} nada. Pero esa te la ganaste.'),
    'pa.revision.bien.0': ('All in order. Go on.', 'Todo en orden. {Sigue|Seguí}.'),
    'pa.revision.bien.1': ('Clean. Behave yourself.', 'Limpio. {Pórtate|Portate} bien.'),
    'pa.revision.bien.2': ('Nothing odd. You may go.', 'Nada raro. {Puedes|Podés} pasar.'),
    'pa.revision.robo.0': ('This belongs to the city! Thief!', '¡Esto es de la ciudad! ¡Ladrón!'),
    'pa.revision.robo.1': ('I know this piece. Guards!', 'Esta pieza la conozco. ¡Guardias!'),
    'pa.revision.robo.2': ('So it was you! Seize them!', '¡Así que era esto! ¡A las armas!'),
    'pa.revision.niega.0': ('They are running from the inspection! Stop them!', '¡Se escapa de la revisión! ¡Deténganlo!'),
    'pa.revision.niega.1': ('Something to hide, eh? Guards!', 'Algo {esconde|esconde}, ¿eh? ¡Guardias!'),
    'pa.revision.niega.2': ('I said halt! To arms!', '¡Dije alto! ¡A las armas!'),
    'pa.ballesta.usar': ('Click to shoot. Sneak to let go.', '{Haz|Hacé} clic para disparar. {Agáchate|Agachate} para soltarla.'),
    'pa.ballesta.flechas': ('You need arrows.', '{Necesitas|Necesitás} flechas.'),
    'pa.ballesta.ocupada': ('%s is using it.', '%s la está usando.'),
    'block.tcorigenes.heavy_crossbow_wood': ('Heavy Wooden Crossbow', 'Ballesta pesada de madera'),
    'block.tcorigenes.heavy_crossbow_stone': ('Heavy Stone Crossbow', 'Ballesta pesada de piedra'),
    'block.tcorigenes.heavy_crossbow_bronze': ('Heavy Bronze Crossbow', 'Ballesta pesada de bronce'),
    'block.tcorigenes.heavy_crossbow_steel': ('Heavy Steel Crossbow', 'Ballesta pesada de acero'),
    'block.tcorigenes.heavy_crossbow_dark_metal': ('Heavy Dark Metal Crossbow', 'Ballesta pesada de dark metal'),
    'block.tcorigenes.heavy_crossbow_arcane': ('Heavy Arcane Crossbow', 'Ballesta pesada arcana'),
    'block.tcorigenes.heavy_crossbow_iron': ('Heavy Iron Crossbow', 'Ballesta pesada de hierro'),
    'block.tcorigenes.heavy_crossbow_black_steel': ('Heavy Black Steel Crossbow', 'Ballesta pesada de acero negro'),
    'entity.tcorigenes.heavy_bolt': ('Heavy Bolt', 'Virote pesado'),
    'entity.tcorigenes.spell_bolt': ('Spell', 'Hechizo'),
    'pa.cofre.secreto': ('Royal coffer', 'Cofre real'),
    'pa.cofre.prohibido': ('⚠ Forbidden chest of %s.', '⚠ Cofre prohibido de %s.'),
    'pa.cofre.muerte': ('If you open it and someone sees you, they will kill you. Click again to open it anyway.', 'Si lo {abres|abrís} y alguien te ve, te van a matar. {Haz|Hacé} clic otra vez para abrirlo igual.'),
    'pa.cofre.raro': ('The lock hums. This one seems to have an alarm.', 'La cerradura zumba. Este parece tener una alarma.'),
    'pa.soporte.apuesta': ('Taking royal armor demands a bet, and the coin is loaded.', 'Llevarse una armadura del reino exige una apuesta, y la moneda está cargada.'),
    'pa.soporte.nada': ('The lock did not give.', 'El seguro no cedió.'),
    'pa.soporte.robado': ('The coin fell your way: the armor is yours. Do not let them see it on you.', 'La moneda cayó de tu lado: la armadura es tuya. Que no te la vean.'),
    'pa.soporte.perdido': ('The coin fell against you: the stand is locked.', 'La moneda cayó en tu contra: el soporte se trabó.'),
    'pa.soporte.trabado': ('This stand is locked for you.', 'Este soporte está trabado para {ti|vos}.'),
    'pa.cofre.apagar': ('[Do not show this warning again]', '[No volver a mostrar esta advertencia]'),
    'pa.cofre.apagado': ('You will not see the forbidden chest warning again. To turn it back on: /cofres aviso si', 'No vas a ver más el aviso de los cofres prohibidos. Para volver a prenderlo: /cofres aviso si'),
    'pa.cofre.prendido': ('The forbidden chest warning is on again.', 'El aviso de los cofres prohibidos está prendido de nuevo.'),
    'pa.alarma.suena': ('THE ALARM! The whole city knows what you did.', '¡LA ALARMA! Toda la ciudad sabe lo que hiciste.'),
    'pa.hechizo.ata': ('A spell of the kingdom binds you to this place', 'Un hechizo del reino te ata a este lugar'),
    'pa.crimen.guardia': ('%s saw what you did!', '¡%s vio lo que hiciste!'),
    'pa.crimen.valiente': ('%s saw you and is coming for you!', '¡%s te vio y viene por {ti|vos}!'),
    'pa.crimen.miedoso': ('%s saw you and is running for help!', '¡%s te vio y corre a pedir ayuda!'),
    'pa.crimen.aviso': ('%s told the guards what you did', '%s les contó a los guardias lo que hiciste'),
    'pa.crimen.secreto': ('The only witness is dead. Nobody will know', 'El único testigo está muerto. Nadie se va a enterar'),
    'pa.crimen.nadie': ('Nobody saw it', 'Nadie lo vio'),
    'pa.habla.titulo': ('Talk', 'Charla'),
    'pa.habla.titulo_de': ('%1$s of %2$s · %3$s', '%1$s de %2$s · %3$s'),
    'pa.habla.caracter': ('Personality: %s', 'Carácter: %s'),
    'pa.habla.vinculo': ('Bond: %s', 'Vínculo: %s'),
    'pa.habla.fama': ('Reputation: %s', 'Reputación: %s'),
    'pa.habla.recuerda.theft': ('Remembers that you stole', 'Recuerda que robaste'),
    'pa.habla.recuerda.assault': ('Remembers that you hit someone', 'Recuerda que golpeaste a alguien'),
    'pa.habla.recuerda.murder': ('Remembers that you killed someone', 'Recuerda que mataste a alguien'),
    'pa.habla.animo': ('Mood: %s', 'Ánimo: %s'),
    'pa.habla.ocupado': ('%s is talking to someone else', '%s está hablando con otra persona'),
    'pa.animo.contento': ('in good spirits', 'de buen humor'), 'pa.animo.tranquilo': ('calm', 'en calma'), 'pa.animo.cansado': ('sleepy', 'con sueño'),
    'pa.animo.preocupado': ('worried', 'con preocupación'), 'pa.animo.triste': ('in mourning', 'de luto'), 'pa.animo.enojado': ('in a bad mood', 'de mal humor'),
    # lo que puede decir el jugador
    'pa.habla.op.charlar': ('How is everything going?', '¿Cómo va todo?'),
    'pa.habla.op.preguntar': ('I wanted to ask you something.', 'Quería preguntarte algo.'),
    'pa.habla.op.favor': ('Do you need a hand?', '¿{Necesitas|Necesitás} una mano?'),
    'pa.habla.op.favor_dar': ('Here is what you asked for: %s', 'Acá {tienes|tenés} lo que me pediste: %s'),
    'pa.habla.op.favor_falta': ('I am still gathering %s (%s of %s)', 'Todavía estoy juntando %s (%s de %s)'),
    'pa.habla.op.curar': ('Can you heal me?', '¿Me {curas|curás}?'),
    'pa.habla.op.curar_paga': ('Can you heal me? (%s)', '¿Me {curas|curás}? (%s)'),
    'pa.habla.op.broma': ('Want to hear a joke?', '¿Te cuento un chiste?'),
    'pa.habla.op.regalar': ('This is for you: %s', 'Esto es para {ti|vos}: %s'),
    'pa.habla.op.seguime': ('Come with me.', '{Ven conmigo|Vení conmigo}.'),
    'pa.habla.op.espera': ('Wait for me here.', '{Espérame|Esperame} acá.'),
    'pa.habla.op.casa': ('You can go back home.', '{Puedes|Podés} volver a tu casa.'),
    'pa.habla.op.chau': ('I have to go.', 'Me tengo que ir.'),
    'pa.habla.op.volver': ('Something else.', 'Otra cosa.'),
    'pa.habla.op.quien': ('Who are you?', '¿Quién {eres|sos}?'),
    'pa.habla.op.familia': ('Do you have family here?', '¿{Tienes|Tenés} familia acá?'),
    'pa.habla.op.lugar': ('Where can I find...?', '¿Dónde queda...?'),
    'pa.habla.op.rumor': ('What do people say around here?', '¿Qué se cuenta por acá?'),
    'pa.habla.op.opinas': ('What do you think of me?', '¿Qué {piensas|pensás} de mí?'),
    'pa.habla.op.reino': ('Tell me about this kingdom.', '{Cuéntame|Contame} de este reino.'),
    'pa.habla.op.acepto': ('Count on me.', '{Cuenta conmigo|Contá conmigo}.'),
    'pa.habla.op.ahora_no': ('I cannot right now.', 'Ahora no puedo.'),
    'pa.habla.op.que_pasa': ('What did I do to you?', '¿Qué te hice?'),
    'pa.habla.op.perdon': ('I came to apologize.', 'Vengo a pedirte perdón.'),
    # lugares y direcciones
    'pa.habla.lugar.plaza': ('The square', 'La plaza'), 'pa.habla.lugar.curaciones': ('The healing room', 'La sala de curaciones'),
    'pa.habla.lugar.palacio': ('The royal rooms', 'El palacio'), 'pa.habla.lugar.templo': ('The oratory', 'El oratorio'),
    'pa.habla.lugar.cuartel': ('The barracks', 'El cuartel'), 'pa.habla.lugar.biblioteca': ('The library', 'La biblioteca'),
    'pa.habla.lugar.cocina': ('The kitchen', 'La cocina'), 'pa.habla.lugar.deposito': ('The storeroom', 'El depósito'),
    'pa.habla.lugar.alcantarilla': ('The way down to the sewers', 'La bajada a las alcantarillas'),
    'pa.habla.rumbo.0': ('to the south', 'al sur'), 'pa.habla.rumbo.1': ('to the southwest', 'al suroeste'), 'pa.habla.rumbo.2': ('to the west', 'al oeste'),
    'pa.habla.rumbo.3': ('to the northwest', 'al noroeste'), 'pa.habla.rumbo.4': ('to the north', 'al norte'), 'pa.habla.rumbo.5': ('to the northeast', 'al noreste'),
    'pa.habla.rumbo.6': ('to the east', 'al este'), 'pa.habla.rumbo.7': ('to the southeast', 'al sureste'),
    'pa.habla.donde_aca': ('%s is right here.', '%s: es acá mismo.'),
    'pa.habla.donde_arriba': (' It is upstairs.', ' Está en un piso de arriba.'), 'pa.habla.donde_abajo': (' It is down below.', ' Está para abajo.'),
    'pa.habla.anda': (' Right now, %s, some %s steps away.', ' Ahora anda %s, a unos %s pasos.'),
    'pa.habla.opinas_favores': (' And you have done me %s favors. That is not forgotten.', ' Y me hiciste %s favores. Eso no se olvida.'),
    'pa.habla.opinas_crimen': (' But I know what you did.', ' Pero sé lo que hiciste.'),
    # oficios
    'pa.habla.oficio.guardia.m': ('Guard', 'Guardia'), 'pa.habla.oficio.guardia.f': ('Guard', 'Guardia'),
    'pa.habla.oficio.arquero.m': ('Archer', 'Arquero'), 'pa.habla.oficio.arquero.f': ('Archer', 'Arquera'),
    'pa.habla.oficio.medico.m': ('Healer', 'Médico'), 'pa.habla.oficio.medico.f': ('Healer', 'Médica'),
    'pa.habla.oficio.constructor.m': ('Builder', 'Constructor'), 'pa.habla.oficio.constructor.f': ('Builder', 'Constructora'),
    'pa.habla.oficio.panadero.m': ('Baker', 'Panadero'), 'pa.habla.oficio.panadero.f': ('Baker', 'Panadera'),
    'pa.habla.oficio.sastre.m': ('Tailor', 'Sastre'), 'pa.habla.oficio.sastre.f': ('Tailor', 'Modista'),
    'pa.habla.oficio.alfarero.m': ('Potter', 'Alfarero'), 'pa.habla.oficio.alfarero.f': ('Potter', 'Alfarera'),
    'pa.habla.oficio.carpintero.m': ('Carpenter', 'Carpintero'), 'pa.habla.oficio.carpintero.f': ('Carpenter', 'Carpintera'),
    'pa.habla.oficio.pescador.m': ('Fisher', 'Pescador'), 'pa.habla.oficio.pescador.f': ('Fisher', 'Pescadora'),
    'pa.habla.oficio.jardinero.m': ('Gardener', 'Jardinero'), 'pa.habla.oficio.jardinero.f': ('Gardener', 'Jardinera'),
    'pa.habla.oficio.musico.m': ('Musician', 'Músico'), 'pa.habla.oficio.musico.f': ('Musician', 'Música'),
    'pa.habla.oficio.escriba.m': ('Scribe', 'Escriba'), 'pa.habla.oficio.escriba.f': ('Scribe', 'Escriba'),
    'pa.habla.oficio.herrero.m': ('Smith', 'Herrero'), 'pa.habla.oficio.herrero.f': ('Smith', 'Herrera'),
    'pa.habla.oficio.molinero.m': ('Miller', 'Molinero'), 'pa.habla.oficio.molinero.f': ('Miller', 'Molinera'),
    'pa.caracter.amable': ('kind', 'amable'), 'pa.caracter.grunon': ('grumpy', 'gruñón'), 'pa.caracter.timido': ('shy', 'tímido'),
    'pa.caracter.codicioso': ('greedy', 'codicioso'), 'pa.caracter.bromista': ('joker', 'bromista'), 'pa.caracter.curioso': ('curious', 'curioso'),
    'pa.pueblo.human': ('Human', 'Humano'), 'pa.pueblo.angel': ('Angel', 'Ángel'), 'pa.pueblo.elf': ('Elf', 'Elfo'),
    'pa.pueblo.demon': ('Demon', 'Demonio'), 'pa.pueblo.giant': ('Giant', 'Gigante'),
    # los que cambian para una mujer
    'pa.pueblo.human.f': ('Human', 'Humana'), 'pa.pueblo.angel.f': ('Angel', 'Ángel'), 'pa.pueblo.elf.f': ('Elf', 'Elfa'),
    'pa.pueblo.demon.f': ('Demon', 'Demonio'), 'pa.pueblo.giant.f': ('Giant', 'Giganta'),
    'pa.caracter.amable.f': ('kind', 'amable'), 'pa.caracter.grunon.f': ('grumpy', 'gruñona'), 'pa.caracter.timido.f': ('shy', 'tímida'),
    'pa.caracter.codicioso.f': ('greedy', 'codiciosa'), 'pa.caracter.bromista.f': ('joker', 'bromista'), 'pa.caracter.curioso.f': ('curious', 'curiosa'),
}

# tres frases por grupo (Bonds.LINES)
LINES = {
    'hostil': [('I know what you did!', '¡Sé lo que hiciste!'), ('Get away from me!', '¡{Aléjate|Alejate} de mí!'), ('Guards! Over here!', '¡Guardias! ¡Acá!')],
    'rechazo': [('I have nothing to say to you.', 'No tengo nada que hablar {contigo|con vos}.'), ('Leave me alone.', '{Déjame|Dejame} en paz.'), ('People talk about you, and nothing good.', 'Se habla de {ti|vos}, y nada bueno.')],
    'cansado': [('We just talked. Let me work.', 'Recién hablamos. {Déjame|Dejame} trabajar.'), ('Again? Come back later.', '¿Otra vez? {Vuelve|Volvé} más tarde.'), ('I have run out of things to say.', 'Ya no se me ocurre qué más decirte.')],
    'saludo_mal': [('You again. What do you want?', '{Tú|Vos} de nuevo. ¿Qué {quieres|querés}?'), ('Make it quick.', 'Que sea rápido.'), ('I am keeping an eye on you, %s.', 'Te estoy vigilando, %s.')],
    'saludo_nuevo': [('I have not seen you around here before.', 'No te había visto por acá.'), ('Hello, traveler.', 'Hola, viajero.'), ('Do you need something?', '¿{Necesitas|Necesitás} algo?')],
    'saludo_conocido': [('Oh, %s. How is the road?', 'Ah, %s. ¿Cómo está el camino?'), ('Good to see you again.', 'Qué bueno verte de nuevo.'), ('You are becoming a familiar face.', 'Ya eres una cara conocida.|Ya sos una cara conocida.')],
    'saludo_amigo': [('%s! Come, sit down.', '¡%s! {Ven, siéntate|Vení, sentate}.'), ('I was just talking about you.', 'Justo estaba hablando de {ti|vos}.'), ('My friend! What brings you here?', '¡Qué alegría! ¿Qué te trae por acá?')],
    'saludo_intimo': [('%s, my house is your house.', '%s, mi casa es tu casa.'), ('I would follow you to the end of the world.', 'Te seguiría hasta el fin del mundo.'), ('I was worried about you.', 'Me tenías con preocupación.')],
    'broma_bien': [('Ha! I have to tell that one at the tavern.', '¡Ja! Esa la tengo que contar en la taberna.'), ('Stop, my stomach hurts!', '¡{Para|Pará}, que me duele la panza!'), ('That was terrible. Tell me another.', 'Malísimo. {Cuéntame|Contame} otro.')],
    'broma_mal': [('I do not find it funny.', 'No le veo la gracia.'), ('My grandmother was buried last week.', 'Mi abuela murió la semana pasada.'), ('...', '...')],
    'regalo_vacio': [('Your hands are empty.', '{Tienes|Tenés} las manos vacías.'), ('Give me what, exactly?', '¿Regalarme qué, exactamente?'), ('Air? How generous.', '¿Aire? Qué generosidad.')],
    'regalo_basta': [('That is enough for today, really.', 'Por hoy es suficiente, de verdad.'), ('I cannot accept more. Come back tomorrow.', 'No puedo aceptar más. {Vuelve|Volvé} mañana.'), ('Keep it, you have given me plenty.', '{Guárdalo|Guardalo}, ya me diste un montón.')],
    'regalo_feo': [('Is this an insult?', '¿Esto es un insulto?'), ('That stinks. Take it away.', 'Eso apesta. {Llévatelo|Llevátelo}.'), ('Would you eat this?', '¿{Tú|Vos} te comerías esto?')],
    'regalo_nada': [('Thanks, I guess.', 'Gracias, supongo.'), ('I will find some use for it.', 'Ya le voy a encontrar uso.'), ('Oh. One of these.', 'Ah. Uno de estos.')],
    'regalo_gusta': [('For me? Thank you!', '¿Para mí? ¡Gracias!'), ('I needed one of these.', 'Justo me hacía falta.'), ('You are kind, %s.', 'Qué buen gesto, %s.')],
    'regalo_encanta': [('I have never been given anything like this!', '¡Nunca me habían regalado algo así!'), ('This is worth more than my house!', '¡Esto vale más que mi casa!'), ('I will never forget this, %s.', 'No me voy a olvidar nunca de esto, %s.')],
    'sigue_no': [('I do not know you well enough to leave with you.', 'No te conozco tanto como para irme {contigo|con vos}.'), ('My place is here.', 'Mi lugar está acá.'), ('Maybe when I trust you more.', 'Tal vez cuando te tenga más confianza.')],
    'sigue_muchos': [('You already have enough company.', 'Ya {tienes|tenés} bastante compañía.'), ('Too many of us. Send someone home first.', 'Somos muchos. {Manda|Mandá} a alguien a su casa primero.'), ('I do not travel in crowds.', 'No viajo en montón.')],
    'sigue_si': [('I am with you.', 'Voy {contigo|con vos}.'), ('Lead the way, %s.', '{Guía|Guiá} el camino, %s.'), ('I was tired of being here anyway.', 'Igual ya me aburría de estar acá.')],
    'espera': [('I will wait here.', 'Te espero acá.'), ('Do not take long.', 'No tardes.'), ('I am not moving.', 'De acá no me muevo.')],
    'casa': [('See you, %s. Take care.', 'Nos vemos, %s. {Cuídate|Cuidate}.'), ('Home at last.', 'Por fin a casa.'), ('It was good traveling with you.', 'Fue lindo viajar {contigo|con vos}.')],
    'algo_mas': [('Anything else?', '¿Algo más?'), ('Tell me.', '{Dime|Decime}.'), ('I am listening.', 'Te escucho.')],
    'pregunta': [('Ask. If I know, I will tell you.', '{Pregunta|Preguntá}. Si sé, te digo.'), ('Let us see.', 'A ver.'), ('What do you want to know?', '¿Qué {quieres|querés} saber?')],
    'buscas': [('What are you looking for?', '¿Qué {buscas|buscás}?'), ('I know these streets by heart.', 'Me sé estas calles de memoria.'), ('Tell me where and I will point you there.', '{Dime|Decime} a dónde y te marco el camino.')],
    'donde': [('%1$s is %2$s, some %3$s steps away.', '%1$s queda %2$s, a unos %3$s pasos.'), ('%1$s? Walk %2$s, about %3$s steps.', '%1$s: {camina|caminá} %2$s, unos %3$s pasos.'), ('%1$s... yes: %2$s, %3$s steps at most.', '%1$s... sí: %2$s, %3$s pasos como mucho.')],
    'adios': [('Take care.', '{Cuídate|Cuidate}.'), ('See you around.', 'Nos vemos.'), ('May the road be kind.', 'Que el camino te sea leve.')],
    'saludo_herido': [('You are bleeding! Sit down before you fall.', '¡Te {estás|estás} desangrando! {Siéntate|Sentate} antes de caerte.'), ('By all the gods, what happened to you?', 'Por todos los dioses, ¿qué te pasó?'), ('With that wound you should not be standing.', 'Con esa herida no {deberías|deberías} estar de pie.')],
    'saludo_hace_mucho': [('%s! I had already given you up for lost.', '¡%s! Ya te daba por perdido el rastro.'), ('How many days without seeing you!', '¡Cuántos días sin verte!'), ('Look who came back.', '{Mira|Mirá} quién volvió.')],
    'saludo_noche': [('At this hour? It must be important.', '¿A esta hora? Debe ser importante.'), ('Speak softly, half the street is asleep.', '{Habla|Hablá} bajo, que media calle duerme.'), ('Nights are long here. What do you need?', 'Las noches son largas acá. ¿Qué {necesitas|necesitás}?')],
    'saludo_lluvia': [('Get under the roof, you are soaked.', '{Ponte|Ponete} abajo del techo, que te {empapas|empapás}.'), ('Nice weather for the frogs.', 'Lindo tiempo para las ranas.'), ('My knees said it was going to rain.', 'Mis rodillas ya habían avisado que llovía.')],
    'saludo_roto': [('Watch your step, there is rubble everywhere.', '{Cuidado|Cuidado} dónde {pisas|pisás}, está todo roto.'), ('Look how they left the city.', '{Mira|Mirá} cómo dejaron la ciudad.'), ('We are still picking up stones.', 'Todavía estamos juntando piedras.')],
    'saludo_paisano': [('One of ours! It is not every day.', '¡Alguien de los nuestros! No pasa todos los días.'), ('Blood recognizes blood. Welcome.', 'La sangre reconoce a la sangre. Te doy la bienvenida.'), ('You have the look of my people.', '{Tienes|Tenés} la mirada de mi gente.')],
    'saludo_favor': [('Did you get what I asked for?', '¿Conseguiste lo que te pedí?'), ('Tell me you have good news.', '{Dime|Decime} que {traes|traés} buenas noticias.'), ('I have been waiting for you.', 'Te estaba esperando.')],
    'saludo_regalo': [('I saved something for you. Take it.', 'Te guardé algo. {Toma|Tomá}.'), ('I saw this and thought of you.', 'Vi esto y me acordé de {ti|vos}.'), ('Do not argue: it is yours.', 'No {discutas|discutas}: es tuyo.')],
    'soy.vecino': [('My name is %s. I was born two streets from here and I hope to die just as close.', 'Me llamo %s. Nací a dos calles de acá y espero morirme igual de cerca.'), ('%s, at your service. I do what everyone does: work and complain.', '%s, para servirte. Hago lo que hacen todos: trabajar y quejarme.'), ('I am %s. If something is lost in this street, they come and ask me.', 'Soy %s. Si se pierde algo en esta calle, me vienen a preguntar a mí.')],
    'soy.guardia': [('%s, of the guard. While I am standing, you can sleep.', '%s, de la guardia. Mientras yo esté de pie, {puedes|podés} dormir.'), ('I am %s. I look after this street and whoever walks on it.', 'Soy %s. Cuido esta calle y a quien la camina.'), ('They call me %s. My mother wanted me to bake bread.', 'Me dicen %s. Mi madre quería que hiciera pan.')],
    'soy.arquero': [('%s. I live up there. I come down for soup.', '%s. Vivo ahí arriba. Bajo por la sopa.'), ('I am %s, and I can tell you how many buttons you are missing.', 'Soy %s, y te puedo decir cuántos botones te faltan.'), ('My name is %s. The tower is mine, or I am the tower\'s.', 'Me llamo %s. La torre es mía, o yo soy de la torre.')],
    'soy.medico': [('%s. I sew people. Clothes too, but I charge more.', '%s. Coso gente. Ropa también, pero cobro más.'), ('I am %s. If you wake up and see my face, things went well.', 'Soy %s. Si te {despiertas|despertás} y {ves|ves} mi cara, salió bien.'), ('%s, healer. I ask questions first and cure later.', '%s. Primero pregunto, después curo.')],
    'soy.constructor': [('%s. If it does not fall, I made it.', '%s. Si no se cae, lo hice yo.'), ('I am %s. Others break, I put it back together. We both have work for a while.', 'Soy %s. Otros rompen, yo armo. Tenemos trabajo para rato los dos.'), ('My name is %s. Half the walls you see passed through these hands.', 'Me llamo %s. La mitad de las paredes que {ves|ves} pasaron por estas manos.')],
    'opinas.odio': [('That I would sleep better if you did not exist.', 'Que dormiría mejor si no existieras.'), ('Nothing that can be said in front of children.', 'Nada que se pueda decir delante de los chicos.'), ('Do you really want to know?', '¿De verdad {quieres|querés} saberlo?')],
    'opinas.mal': [('I do not trust you. Give me reasons to change my mind.', 'No me fío. {Dame|Dame} motivos para cambiar de idea.'), ('That you bring trouble.', 'Que {traes|traés} problemas.'), ('I still have not decided how much I dislike you.', 'Todavía no decidí cuánto me {disgustas|disgustás}.')],
    'opinas.nuevo': [('I barely know you. Ask me again in a while.', 'Casi no te conozco. {Pregúntame|Preguntame} más adelante.'), ('You walk like someone who has slept outdoors.', '{Caminas|Caminás} como alguien que durmió a la intemperie.'), ('You greeted me. That is already something.', 'Me saludaste. Ya es algo.')],
    'opinas.conocido': [('You are all right. You could come by more often.', 'Me {caes|caés} bien. {Podrías|Podrías} pasar más seguido.'), ('That behind all that armor there is someone decent.', 'Que atrás de tanto fierro hay alguien decente.'), ('People ask me about you, and I speak well.', 'Me preguntan por {ti|vos}, y hablo bien.')],
    'opinas.amigo': [('That I am lucky you passed through here.', 'Que tuve suerte de que pasaras por acá.'), ('I would lend you money. And I do not lend money to anyone.', 'Te prestaría plata. Y yo no le presto a nadie.'), ('If one day you are missing, I will be the one who goes out to look for you.', 'Si un día {faltas|faltás}, te salgo a buscar yo.')],
    'opinas.intimo': [('You are family. And there is nothing more to say.', '{Eres|Sos} familia. Y no hay más que decir.'), ('That I would open the door to you even if the whole kingdom came after you.', 'Que te abriría la puerta aunque te persiguiera el reino entero.'), ('Do not make me say it out loud.', 'No me {hagas|hagas} decirlo en voz alta.')],
    'familia.hermano': [('%1$s is my sibling. We shared a bed, soup and chickenpox.', 'Me crié con %1$s: llevamos la misma sangre. Compartimos cama, sopa y varicela.'), ('%1$s and I have the same nose and the same temper.', '%1$s y yo tenemos la misma nariz y el mismo mal genio.'), ('Of my blood, only %1$s remains. We fight every Sunday.', 'De mi sangre me queda %1$s. Peleamos todos los domingos.')],
    'familia.pareja': [('%1$s is the love of my life. Do not tell anyone, we have a reputation.', '%1$s es el amor de mi vida. No lo {cuentes|cuentes}, que tenemos una reputación.'), ('I live with %1$s. One of us snores and we do not agree on which.', 'Vivo con %1$s. Alguien de los dos ronca, y no nos ponemos de acuerdo.'), ('I met %1$s in the rain. It was not romantic: we were fighting over the same roof.', 'Conocí a %1$s bajo la lluvia. No fue romántico: peleábamos por el mismo techo.')],
    'familia.amigo': [('Family, no. But %1$s would give me an arm, and has only two.', 'Familia, no. Pero %1$s me daría un brazo, y tiene solo dos.'), ('%1$s knows all my secrets. That is why I am nice to them.', '%1$s sabe todos mis secretos. Por eso le trato tan bien.'), ('%1$s and I grew up stealing apples. Do not tell the guard.', '%1$s y yo crecimos robando manzanas. No le {digas|digas} a la guardia.')],
    'familia.rival': [('I do not know about family, but I do have an enemy: %1$s. Owes me a chicken.', 'Familia no sé, pero enemistad tengo una: %1$s. Me debe una gallina.'), ('If you see %1$s, say I send no greetings.', 'Si {ves|ves} a %1$s, {dile|decile} que no le mando saludos.'), ('%1$s says I sing badly. %1$s has no ears, I say.', '%1$s dice que canto mal. Yo digo que %1$s no tiene oído.')],
    'familia.nadie': [('No one. The war was very thorough.', 'Nadie. La guerra fue muy prolija.'), ('The whole street is my family, although some do not know it.', 'Toda la calle es mi familia, aunque algunos no lo saben.'), ('It is just me. And a plant.', 'Yo, nada más. Y una planta.')],
    'luto': [('They killed %s. Do not ask me to talk about something else.', 'Mataron a %s. No me {pidas|pidas} que hable de otra cosa.'), ('Today I set the table for two. I forgot that %s is no longer here.', 'Hoy puse la mesa para dos. Me olvidé de que %s ya no está.'), ('%s should be here. That is all I can think about.', '%s tendría que estar acá. No puedo pensar en nada más.')],
    'favor_no': [('For now I am managing. Thank you for asking.', 'Por ahora me arreglo. Gracias por preguntar.'), ('Not today. But I like that you offered.', 'Hoy no. Pero me gusta que te ofrezcas.'), ('Come by tomorrow, something always breaks.', '{Pasa|Pasá} mañana, siempre se rompe algo.')],
    'favor_gracias': [('You are saving me. There is no hurry, but do hurry.', 'Me {salvas|salvás}. No hay apuro, pero {apúrate|apurate}.'), ('I will be here. I am not going anywhere.', 'Voy a estar acá. No me voy a ningún lado.'), ('I knew I could ask you.', 'Sabía que te lo podía pedir.')],
    'favor_despues': [('It is all right. I will manage somehow.', 'Está bien. Ya me las voy a arreglar.'), ('It was worth a try.', 'Valía la pena intentar.'), ('If you change your mind, you know where I am.', 'Si {cambias|cambiás} de idea, ya {sabes|sabés} dónde estoy.')],
    'favor_listo': [('You did it! Take this, and do not argue.', '¡Lo conseguiste! {Toma|Tomá} esto, y no me {discutas|discutas}.'), ('I did not think you would come back. Here, you earned it.', 'No pensé que fueras a volver. {Toma|Tomá}, te lo ganaste.'), ('If everyone were like you, the gods would not have fallen.', 'Si todos fueran así, los dioses no se caían.')],
    'curado': [('Done. Try to keep the blood inside.', 'Listo. {Trata|Tratá} de que la sangre quede adentro.'), ('It will itch. That means it works.', 'Va a picar. Quiere decir que funciona.'), ('Good as new. Well, as good as before.', 'Como nuevo todo. Bueno, como antes.')],
    'curar_espera': [('I just healed you. Medicine is not water.', 'Recién te curé. El remedio no es agua.'), ('Your body needs to rest. Come back in a while.', 'El cuerpo tiene que descansar. {Vuelve|Volvé} en un rato.'), ('Another dose and you will see colors. Wait.', 'Otra dosis y vas a ver colores. {Espera|Esperá}.')],
    'a_ver': [('Let us see, surprise me.', 'A ver, {sorpréndeme|sorprendeme}.'), ('If it is bad, I charge.', 'Si es malo, te cobro.'), ('I am all ears.', 'Soy todo oídos.')],
    'chiste_viejo': [('You already told me that one.', 'Ese ya me lo contaste.'), ('Again? It did not improve.', '¿Otra vez? No mejoró.'), ('I laughed the first time. Once.', 'Me reí la primera vez. Una.')],
    'perdon_si': [('It takes courage to come and say it. Let us start over.', 'Hay que tener coraje para venir a decirlo. Empecemos de nuevo.'), ('I do not forget. But I listen.', 'No me olvido. Pero te escucho.'), ('All right. Do not make me regret it.', 'Está bien. No me {hagas|hagas} arrepentir.')],
    'perdon_no': [('Words are cheap.', 'Las palabras son baratas.'), ('Not yet.', 'Todavía no.'), ('Tell it to those who are no longer here.', '{Díselo|Decíselo} a los que ya no están.')],
    'te_hice.theft': [('I saw you with your hands in what is not yours.', 'Te vi con las manos en lo ajeno.'), ('You steal. Here that is not forgotten overnight.', '{Robas|Robás}. Acá eso no se olvida de un día para el otro.'), ('Return what you took and we will talk.', '{Devuelve|Devolvé} lo que te llevaste y hablamos.')],
    'te_hice.assault': [('You raised your hand against one of ours.', 'Le levantaste la mano a alguien de los nuestros.'), ('Still hurts, if you are wondering.', 'Todavía duele, por si te lo {preguntas|preguntás}.'), ('You hit first and ask later.', 'Primero {pegas|pegás} y después {preguntas|preguntás}.')],
    'te_hice.murder': [('You killed. There is no gift that covers that.', 'Mataste. No hay regalo que tape eso.'), ('There is an empty chair because of you.', 'Hay una silla vacía por tu culpa.'), ('You know it well. We all know it.', 'Lo {sabes|sabés} bien. Lo sabemos todos.')],
    'te_hice.fama': [('To me, nothing. But I hear what they say about you.', 'A mí, nada. Pero escucho lo que dicen de {ti|vos}.'), ('Your name reached here before you, and it did not come alone.', 'Tu nombre llegó antes que {tú|vos}, y no llegó bien.'), ('The guards talk. I listen.', 'Los guardias hablan. Yo escucho.')],
    'paso_mal': [('Do not come any closer.', 'No te {acerques|acerques} más.'), ('There goes that one again.', 'Ahí va de nuevo.'), ('Hide the silver.', '{Escondan|Escondan} la platería.')],
    'paso_nuevo': [('Good day.', 'Buenas.'), ('New around here?', '¿Cara nueva por acá?'), ('Mind the puddles.', 'Ojo con los charcos.')],
    'paso_amigo': [('%s! Always in a hurry.', '¡%s! Siempre con apuro.'), ('Look who it is!', '¡{Mira|Mirá} quién es!'), ('Come by for soup one of these days!', '¡{Pasa|Pasá} a tomar sopa un día de estos!')],
    'paso_herido': [('Someone call a healer!', '¡Que alguien llame a un médico!'), ('That wound looks bad.', 'Esa herida tiene mala pinta.'), ('You are staining the street!', '¡Me {manchas|manchás} la calle!')],
    'paso_noche': [('Go to sleep, it is late.', '{Vete|Andá} a dormir, que es tarde.'), ('Who goes there?', '¿Quién anda ahí?'), ('Bad hour to be walking.', 'Mala hora para andar caminando.')],
    'entre_bien': [('Is that %s?', '¿Quién es? ¿%s?'), ('Yes. They say good things.', 'Sí. Dicen que es buena gente.'), ('And with that hair.', 'Y con ese pelo.')],
    'entre_mal': [('Do not look. It is %s.', 'No {mires|mires}. Es %s.'), ('The one from the thing?', '¿Por lo de aquella vez?'), ('Shh. Keep walking.', 'Shh. {Sigue|Seguí} caminando.')],
    'reino.pater_1': [('We are the ones who stayed on the ground when Pater closed the sky. We ring the bells so that he does not forget us.', 'Somos los que quedamos en tierra cuando Páter cerró el cielo. Tocamos las campanas para que no se olvide.'), ('Men and angels live here under the same roof. Demons do not get past the gate: the guard does not even ask.', 'Acá viven humanos y ángeles bajo el mismo techo. Los demonios no pasan de la puerta: la guardia ni pregunta.'), ('The castle came first, then the cathedral, and we came last, looking for a wall to lean on.', 'Primero estuvo el castillo, después la catedral, y al final llegamos nosotros, buscando una pared donde apoyarnos.')],
    'reino.pater_2': [('Those of us with wings came up here so as not to see the ground burn.', 'Los que tenemos alas subimos acá para no ver arder el suelo.'), ('Every arch has its twin. If you find one alone, tell the builders.', 'Cada arco tiene su gemelo. Si {encuentras|encontrás} uno solo, {avísales|avisales} a los constructores.'), ('We are few and we know each other\'s footsteps. Yours, for example, sound like the ground.', 'Somos pocos y nos conocemos por los pasos. Los tuyos, por ejemplo, suenan a tierra.')],
    'reino.filis': [('Filis did not take sides in the war. She planted trees, and the armies went around them.', 'Filis no eligió bando en la guerra. Plantó árboles, y los ejércitos los rodearon.'), ('Everyone fits here, as long as they wipe their feet.', 'Acá entra cualquiera, mientras se limpie los pies.'), ('The pagoda has as many floors as days it took us to forgive.', 'La pagoda tiene tantos pisos como días tardamos en perdonar.')],
    'reino.deiros_1': [('We follow the one who asked why. That is enough for the angels to want us dead.', 'Seguimos al que preguntó por qué. Con eso alcanza para que los ángeles nos quieran muertos.'), ('The pyramids are older than any god. We only sweep the sand.', 'Las pirámides son más viejas que cualquier dios. Nosotros barremos la arena, nada más.'), ('Whoever gives water here has brothers for life. Whoever steals it has until sunset.', 'Acá, quien da agua tiene hermanos para siempre. Quien la roba, tiene hasta que baje el sol.')],
    'reino.deiros_2': [('We live near the fire so as not to forget who fell into it.', 'Vivimos cerca del fuego para no olvidarnos de quién cayó en él.'), ('Demons, men and giants. The only ones who do not fit are those with feathers.', 'Demonios, humanos y gigantes. Los únicos que no entran son los que tienen plumas.'), ('There is a corpse with a lance through it, larger than a mountain. We come from there.', 'Hay un cadáver atravesado por una lanza, más grande que una montaña. Nosotros venimos de ahí.')],
    'reino.luna': [('The moon was on the side of the losers. She still is, and so are we.', 'La luna estuvo del lado de los que perdieron. Sigue ahí, y nosotros también.'), ('We build looking up. That is why everything has domes.', 'Construimos mirando para arriba. Por eso todo tiene cúpula.'), ('By day we lower our voices. By night, nobody lowers anything.', 'De día bajamos la voz. De noche no baja nada nadie.')],
    'reino.meidris_1': [('First was the oak, then the shade, and only then us.', 'Primero estuvo el roble, después la sombra, y recién ahí nosotros.'), ('Meidris made the beasts and then made us to keep them company.', 'Meidris hizo a las bestias, y después nos hizo a nosotros para que tuvieran compañía.'), ('The wall is made of trunks that fell on their own. It took us ninety years.', 'La empalizada es de troncos que se cayeron solos. Tardamos noventa años.')],
    'reino.meidris_2': [('My people were already old when the gods argued for the first time.', 'Mi gente ya era vieja cuando los dioses discutieron por primera vez.'), ('We do not build houses: we ask the trees for them.', 'No construimos casas: se las pedimos a los árboles.'), ('Men come, ask how long it takes, and leave. That is the whole history of men.', 'Los humanos vienen, preguntan cuánto falta y se van. Esa es toda la historia de los humanos.')],
    'reino.hereje': [('Those who were left over from every side came here. We were left over together.', 'Acá vino a parar lo que sobraba de cada bando. Sobramos juntos.'), ('No gods, no kings. There is a boss, but we shout at him.', 'Sin dioses y sin reyes. Hay un jefe, pero le gritamos.'), ('Every other kingdom swore to burn us. We keep the ashes of their flags.', 'Todos los demás reinos juraron quemarnos. Guardamos las cenizas de sus banderas.')],
    'reino.tempo': [('We have no city yet. Or we already had it.', 'Todavía no tenemos ciudad. O ya la tuvimos.'), ('Tempo is not late. You are early.', 'Tempo no llega tarde. {Tú|Vos} {llegaste|llegaste} temprano.'), ('I will tell you about it yesterday.', 'Te lo cuento ayer.')],
    'charla.amable': [('Have you eaten today? You look thin.', '¿{Comiste|Comiste} hoy? Te veo flojo.'), ('If you need a roof, ask around. Someone will help.', 'Si {necesitas|necesitás} techo, {pregunta|preguntá}. Alguien te va a ayudar.'), ('People here are good. Almost all of them.', 'La gente de acá es buena. Casi toda.')],
    'charla.grunon': [('Everything was better before the gods fell.', 'Todo era mejor antes de que cayeran los dioses.'), ('My back hurts, the roof leaks, and now you.', 'Me duele la espalda, gotea el techo, y ahora {tú|vos}.'), ('Do not step on the crops.', 'No me pises los cultivos.')],
    'charla.timido': [('I... do not talk to many people.', 'Yo... no hablo con mucha gente.'), ('I heard noises last night. I did not go out.', 'Anoche escuché ruidos. No salí.'), ('Sorry, were you talking to me?', 'Perdón, ¿me {hablabas|hablabas} a mí?')],
    'charla.codicioso': [('Do you know what a gravitite ingot costs?', '¿{Sabes|Sabés} cuánto vale un poco de gravitite?'), ('There are locked chests around here... I said nothing.', 'Hay cofres cerrados por acá... Yo no dije nada.'), ('A gift now and then never hurt anybody.', 'Un regalito de vez en cuando no le hace mal a nadie.')],
    'charla.bromista': [('A guard told me not to laugh at him. So I laughed.', 'Un guardia me pidió que no me riera de él. Así que me reí.'), ('I once stole a kiss. They did not call the guards.', 'Una vez robé un beso. No llamaron a los guardias.'), ('Know why the archers never come down? The stairs.', '¿{Sabes|Sabés} por qué los arqueros no bajan nunca? Por las escaleras.')],
    'charla.curioso': [('Is it true that there is a door to hell?', '¿Es verdad que hay una puerta al infierno?'), ('What is beyond the walls? Tell me everything.', '¿Qué hay más allá de los muros? {Cuéntame|Contame} todo.'), ('Your gear, where did you get it?', 'Ese equipo, ¿de dónde lo sacaste?')],
    'charla.pater_1': [('Pater watches us from above. Or so the priests say.', 'Páter nos mira desde arriba. O eso dicen los sacerdotes.'), ('The bells ring for the ones who did not come back.', 'Las campanas suenan por los que no volvieron.'), ('In the cathedral nobody dares to speak loudly.', 'En la catedral nadie se anima a hablar fuerte.')],
    'charla.pater_2': [('Up here even the silence is made of marble.', 'Acá arriba hasta el silencio es de mármol.'), ('Do not look down. It is what everyone says.', 'No mires para abajo. Es lo que dicen todos.'), ('Without wings, mind the edges.', 'Si no {tienes|tenés} alas, cuidado con los bordes.')],
    'charla.filis': [('The petals fall and nobody sweeps them. It would be a sin.', 'Los pétalos caen y nadie los barre. Sería pecado.'), ('Filis paints the mornings. Look well.', 'Filis pinta las mañanas. {Mira|Mirá} bien.'), ('Tea first, problems later.', 'Primero el té, después los problemas.')],
    'charla.deiros_1': [('The sun here forgives nobody.', 'El sol de acá no perdona a nadie.'), ('The pyramids were here before the gods.', 'Las pirámides estaban antes que los dioses.'), ('Drink water, foreigner.', '{Toma|Tomá} agua, forastero.')],
    'charla.deiros_2': [('You get used to the heat. To the screams, no.', 'Al calor te {acostumbras|acostumbrás}. A los gritos, no.'), ('Deiros was an angel. Do not say it too loudly.', 'Deiros fue un ángel. No lo digas muy fuerte.'), ('The lava has a lovely color today.', 'Qué lindo color tiene la lava hoy.')],
    'charla.luna': [('We sleep by day. Speak softly.', 'De día dormimos. {Habla|Hablá} bajito.'), ('Luna does not shine: she watches.', 'Luna no brilla: vigila.'), ('Do not count the stars. They count you back.', 'No cuentes las estrellas. Ellas te cuentan a {ti|vos}.')],
    'charla.meidris_1': [('The forest listens. Ask before cutting.', 'El bosque escucha. {Pide|Pedí} permiso antes de talar.'), ('Meidris gives, if you know how to wait.', 'Meidris da, si {sabes|sabés} esperar.'), ('The bears here do not bite. Almost never.', 'Los osos de acá no muerden. Casi nunca.')],
    'charla.meidris_2': [('My great-grandmother planted that tree. It is still a child.', 'Mi bisabuela plantó ese árbol. Todavía es un niño.'), ('Humans are always in a hurry.', 'Los humanos siempre con apuro.'), ('The hippogryphs choose the rider, not the other way around.', 'Los hipogrifos eligen al jinete, no al revés.')],
    'charla.hereje': [('No gods here. We work.', 'Acá no hay dioses. Acá se trabaja.'), ('Praying never lit a fire.', 'Rezando nunca se prendió un fuego.'), ('If you see an altar, you know what to do.', 'Si {ves|ves} un altar, ya {sabes|sabés} qué hacer.')],
    'charla.tempo': [('We already had this conversation.', 'Esta charla ya la tuvimos.'), ('You are late. Or early.', '{Llegas|Llegás} tarde. O temprano.'), ('Tick, tock.', 'Tic, tac.')],
}


def spanish(text, voseo):
    text = re.sub(r'\{([^|{}]*)\|([^|{}]*)\}', lambda m: m.group(2 if voseo else 1), text)
    return text.split('|')[voseo] if '|' in text else text


texts = dict(UI)
for pool, lines in LINES.items():
    assert len(lines) == 3, pool
    for n, pair in enumerate(lines):
        texts[f'pa.habla.{pool}.{n}'] = pair
for topic, who, said, replies in TOPICS:
    texts[f'pa.habla.tema.{topic}'] = said
    assert len(replies) == 3, topic
    for n, (effect, reply, answer) in enumerate(replies):
        texts[f'pa.habla.tema.{topic}.r{n}'] = reply
        texts[f'pa.habla.tema.{topic}.a{n}'] = answer
for n, (who, item, count, why) in enumerate(FAVORS):
    texts[f'pa.habla.favor.{n}'] = why
for pool, lines in (('rumor', RUMORS), ('chiste', JOKES)):
    for n, pair in enumerate(lines):
        texts[f'pa.habla.{pool}.{n}'] = pair
for n, (who, *lines) in enumerate(EXCHANGES):
    for i, pair in enumerate(lines):
        texts[f'pa.habla.entre.{n}.{i}'] = pair
data = {'temas': [{'id': t[0], 'quien': t[1], 'efecto': [r[0] for r in t[3]]} for t in TOPICS],
        'favores': [{'quien': f[0], 'item': f[1], 'cantidad': f[2]} for f in FAVORS],
        'entre': [e[0] for e in EXCHANGES], 'rumores': len(RUMORS), 'chistes': len(JOKES)}
with open(os.path.join(LANG, '../../../data/tcorigenes/charlas.json'), 'w', encoding='utf8', newline='\n') as out:
    json.dump(data, out, indent=1)
for name in os.listdir(LANG):
    path = os.path.join(LANG, name)
    raw = open(path, encoding='utf8', newline='').read()
    nl = '\r\n' if '\r\n' in raw else '\n'
    ours = re.compile(r'^\s*"(pa\.(habla|crimen|robo|fama|caracter|pueblo|animo|cofre|alarma|hechizo|ballesta|robado|revision)\.[^"]*|block\.tcorigenes\.heavy_crossbow_\w+|entity\.tcorigenes\.(heavy|spell)_bolt)":')
    rows = [row.rstrip().rstrip(',') for row in raw.split(nl) if row.strip() not in ('', '{', '}') and not ours.match(row)]
    for key, (en, es) in texts.items():
        value = en if name == 'en_us.json' else spanish(es, name[:5] in VOSEO)
        assert '{' not in value and '|' not in value and value.count('%') == en.count('%'), (key, value)
        rows.append(f'  {json.dumps(key)}: {json.dumps(value, ensure_ascii=False)}')
    out = '{' + nl + (',' + nl).join(rows) + nl + '}' + nl
    before, after = json.loads(raw), json.loads(out)
    assert all(ours.match(f'"{k}":') or after.get(k) == v for k, v in before.items()), name
    open(path, 'w', encoding='utf8', newline='').write(out)
print(len(texts), 'claves en', len(os.listdir(LANG)), 'idiomas')
