// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.gui;

import com.tcorigenes.tcorigenes.ability.client.AbilityKeyBindings;
import com.tcorigenes.tcorigenes.core.PercentTiers;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.Tr;
import com.tcorigenes.tcorigenes.playerclass.PlayerClass;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

/** Textos e iconos de las pantallas de eleccion de raza y clase. Solo cliente: los numeros de aca
 *  documentan lo que ya aplican RaceAttributeManager / ClassAttributeManager / ModEvents; si se
 *  cambia un balance alla, hay que actualizarlo aca tambien. */
public final class OriginInfo {
    private OriginInfo() {
    }

    public static ResourceLocation icon(Race race) {
        String name = switch (race) {
            case HUMANO -> "humano";
            case HEREJE -> "hereje";
            case DEVOTO -> "devoto";
            case DEMONIO -> "demonio";
            case ANGEL -> "angel";
            case SIERVO_DE_LA_LUNA -> "siervo";
            case ENDER_WARRIOR -> "ender";
            case MALNACIDO -> "malnacido";
            case STONE_GIANT -> "stone_giant";
            case AUTOMATA -> "automata";
            case RATA -> "rata";
        };
        return new ResourceLocation("tcorigenes", "textures/gui/origin/" + name + ".png");
    }

    public static ResourceLocation icon(PlayerClass playerClass) {
        String name = switch (playerClass) {
            case RITUALISTA_ARCANO -> "ritualista";
            case BERSERKER -> "berserker";
            case GUERRERO_ANIMA -> "anima";
            case ESCUDERO -> "escudero";
            case ARQUERO -> "arquero";
            default -> "humano";
        };
        return new ResourceLocation("tcorigenes", "textures/gui/origin/" + name + ".png");
    }

    // ------------------------------------------------------------------ lineas
    private static Component plus(String text) {
        return line("+ ", 0x6FA35A, text, 0xDDD0C8);
    }

    private static Component minus(String text) {
        return line("- ", 0xC0392B, text, 0xDDD0C8);
    }

    private static Component note(String text) {
        return line("* ", 0xC9A24A, text, 0xD9C58A);
    }

    private static Component line(String mark, int markColor, String text, int textColor) {
        MutableComponent c = Component.literal(mark).withStyle(Style.EMPTY.withColor(markColor).withBold(true));
        text = text.replace("(J)", "(" + AbilityKeyBindings.ACTIVATE_RACIAL.getTranslatedKeyMessage().getString() + ")"); // la que tenga puesta el jugador
        c.append(Component.literal(text).withStyle(Style.EMPTY.withColor(textColor)));
        // los porcentajes de raza y clase se aplican despues de sumar los demas (PercentTiers)
        return text.matches("(?s).*[+-]\\d+([.,]\\d+)?%.*") ? c.append(" ").append(PercentTiers.label(Operation.MULTIPLY_TOTAL)) : c;
    }

    // ------------------------------------------------------------------ razas
    public static String tagline(Race race) {
        return switch (race) {
            case HUMANO -> Tr.s("La raza neutra: sin favores, sin maldiciones.");
            case HEREJE -> Tr.s("Los dioses lo ignoran. Él aprendió a ver dónde duele.");
            case DEVOTO -> Tr.s("Criado bajo la mirada de los dioses creadores.");
            case DEMONIO -> Tr.s("Sangre de fuego y cuernos del inframundo.");
            case ANGEL -> Tr.s("Alas de luz caídas del paraíso.");
            case SIERVO_DE_LA_LUNA -> Tr.s("Sirve a Luna: la noche es su reino.");
            case ENDER_WARRIOR -> Tr.s("Un guerrero del vacío. El agua es su enemiga.");
            case MALNACIDO -> Tr.s("Nacido maldito, deforme y odiado por todos.");
            case STONE_GIANT -> Tr.s("Un coloso de piedra: lento, pero casi imparable.");
            case RATA -> Tr.s("Chica, rápida y despreciada. Sobrevive a todo lo que mata a los demás.");
            case AUTOMATA -> Tr.s("Un gigante de engranajes al servicio de Deiros. La magia no puede tocarlo.");
        };
    }

