// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction;

import com.tcorigenes.tcorigenes.TCOrigenes;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntityTypes {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, TCOrigenes.MOD_ID);

    public static final RegistryObject<EntityType<FactionNpcEntity>> FACTION_NPC = ENTITY_TYPES.register("faction_npc",
            () -> EntityType.Builder.of(FactionNpcEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("faction_npc"));

    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.core.WeakPointEntity>> WEAK_POINT = ENTITY_TYPES.register("weak_point",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.core.WeakPointEntity>of(com.tcorigenes.tcorigenes.core.WeakPointEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("weak_point"));

    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.core.DamageDummyEntity>> DAMAGE_DUMMY = ENTITY_TYPES.register("damage_dummy",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.core.DamageDummyEntity>of(com.tcorigenes.tcorigenes.core.DamageDummyEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("damage_dummy"));

    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.ability.AnimaSpiritEntity>> ANIMA_SPIRIT = ENTITY_TYPES.register("anima_spirit",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.ability.AnimaSpiritEntity>of(com.tcorigenes.tcorigenes.ability.AnimaSpiritEntity::new, MobCategory.MISC)
                    .sized(0.7F, 1.9F)
                    .clientTrackingRange(10)
                    .noSave()
                    .fireImmune()
                    .build("anima_spirit"));

    private static RegistryObject<EntityType<com.tcorigenes.tcorigenes.boss.GodBossEntity>> god(String name) {
        float[] size = com.tcorigenes.tcorigenes.boss.GodSizes.SIZES.get(name);
        return ENTITY_TYPES.register("god_" + name,
                () -> EntityType.Builder.<com.tcorigenes.tcorigenes.boss.GodBossEntity>of(com.tcorigenes.tcorigenes.boss.GodBossEntity::new, MobCategory.MONSTER)
                        .sized(size[0], size[1])
                        .clientTrackingRange(24)
                        .fireImmune()
                        .build("god_" + name));
    }

    /** Los seis dioses jefe, en este orden: pater, luna, deiros, meidris, filis, tempo. */
    public static final String[] GOD_NAMES = {"pater", "luna", "deiros", "meidris", "filis", "tempo"};
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.boss.GodBossEntity>> GOD_PATER = god("pater");
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.boss.GodBossEntity>> GOD_LUNA = god("luna");
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.boss.GodBossEntity>> GOD_DEIROS = god("deiros");
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.boss.GodBossEntity>> GOD_MEIDRIS = god("meidris");
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.boss.GodBossEntity>> GOD_FILIS = god("filis");
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.boss.GodBossEntity>> GOD_TEMPO = god("tempo");
    public static final java.util.List<RegistryObject<EntityType<com.tcorigenes.tcorigenes.boss.GodBossEntity>>> GODS =
            java.util.List.of(GOD_PATER, GOD_LUNA, GOD_DEIROS, GOD_MEIDRIS, GOD_FILIS, GOD_TEMPO);

    // ---- el Infierno
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.hell.CaronteEntity>> CARONTE = ENTITY_TYPES.register("caronte",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.hell.CaronteEntity>of(com.tcorigenes.tcorigenes.hell.CaronteEntity::new, MobCategory.MONSTER)
                    .sized(6.0F, 8.0F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("caronte"));

    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.hell.CerberoEntity>> CERBERO = ENTITY_TYPES.register("cerbero",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.hell.CerberoEntity>of(com.tcorigenes.tcorigenes.hell.CerberoEntity::new, MobCategory.MONSTER)
                    .sized(7.5F, 9.0F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("cerbero"));
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.hell.MinosEntity>> MINOS = ENTITY_TYPES.register("minos",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.hell.MinosEntity>of(com.tcorigenes.tcorigenes.hell.MinosEntity::new, MobCategory.MONSTER)
                    .sized(6.5F, 15.0F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("minos"));
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.hell.AlectoEntity>> ALECTO = ENTITY_TYPES.register("alecto",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.hell.AlectoEntity>of(com.tcorigenes.tcorigenes.hell.AlectoEntity::new, MobCategory.MONSTER)
                    .sized(5.0F, 10.5F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("alecto"));
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.hell.AlmaEntity>> ALMA = ENTITY_TYPES.register("alma",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.hell.AlmaEntity>of(com.tcorigenes.tcorigenes.hell.AlmaEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(6)
                    .fireImmune()
                    .build("alma"));
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.hell.MalebrancheEntity>> MALEBRANCHE = ENTITY_TYPES.register("malebranche",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.hell.MalebrancheEntity>of(com.tcorigenes.tcorigenes.hell.MalebrancheEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 2.9F)
                    .clientTrackingRange(6)
                    .fireImmune()
                    .build("malebranche"));
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.hell.DiablilloEntity>> DIABLILLO = ENTITY_TYPES.register("diablillo",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.hell.DiablilloEntity>of(com.tcorigenes.tcorigenes.hell.DiablilloEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.4F)
                    .clientTrackingRange(6)
                    .fireImmune()
                    .build("diablillo"));
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.hell.AgarreEntity>> AGARRE = ENTITY_TYPES.register("agarre",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.hell.AgarreEntity>of(com.tcorigenes.tcorigenes.hell.AgarreEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .clientTrackingRange(12)
                    .noSave()
                    .fireImmune()
                    .build("agarre"));
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.hell.BarcaEntity>> BARCA_DE_CARONTE = ENTITY_TYPES.register("barca_de_caronte",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.hell.BarcaEntity>of(com.tcorigenes.tcorigenes.hell.BarcaEntity::new, MobCategory.MISC)
                    .sized(1.9F, 0.7F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build("barca_de_caronte"));

    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.faction.siege.HeavyBoltEntity>> HEAVY_BOLT = ENTITY_TYPES.register("heavy_bolt",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.faction.siege.HeavyBoltEntity>of(com.tcorigenes.tcorigenes.faction.siege.HeavyBoltEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(10)
                    .build("heavy_bolt"));
    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.faction.siege.SpellBoltEntity>> SPELL_BOLT = ENTITY_TYPES.register("spell_bolt",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.faction.siege.SpellBoltEntity>of(com.tcorigenes.tcorigenes.faction.siege.SpellBoltEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(6)
                    .updateInterval(4)
                    .noSave()
                    .build("spell_bolt"));

    public static final RegistryObject<EntityType<com.tcorigenes.tcorigenes.realm.MeteorEntity>> METEOR = ENTITY_TYPES.register("meteorito",
            () -> EntityType.Builder.<com.tcorigenes.tcorigenes.realm.MeteorEntity>of(com.tcorigenes.tcorigenes.realm.MeteorEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(20)
                    .updateInterval(20)
                    .noSave()
                    .fireImmune()
                    .build("meteorito"));

    private ModEntityTypes() {
    }

    public static void register(IEventBus modEventBus) {
        com.tcorigenes.tcorigenes.realm.RealmCreature.register();
        ENTITY_TYPES.register(modEventBus);
    }
}
