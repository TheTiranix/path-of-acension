"""Textos del trato con los habitantes (faction.social). Escribe las claves en los 8 idiomas. {tu|vos}: forma con tuteo | con voseo. %s = el jugador."""
import json, os, re

LANG = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/tcorigenes/lang')
VOSEO = ('es_ar', 'es_uy')

UI = {
    'pa.fama.cambio': ('Your reputation with %s is now %s', 'Tu reputación con %s ahora es %s'),
    'pa.crimen.guardia': ('%s saw what you did!', '¡%s vio lo que hiciste!'),
    'pa.crimen.valiente': ('%s saw you and is coming for you!', '¡%s te vio y viene por {ti|vos}!'),
    'pa.crimen.miedoso': ('%s saw you and is running for help!', '¡%s te vio y corre a pedir ayuda!'),
    'pa.crimen.aviso': ('%s told the guards what you did', '%s les contó a los guardias lo que hiciste'),
    'pa.crimen.secreto': ('The only witness is dead. Nobody will know', 'El único testigo está muerto. Nadie se va a enterar'),
    'pa.crimen.nadie': ('Nobody saw it', 'Nadie lo vio'),
    'pa.habla.titulo': ('Talk', 'Charla'),
    'pa.habla.guardia': ('Guard of %2$s · %1$s', 'Guardia de %2$s · %1$s'),
    'pa.habla.vecino': ('Villager of %2$s · %1$s', 'Habitante de %2$s · %1$s'),
    'pa.habla.medico': ('Healer of %2$s · %1$s', 'Médico de %2$s · %1$s'),
    'pa.habla.constructor': ('Builder of %2$s · %1$s', 'Constructor de %2$s · %1$s'),
    'pa.habla.caracter': ('Personality: %s', 'Carácter: %s'),
    'pa.habla.vinculo': ('Bond: %s', 'Vínculo: %s'),
    'pa.habla.fama': ('Reputation: %s', 'Reputación: %s'),
    'pa.habla.recuerda.theft': ('Remembers that you stole', 'Recuerda que robaste'),
    'pa.habla.recuerda.assault': ('Remembers that you hit someone', 'Recuerda que golpeaste a alguien'),
    'pa.habla.recuerda.murder': ('Remembers that you killed someone', 'Recuerda que mataste a alguien'),
    'pa.habla.btn.charlar': ('Chat', 'Charlar'),
    'pa.habla.btn.bromear': ('Joke', 'Bromear'),
    'pa.habla.btn.regalar': ('Give', 'Regalar'),
    'pa.habla.btn.seguime': ('Follow me', '{Sígueme|Seguime}'),
    'pa.habla.btn.espera': ('Wait', '{Espera|Esperá}'),
    'pa.habla.btn.casa': ('Go home', 'A tu casa'),
    'pa.habla.btn.chau': ('Bye', 'Chau'),
    'pa.caracter.amable': ('kind', 'amable'), 'pa.caracter.grunon': ('grumpy', 'gruñón'), 'pa.caracter.timido': ('shy', 'tímido'),
    'pa.caracter.codicioso': ('greedy', 'codicioso'), 'pa.caracter.bromista': ('joker', 'bromista'), 'pa.caracter.curioso': ('curious', 'curioso'),
    'pa.pueblo.human': ('Human', 'Humano'), 'pa.pueblo.angel': ('Angel', 'Ángel'), 'pa.pueblo.elf': ('Elf', 'Elfo'),
    'pa.pueblo.demon': ('Demon', 'Demonio'), 'pa.pueblo.giant': ('Giant', 'Gigante'),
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
for name in os.listdir(LANG):
    path = os.path.join(LANG, name)
    raw = open(path, encoding='utf8', newline='').read()
    nl = '\r\n' if '\r\n' in raw else '\n'
    ours = re.compile(r'^\s*"(pa\.(habla|crimen|robo|fama|caracter|pueblo)\.[^"]*)":')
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