    public static List<Component> lines(Race race) {
        List<Component> l = new ArrayList<>();
        switch (race) {
            case HUMANO -> {
                l.add(note(Tr.s("Sin bonificaciones ni penalizaciones.")));
                l.add(note(Tr.s("No tiene el favor de ningún dios al empezar, pero tampoco tiene límites: puedes ganar el favor de cualquiera.")));
            }
            case HEREJE -> {
                l.add(plus(Tr.s("+5% de esquive.")));
                l.add(plus(Tr.s("+10% de velocidad de movimiento, de ataque y de carga de arcos.")));
                l.add(plus(Tr.s("Expertiz anatómica: cada 10 s ve una marca roja en un punto débil (3 s para acertarla). Golpearla hace +45% de daño y 5% del daño ignora la armadura.")));
                l.add(plus(Tr.s("Encantar cuesta 50% menos experiencia.")));
                l.add(minus(Tr.s("Los dioses lo ignoran: su favor nunca supera 0.")));
            }
            case DEVOTO -> {
                l.add(plus(Tr.s("+50% de curación recibida (de toda fuente).")));
                l.add(plus(Tr.s("+1 de Suerte.")));
                l.add(plus(Tr.s("Refleja 10% del daño recibido a quien lo ataca.")));
                l.add(plus(Tr.s("Empieza con el favor de los dioses creadores.")));
                l.add(plus(Tr.s("Recupera 1,5 de vida cada 2,5 s.")));
                l.add(note(Tr.s("Habilidad racial (J): Plegaria. Reza 5 s quieto y sin pelear, y al terminar gana Regeneración por 4 s, más fuerte cada 10 niveles. Recarga: 60 s.")));
            }
            case DEMONIO -> {
                l.add(plus(Tr.s("Inmune al fuego, la lava y el magma.")));
                l.add(plus(Tr.s("+5% de daño y +15% de resistencia al fuego elemental.")));
                l.add(plus(Tr.s("Cada golpe y cada proyectil suman 10% de daño de fuego.")));
                l.add(plus(Tr.s("7% de la armadura enemiga se ignora.")));
                l.add(plus(Tr.s("El calor extremo no lo afecta.")));
                l.add(note(Tr.s("Habilidad racial (J): onda de fuego de 7 bloques. Hace 4 de daño de fuego, más 0,8 por nivel. Recarga: 45 s.")));
                l.add(note(Tr.s("El único daño elemental de armas y armaduras que le funciona es el de fuego.")));
                l.add(minus(Tr.s("-40% de resistencia a la luz.")));
            }
            case ANGEL -> {
                l.add(plus(Tr.s("No recibe daño por caída y planea al caer.")));
                l.add(plus(Tr.s("+10% de resistencia a la luz.")));
                l.add(plus(Tr.s("Cada golpe y cada proyectil suman 10% de daño de luz.")));
                l.add(note(Tr.s("Habilidad racial (J): impulso con las alas que lo eleva y lo deja caer despacio. Recarga: 20 s.")));
                l.add(note(Tr.s("El único daño elemental de armas y armaduras que le funciona es el de luz.")));
                l.add(note(Tr.s("Alas visibles en el personaje.")));
            }
            case SIERVO_DE_LA_LUNA -> {
                l.add(plus(Tr.s("+10% de resistencia lunar.")));
                l.add(plus(Tr.s("Bajo la luna (de noche y a cielo abierto): +10% de daño, de poder de hechizos y de daño de proyectiles, +5% de velocidad de ataque y de carga, visión nocturna, regeneración de 3% de vida por segundo y 10% de daño lunar extra, también con proyectiles.")));
                l.add(plus(Tr.s("Puede guardar energía lunar en un colgante.")));
                l.add(note(Tr.s("Habilidad racial (J): sujeta 3 s a una criatura de su nivel o menor y la vuelve su sirviente. Puede tener 1, y 1 más cada 10 niveles. No sirve con jefes. Recarga: 30 s.")));
                l.add(note(Tr.s("Click derecho con la mano vacía en un sirviente: seguir, quedarse o atacar.")));
                l.add(note(Tr.s("El único daño elemental de armas y armaduras que le funciona es el lunar.")));
                l.add(minus(Tr.s("-20% de resistencia a la luz.")));
                l.add(minus(Tr.s("La cordura le baja bajo el sol y le sube bajo la luna.")));
                l.add(note(Tr.s("Antenas visibles en el personaje.")));
            }
            case ENDER_WARRIOR -> {
                l.add(plus(Tr.s("+10% de vida, +15% de resistencia al retroceso, +10% de resistencia ender.")));
                l.add(plus(Tr.s("+20% de esquive de proyectiles: al esquivar uno aparece unos bloques al costado o más atrás. +10% de alcance de ataque.")));
                l.add(plus(Tr.s("Es 0.5 bloques más alto. 5% de su daño se convierte en ender, también el de sus proyectiles.")));
                l.add(plus(Tr.s("Habilidad racial (J): teletransporte de 20 bloques hacia donde miras. Recarga: 4 min.")));
                l.add(plus(Tr.s("Los Endermans no se enfurecen al mirarlos.")));
                l.add(note(Tr.s("El único daño elemental de armas y armaduras que le funciona es el ender.")));
                l.add(minus(Tr.s("El agua le hace daño: nadar, la lluvia (20%, se reduce con armadura completa) y beber (4 de daño mágico) lo dañan. La sed siempre está llena.")));
                l.add(minus(Tr.s("-10% de velocidad de ataque y de carga. -20% de resistencia al agua. Pasa más hambre.")));
                l.add(note(Tr.s("Para nadar sin daño necesita: escafandra, pechera, pantalón, botas, guantes en ambas manos (o los del Aether) y un brazalete. La poción de Enzima Acuática también lo protege.")));
            }
            case MALNACIDO -> {
                l.add(plus(Tr.s("+10% de vida.")));
                l.add(plus(Tr.s("El veneno, el daño mágico y el Wither no lo dañan: lo curan.")));
                l.add(plus(Tr.s("No muere de hambre.")));
                l.add(note(Tr.s("Habilidad racial (J): golpe al piso que deja muy lentos por 3 s a todos los que estén a 6 bloques. Recarga: 20 s.")));
                l.add(minus(Tr.s("-20% de velocidad de ataque y de carga, -15% de velocidad de movimiento.")));
                l.add(minus(Tr.s("-35% de probabilidad de acertar los golpes.")));
                l.add(minus(Tr.s("-35% de daño con proyectiles y con magia.")));
                l.add(minus(Tr.s("Las facciones lo odian y su favor nunca supera 0.")));
                l.add(note(Tr.s("El Anillo de Purificación rompe la maldición: sin penalizaciones, +15% de daño y Regeneración II permanente.")));
            }
            case STONE_GIANT -> {
                l.add(plus(Tr.s("+20% de vida.")));
                l.add(plus(Tr.s("Recibe 5% menos de todo el daño.")));
                l.add(plus(Tr.s("25% más alto y ancho. 10% de su daño se convierte en tierra, también el de sus proyectiles.")));
                l.add(note(Tr.s("Habilidad racial (J): levanta el bloque que tiene enfrente y, al usarla otra vez, lo lanza. Recarga: 15 s.")));
                l.add(note(Tr.s("El único daño elemental de armas y armaduras que le funciona es el de tierra.")));
                l.add(minus(Tr.s("-10% de velocidad de movimiento, de ataque y de carga.")));
            }
            case RATA -> {
                l.add(plus(Tr.s("+10% de velocidad de ataque. El 20% de su daño se convierte en natural, también el de sus proyectiles.")));
                l.add(plus(Tr.s("Inmune al veneno, al Wither y al hambre de la comida podrida.")));
                l.add(plus(Tr.s("Mide un bloque y es muy flaca: entra por cualquier agujero. Trepa 50% más rápido, se arrastra 300% más rápido, agachada pierde 40% de velocidad en vez de 70% y recibe 40% menos daño por caída.")));
                l.add(plus(Tr.s("Le da 65% menos hambre y sed, y tiene el doble de estamina.")));
                l.add(plus(Tr.s("+10 de sigilo, y el que gana después le rinde 50% más, hasta 200 (las demás razas, hasta 100). La ven desde 20% menos lejos.")));
                l.add(plus(Tr.s("Frena una alarma con 2 aciertos en vez de 3, y los guardias tardan 30% más en sospechar.")));
                l.add(minus(Tr.s("-60% de vida, -20% de daño y -20% de alcance.")));
                l.add(minus(Tr.s("Los carnívoros grandes (tigres, osos, cocodrilos) la ven como presa y la atacan.")));
                l.add(minus(Tr.s("Su fuerza llega a 50, como la de un Ritualista: no puede con armas ni armaduras pesadas.")));
                l.add(minus(Tr.s("En los reinos le tienen desconfianza: no la atacan por eso, pero hasta que se la gane ni la curan ni la defienden de los monstruos.")));
            }
            case AUTOMATA -> {
                l.add(plus(Tr.s("+10% de vida, +10% de daño.")));
                l.add(note(Tr.s("No tiene hambre, sed ni cansancio: anda con una batería (la barra debajo de la vida). Se recarga con carbón o algo mejor (click derecho) o con agua electronizada: F mirando agua la electroniza, F otra vez y la toma. Vacía, no corre y va 40% más lento.")));
                l.add(plus(Tr.s("Rompe cualquier bloque 25% más rápido, y 30% más todavía con la Meka-Tool.")));
                l.add(plus(Tr.s("+25% de resistencia a tierra y aire. Cada golpe y cada proyectil suman 10% de daño de aire y 10% de daño eléctrico: arranca con dos elementos.")));
                l.add(plus(Tr.s("Habilidad racial (J, recarga 60 s, gasta batería): 20 s de +50% de su daño de aire y eléctrico y -35% de velocidad. Se cubre de rayos y electrocuta a los enemigos que tenga cerca.")));
                l.add(plus(Tr.s("Con la habilidad activa cada golpe electrocuta, y la mitad lanza al enemigo por el aire (daño de caída y 1 s paralizado).")));
                l.add(plus(Tr.s("El MekaSuit lo protege 50% más. Con el arco eléctrico y el desensamblador atómico hace 25% más de daño y tensa y golpea 25% más rápido.")));
                l.add(note(Tr.s("El único daño elemental de armas y armaduras que le funciona es el de aire y el eléctrico.")));
                l.add(plus(Tr.s("Empieza con mucho favor de Deiros: es su sirviente.")));
                l.add(minus(Tr.s("-10% de velocidad. -40% de resistencia a fuego y agua elemental.")));
                l.add(minus(Tr.s("Prohibido usar magia: poder de hechizo en 0.")));
                l.add(note(Tr.s("25% más alto y ancho, de color gris, con engranajes negros con luces de neón.")));
            }
        }
        return l;
    }

