// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.progression;

import com.tcorigenes.tcorigenes.playerclass.PlayerClass;
import com.tudominio.elementaldamage.ModAttributes;
import com.tudominio.testamentodelacarne.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Definicion del arbol propio: una rama de 146 nodos por clase con la misma forma. El primer nodo (la raiz)
 * desbloquea la habilidad activa de la clase (las clases ya no arrancan con ella); despues hay dos caminos de 72
 * nodos y una piedra clave final que pide cualquiera de los dos. Cada mejora crece de forma proporcional a lo
 * largo del camino (de la mitad de la "unidad" de la estadistica en el primer nodo a una vez y media en el ultimo).
 *
 *            A1 - ... - A24 \
 *   raiz <                    > clave
 *            B1 - ... - B24 /
 */
public final class SkillTree {
    public static final String NODE_PREFIX = "node:";
    private static final Map<String, SkillNode> NODES = new LinkedHashMap<>();

    private SkillTree() {
    }

    public static SkillNode get(String id) {
        return NODES.get(id);
    }

    public static List<SkillNode> forClass(PlayerClass playerClass) {
        List<SkillNode> result = new ArrayList<>();
        for (SkillNode node : NODES.values()) {
            if (node.playerClass() == playerClass) {
                result.add(node);
            }
        }
        return result;
    }

    /** Id de la habilidad activa de la clase (la que da su piedra clave), o null si no tiene. */
    public static String abilityOf(PlayerClass playerClass) {
        for (SkillNode node : NODES.values()) {
            if (node.playerClass() == playerClass && node.abilityId() != null) {
                return node.abilityId();
            }
        }
        return null;
    }

    public static Iterable<SkillNode> all() {
        return NODES.values();
    }

    private record Perk(String title, Supplier<Item> icon, Supplier<Attribute> attribute, Operation op, double amount) {
    }

    private static Perk perk(String title, Supplier<Item> icon, Supplier<Attribute> attribute, Operation op, double amount) {
        return new Perk(title, icon, attribute, op, amount);
    }

    /** Nodos por camino: raiz + 2 caminos + piedra clave = 50 nodos por clase. */
    public static final int NODES_PER_PATH = 72;

    /** La unidad de cada estadistica esta pensada para 24 nodos por camino: con mas nodos cada uno aporta proporcionalmente menos (mismo total). */
    private static final double UNIT_SCALE = 24.0 / NODES_PER_PATH;

    private static final String[] ROMAN = {"", " II", " III", " IV", " V", " VI", " VII", " VIII"};

    /** Multiplicador de la "unidad" de la estadistica en el nodo i del camino: crece linealmente de 0.5 a 1.5. */
    private static double factor(int i) {
        return 0.5 + (double) i / (NODES_PER_PATH - 1);
    }

    private static String tierTitle(Named[] names, int i) {
        String base = names[i % names.length].title();
        int tier = i / names.length;
        return base + ROMAN[Math.min(tier, ROMAN.length - 1)];
    }

    private record Stat(Supplier<Attribute> attribute, Operation op, double unit) {
    }

    private record Named(String title, Supplier<Item> icon) {
    }

    private static Named n(String title, Supplier<Item> icon) {
        return new Named(title, icon);
    }

    private static Stat stat(Supplier<Attribute> attribute, Operation op, double unit) {
        return new Stat(attribute, op, unit);
    }