    // ----------------------------------------------------------------- clases
    public static String tagline(PlayerClass playerClass) {
        return switch (playerClass) {
            case RITUALISTA_ARCANO -> Tr.s("Maestro de la magia y los rituales.");
            case BERSERKER -> Tr.s("Furia y sangre en el cuerpo a cuerpo.");
            case GUERRERO_ANIMA -> Tr.s("Un solo arma, un solo espíritu.");
            case ESCUDERO -> Tr.s("Muro inquebrantable del grupo.");
            case ARQUERO -> Tr.s("Muerte a distancia, ojo de halcón.");
            default -> "";
        };
    }

    public static List<Component> lines(PlayerClass playerClass) {
        List<Component> l = new ArrayList<>();
        switch (playerClass) {
            case RITUALISTA_ARCANO -> {
                l.add(plus(Tr.s("Es la única clase con acceso pleno a la magia.")));
                l.add(note(Tr.s("Habilidad (G): Apoteosis. Durante 90 s sus hechizos son 35% más fuertes y se lanzan 20% más rápido. No gastan maná mientras acierte uno de precisión (proyectil o rayo) cada 6 s y no erre ninguno. Recarga: 5 min.")));
                l.add(minus(Tr.s("-10% de daño físico y -20% de vida, hasta consagrar el Matrimonio de Carne.")));
                l.add(minus(Tr.s("Fuerza base: 50 (hasta 79 con el Matrimonio de Carne). Las armaduras pesadas piden 80: por debajo, penalizan la velocidad de movimiento y de ataque.")));
                l.add(minus(Tr.s("Límite de fuerza de armas: 75 entre ambas manos (sin armas de dos manos ni dos piezas de 50). Tras el matrimonio puede superarlo, con -10% de daño y -15% de velocidad de ataque a partir de 50.")));
            }
            case BERSERKER -> {
                l.add(plus(Tr.s("+25% de daño cuerpo a cuerpo.")));
                l.add(plus(Tr.s("+15% de daño crítico.")));
                l.add(note(Tr.s("Habilidad (G): Furia. Durante 20 s pierdes 3% de tu vida máxima cada segundo (5 veces) a cambio de +50% de daño y +20% de daño crítico. Recarga: 3 min.")));
            }
            case GUERRERO_ANIMA -> {
                l.add(plus(Tr.s("+10% de velocidad de ataque, +10% de daño y +10% de vida.")));
                l.add(plus(Tr.s("Su espada ánima evoluciona con él.")));
                l.add(minus(Tr.s("Solo puede usar su espada ánima: ningún otro arma, arco ni ballesta.")));
                l.add(note(Tr.s("Habilidad (G): Espíritu Ánima. Golpe de energía a los enemigos cercanos y +Velocidad II durante 15 s. Recarga: 4 min.")));
            }
            case ESCUDERO -> {
                l.add(plus(Tr.s("+20% de vida.")));
                l.add(plus(Tr.s("Recibe 20% menos de todo el daño.")));
                l.add(note(Tr.s("Habilidad (G): Guardia Total. Durante 10 s recibes 99,8% menos de daño y todos los enemigos a 10 bloques pasan a atacarte. Recarga: 3 min.")));
            }
            case ARQUERO -> {
                l.add(plus(Tr.s("+100% de daño con arco y ballesta.")));
                l.add(plus(Tr.s("+50% de daño crítico, solo con proyectiles.")));
                l.add(plus(Tr.s("+10% de velocidad de movimiento.")));
                l.add(plus(Tr.s("Pulso firme: la prueba de habilidad al robar le resulta más fácil.")));
                l.add(plus(Tr.s("+20 de sigilo: lo ven desde 20% menos lejos y a veces la alarma ni se entera.")));
                l.add(plus(Tr.s("Fuerza base: 80 (puede usar armaduras pesadas sin penalización).")));
                l.add(minus(Tr.s("Pasar 50 de fuerza en armas es posible, pero con -10% de daño y -15% de velocidad de ataque y de carga.")));
                l.add(note(Tr.s("Habilidad (G): Ojo de Halcón. Marca los puntos débiles de todos los enemigos a 30 bloques durante 20 s: los proyectiles que los aciertan hacen +40% de daño y 15% ignora la armadura. Fallar 3 flechazos la cancela antes. Recarga: 3 min.")));
            }
            default -> {
            }
        }
        return l;
    }
}