    /** Rama de 50 nodos: raiz (desbloquea la habilidad), dos caminos de 24 nodos y una piedra clave. */
    private static void branch(PlayerClass cls, String key, Perk root,
                               Stat[] statsA, Named[] a, Stat[] statsB, Named[] b, Perk keystone, String abilityId) {
        Perk first = root;
        Perk last = keystone;
        if (abilityId != null) {
            // el primer nodo ES la habilidad: lleva su nombre; la piedra clave pasa a ser la cima del arbol
            first = new Perk(keystone.title(), keystone.icon(), root.attribute(), root.op(), root.amount());
            last = new Perk("Cumbre: " + root.title(), root.icon(), keystone.attribute(), keystone.op(), keystone.amount());
        }
        SkillShapes.Paths shape = SkillShapes.of(cls, NODES_PER_PATH);
        add(cls, key + "_raiz", first, 0, 0, 0, 1, List.of(), abilityId);
        // Fase 1: el Prisma Elemental (funcion del Prisma Convertidor sin llevar el item, ver ElementalRestriction#skillAbsorbElement)
        add(cls, key + "_prisma", new Perk("Prisma Elemental", () -> ModItems.PRISMA_CONVERTIDOR.get(),
                () -> ModAttributes.ELEMENT_ABSORB.get(), Operation.ADDITION, 1.0), 0, 2.0, 0, 2, List.of(key + "_raiz"), null);
        // al que no es ritualista, la magia le esta cerrada salvo por este nodo: un solo hechizo, siempre el mismo (compat.MagicRestrictions)
        if (cls != PlayerClass.RITUALISTA_ARCANO) {
        }
        String prevA = key + "_raiz";
        String prevB = key + "_raiz";
        for (int i = 0; i < NODES_PER_PATH; i++) {
            int cost = i < NODES_PER_PATH / 2 ? 1 : 2;
            String idA = key + "_a" + (i + 1);
            String idB = key + "_b" + (i + 1);
            add(cls, idA, pathPerk(tierTitle(a, i), a[i % a.length].icon(), statsA[i % statsA.length], factor(i)),
                    shape.a().get(i)[0], -shape.a().get(i)[1], i + 1, cost, List.of(prevA), null);
            add(cls, idB, pathPerk(tierTitle(b, i), b[i % b.length].icon(), statsB[i % statsB.length], factor(i)),
                    shape.b().get(i)[0], -shape.b().get(i)[1], i + 1, cost, List.of(prevB), null);
            prevA = idA;
            prevB = idB;
        }
        add(cls, key + "_clave", last, shape.apex()[0], -shape.apex()[1], NODES_PER_PATH + 1, 3, List.of(prevA, prevB), null);
    }

    private static Perk pathPerk(String title, Supplier<Item> icon, Stat stat, double factor) {
        double amount = Math.round(stat.unit() * factor * UNIT_SCALE * 10000.0) / 10000.0;
        return new Perk(title, icon, stat.attribute(), stat.op(), amount);
    }

    /** Limites (en unidades de nodo) de los nodos de una fase de la clase: {minX, minY, maxX, maxY}. */
    public static double[] bounds(PlayerClass cls, int phase) {
        double[] box = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (SkillNode node : NODES.values()) {
            if (node.playerClass() == cls && node.phase() == phase) {
                box[0] = Math.min(box[0], node.x());
                box[1] = Math.min(box[1], node.y());
                box[2] = Math.max(box[2], node.x());
                box[3] = Math.max(box[3], node.y());
            }
        }
        return box;
    }

    private static void add(PlayerClass cls, String id, Perk perk, double x, double y, int step, int cost, List<String> parents, String abilityId) {
        NODES.put(id, new SkillNode(id, cls, perk.title(), perk.icon(), x, y, step, cost, parents,
                perk.attribute(), perk.op(), perk.amount(), abilityId));
    }

    private static final Operation ADD = Operation.ADDITION;
    private static final Operation PCT = Operation.MULTIPLY_BASE; // % menor: se suma con los de items, ver OriginBonuses

    static {
        Supplier<Attribute> dmg = () -> Attributes.ATTACK_DAMAGE;
        Supplier<Attribute> atkSpeed = () -> Attributes.ATTACK_SPEED;
        Supplier<Attribute> hp = () -> Attributes.MAX_HEALTH;
        Supplier<Attribute> armor = () -> Attributes.ARMOR;
        Supplier<Attribute> tough = () -> Attributes.ARMOR_TOUGHNESS;
        Supplier<Attribute> knock = () -> Attributes.KNOCKBACK_RESISTANCE;
        Supplier<Attribute> speed = () -> Attributes.MOVEMENT_SPEED;
        Supplier<Attribute> crit = () -> ModAttributes.CRIT_CHANCE.get();
        Supplier<Attribute> critDmg = () -> ModAttributes.CRIT_DAMAGE.get();
        Supplier<Attribute> bow = () -> ModAttributes.BOW_DAMAGE_MULT.get();

        branch(PlayerClass.BERSERKER, "berserker",
                perk("Sed de Sangre", () -> Items.IRON_AXE, dmg, PCT, 0.02),
                new Stat[]{stat(dmg, PCT, 0.01), stat(atkSpeed, PCT, 0.01), stat(crit, ADD, 0.01)},
                new Named[]{
                        n("Filo Sediento", () -> Items.IRON_SWORD), n("Golpes Veloces", () -> Items.SUGAR),
                        n("Golpe Certero", () -> Items.BLAZE_POWDER), n("Furia Creciente", () -> Items.GOLDEN_AXE),
                        n("Ritmo de Batalla", () -> Items.CLOCK), n("Instinto Asesino", () -> Items.SPIDER_EYE),
                        n("Hoja Carmesi", () -> Items.DIAMOND_SWORD), n("Danza de Guerra", () -> Items.BLAZE_ROD),
                        n("Verdugo", () -> Items.DIAMOND_AXE)},
                new Stat[]{stat(hp, ADD, 1.0), stat(armor, ADD, 0.5), stat(knock, ADD, 0.02)},
                new Named[]{
                        n("Sangre Endurecida", () -> Items.APPLE), n("Piel Curtida", () -> Items.LEATHER),
                        n("Postura Firme", () -> Items.IRON_BOOTS), n("Vigor Salvaje", () -> Items.GOLDEN_APPLE),
                        n("Cuero Cicatrizado", () -> Items.LEATHER_CHESTPLATE), n("Cuerpo de Roble", () -> Items.OAK_LOG),
                        n("Corazon de Bestia", () -> Items.COOKED_BEEF), n("Piel de Oso", () -> Items.CHAINMAIL_CHESTPLATE),
                        n("Inamovible", () -> Items.ANVIL)},
                perk("Furia Berserker", () -> Items.NETHERITE_AXE, dmg, PCT, 0.10), "tcorigenes:furia_berserker");

        branch(PlayerClass.ESCUDERO, "escudero",
                perk("Guardia Firme", () -> Items.SHIELD, armor, ADD, 1.0),
                new Stat[]{stat(armor, ADD, 0.5), stat(tough, ADD, 0.5), stat(knock, ADD, 0.02)},
                new Named[]{
                        n("Piel de Hierro", () -> Items.IRON_CHESTPLATE), n("Guardia Templada", () -> Items.IRON_INGOT),
                        n("Pies Firmes", () -> Items.IRON_BOOTS), n("Escudo Reforzado", () -> Items.SHIELD),
                        n("Placas Gruesas", () -> Items.IRON_HELMET), n("Peso Muerto", () -> Items.ANVIL),
                        n("Muralla", () -> Items.IRON_BLOCK), n("Coraza de Diamante", () -> Items.DIAMOND_CHESTPLATE),
                        n("Bastion", () -> Items.NETHERITE_INGOT)},
                new Stat[]{stat(hp, ADD, 1.0), stat(armor, ADD, 0.5), stat(tough, ADD, 0.5)},
                new Named[]{
                        n("Resistencia", () -> Items.COOKED_BEEF), n("Cota Pesada", () -> Items.CHAINMAIL_CHESTPLATE),
                        n("Temple", () -> Items.FURNACE), n("Aguante", () -> Items.GOLDEN_APPLE),
                        n("Casco Grueso", () -> Items.CHAINMAIL_HELMET), n("Voluntad de Hierro", () -> Items.IRON_BARS),
                        n("Corazon de Acero", () -> Items.ENCHANTED_GOLDEN_APPLE), n("Guardian", () -> Items.DIAMOND_HELMET),
                        n("Coloso", () -> Items.NETHERITE_CHESTPLATE)},
                perk("Guardia Total", () -> Items.NETHERITE_CHESTPLATE, armor, ADD, 3.0), "tcorigenes:guardia_total");

        branch(PlayerClass.ARQUERO, "arquero",
                perk("Paso Ligero", () -> Items.FEATHER, speed, PCT, 0.02),
                new Stat[]{stat(atkSpeed, PCT, 0.01), stat(crit, ADD, 0.01), stat(bow, ADD, 0.02)},
                new Named[]{
                        n("Pulso Firme", () -> Items.BOW), n("Punteria", () -> Items.SPECTRAL_ARROW),
                        n("Tiro Potente", () -> Items.ARROW), n("Cuerda Tensa", () -> Items.STRING),
                        n("Ojo Entrenado", () -> Items.SPYGLASS), n("Punta de Pedernal", () -> Items.FLINT),
                        n("Plumas Veloces", () -> Items.FEATHER), n("Ballesta Maestra", () -> Items.CROSSBOW),
                        n("Tirador de Elite", () -> Items.TARGET)},
                new Stat[]{stat(speed, PCT, 0.005), stat(hp, ADD, 1.0), stat(armor, ADD, 0.5)},
                new Named[]{
                        n("Sombra del Bosque", () -> Items.LEATHER_BOOTS), n("Aliento Largo", () -> Items.APPLE),
                        n("Camuflaje", () -> Items.LEATHER_CHESTPLATE), n("Zancada", () -> Items.SUGAR),
                        n("Pulmones de Cazador", () -> Items.GLOW_BERRIES), n("Cota de Cazador", () -> Items.CHAINMAIL_CHESTPLATE),
                        n("Viento en Popa", () -> Items.PHANTOM_MEMBRANE), n("Vigor del Halcon", () -> Items.GOLDEN_CARROT),
                        n("Manto del Fantasma", () -> Items.LEATHER_HELMET)},
                perk("Ojo de Halcon", () -> Items.ENDER_EYE, bow, ADD, 0.15), "tcorigenes:ojo_de_halcon");

        branch(PlayerClass.GUERRERO_ANIMA, "anima",
                perk("Espiritu Afilado", () -> Items.SOUL_TORCH, dmg, PCT, 0.02),
                new Stat[]{stat(atkSpeed, PCT, 0.01), stat(critDmg, ADD, 0.02), stat(dmg, PCT, 0.01)},
                new Named[]{
                        n("Danza del Alma", () -> Items.SOUL_SAND), n("Golpe Etereo", () -> Items.GHAST_TEAR),
                        n("Corte Espectral", () -> Items.IRON_SWORD), n("Ritmo Anima", () -> Items.CLOCK),
                        n("Eco del Filo", () -> Items.AMETHYST_SHARD), n("Tajo del Alma", () -> Items.DIAMOND_SWORD),
                        n("Torbellino Etereo", () -> Items.ENDER_EYE), n("Alma Furiosa", () -> Items.BLAZE_ROD),
                        n("Espada Eterna", () -> Items.NETHERITE_SWORD)},
                new Stat[]{stat(armor, ADD, 0.5), stat(hp, ADD, 1.0), stat(tough, ADD, 0.5)},
                new Named[]{
                        n("Velo Espiritual", () -> Items.PHANTOM_MEMBRANE), n("Vigor Etereo", () -> Items.GLOW_BERRIES),
                        n("Alma de Acero", () -> Items.IRON_INGOT), n("Manto de Almas", () -> Items.SOUL_CAMPFIRE),
                        n("Latido Anima", () -> Items.HEART_OF_THE_SEA), n("Piel Espectral", () -> Items.CHAINMAIL_LEGGINGS),
                        n("Aura Etereo", () -> Items.END_CRYSTAL), n("Corazon Ancestral", () -> Items.GOLDEN_APPLE),
                        n("Guardian Espectral", () -> Items.DIAMOND_CHESTPLATE)},
                perk("Espiritu Ánima", () -> Items.SOUL_LANTERN, dmg, PCT, 0.08), "tcorigenes:espiritu_anima");

        branch(PlayerClass.RITUALISTA_ARCANO, "ritualista",
                perk("Pacto de Vida", () -> Items.REDSTONE, hp, PCT, 0.03),
                new Stat[]{stat(dmg, PCT, 0.01), stat(crit, ADD, 0.01), stat(critDmg, ADD, 0.02)},
                new Named[]{
                        n("Poder Prohibido", () -> Items.BLAZE_POWDER), n("Mirada Arcana", () -> Items.ENDER_EYE),
                        n("Ritual Oscuro", () -> Items.WITHER_ROSE), n("Sigilo Ritual", () -> Items.AMETHYST_SHARD),
                        n("Runa Ardiente", () -> Items.MAGMA_CREAM), n("Libro Prohibido", () -> Items.BOOK),
                        n("Pacto de Sangre", () -> Items.REDSTONE_BLOCK), n("Circulo Arcano", () -> Items.ENCHANTING_TABLE),
                        n("Palabra Impia", () -> Items.WRITTEN_BOOK)},
                new Stat[]{stat(hp, ADD, 1.0), stat(armor, ADD, 0.5), stat(tough, ADD, 0.5)},
                new Named[]{
                        n("Sangre Consagrada", () -> Items.GHAST_TEAR), n("Aura Protectora", () -> Items.LAPIS_LAZULI),
                        n("Ofrenda", () -> Items.GLISTERING_MELON_SLICE), n("Vinculo de Carne", () -> Items.REDSTONE_TORCH),
                        n("Manto Ritual", () -> Items.LEATHER_CHESTPLATE), n("Escudo de Runas", () -> Items.SHIELD),
                        n("Vida Prestada", () -> Items.GOLDEN_APPLE), n("Aura Sagrada", () -> Items.TOTEM_OF_UNDYING),
                        n("Inmortal", () -> Items.NETHER_STAR)},
                perk("Apoteosis", () -> Items.ENCHANTED_BOOK, dmg, PCT, 0.10), "tcorigenes:apoteosis");
    }
}
