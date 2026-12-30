// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction;

import com.tcorigenes.tcorigenes.TCOrigenes;
import com.tcorigenes.tcorigenes.ability.AnimaSpiritEntity;
import com.tcorigenes.tcorigenes.boss.GodBossEntity;
import com.tcorigenes.tcorigenes.boss.GodProp;
import com.tcorigenes.tcorigenes.boss.GodSizes;
import com.tcorigenes.tcorigenes.core.AirSlashEntity;
import com.tcorigenes.tcorigenes.core.DamageDummyEntity;
import com.tcorigenes.tcorigenes.core.WeakPointEntity;
import com.tcorigenes.tcorigenes.dream.HombreAlargadoEntity;
import com.tcorigenes.tcorigenes.ent.EntEntity;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.siege.HeavyBoltEntity;
import com.tcorigenes.tcorigenes.faction.siege.SpellBoltEntity;
import com.tcorigenes.tcorigenes.heaven.ArchangelEntity;
import com.tcorigenes.tcorigenes.hell.AgarreEntity;
import com.tcorigenes.tcorigenes.hell.AlectoEntity;
import com.tcorigenes.tcorigenes.hell.AlmaEntity;
import com.tcorigenes.tcorigenes.hell.BarcaEntity;
import com.tcorigenes.tcorigenes.hell.CaronteEntity;
import com.tcorigenes.tcorigenes.hell.CerberoEntity;
import com.tcorigenes.tcorigenes.hell.DiablilloEntity;
import com.tcorigenes.tcorigenes.hell.MalebrancheEntity;
import com.tcorigenes.tcorigenes.hell.MinosEntity;
import com.tcorigenes.tcorigenes.realm.MeteorEntity;
import com.tcorigenes.tcorigenes.realm.RealmCreature;
import java.util.List;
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

    /** El arbol que no es un arbol (ver ent.Ents). */
    public static final RegistryObject<EntityType<EntEntity>> ENT = ENTITY_TYPES.register("ent",
            () -> EntityType.Builder.of(EntEntity::new, MobCategory.MONSTER).sized(1.3F, 4.6F).clientTrackingRange(10).build("ent"));

    /** El mismo, pero dormido: un arbol cualquiera hasta que lo quieren talar. Son los que crecen solos. */
    public static final RegistryObject<EntityType<EntEntity>> ENT_TREE = ENTITY_TYPES.register("ent_tree",
            () -> EntityType.Builder.<EntEntity>of(EntEntity::new, MobCategory.MONSTER).sized(1.3F, 4.4F).clientTrackingRange(8).build("ent_tree"));
    public static final RegistryObject<EntityType<WeakPointEntity>> WEAK_POINT = ENTITY_TYPES.register("weak_point",
            () -> EntityType.Builder.<WeakPointEntity>of(WeakPointEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("weak_point"));

    public static final RegistryObject<EntityType<DamageDummyEntity>> DAMAGE_DUMMY = ENTITY_TYPES.register("damage_dummy",
            () -> EntityType.Builder.<DamageDummyEntity>of(DamageDummyEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("damage_dummy"));

    public static final RegistryObject<EntityType<AnimaSpiritEntity>> ANIMA_SPIRIT = ENTITY_TYPES.register("anima_spirit",
            () -> EntityType.Builder.<AnimaSpiritEntity>of(AnimaSpiritEntity::new, MobCategory.MISC)
                    .sized(0.7F, 1.9F)
                    .clientTrackingRange(10)
                    .noSave()
                    .fireImmune()
                    .build("anima_spirit"));

    private static RegistryObject<EntityType<GodBossEntity>> god(String name) {
        float[] size = GodSizes.SIZES.get(name);
        return ENTITY_TYPES.register("god_" + name,
                () -> EntityType.Builder.<GodBossEntity>of(GodBossEntity::new, MobCategory.MONSTER)
                        .sized(size[0], size[1])
                        .clientTrackingRange(24)
                        .updateInterval(1) // las peleas se mueven rapido
                        .fireImmune()
                        .build("god_" + name));
    }

    /** Los dioses jefe, en el mismo orden que GODS. */
    public static final String[] GOD_NAMES = {"pater", "luna", "deiros", "meidris", "filis", "tempo", "nythros"};
    public static final RegistryObject<EntityType<GodBossEntity>> GOD_PATER = god("pater");
    public static final RegistryObject<EntityType<GodBossEntity>> GOD_LUNA = god("luna");
    public static final RegistryObject<EntityType<GodBossEntity>> GOD_DEIROS = god("deiros");
    public static final RegistryObject<EntityType<GodBossEntity>> GOD_MEIDRIS = god("meidris");
    public static final RegistryObject<EntityType<GodBossEntity>> GOD_FILIS = god("filis");
    public static final RegistryObject<EntityType<GodBossEntity>> GOD_TEMPO = god("tempo");
    public static final RegistryObject<EntityType<GodBossEntity>> GOD_NYTHROS = god("nythros");
    public static final List<RegistryObject<EntityType<GodBossEntity>>> GODS =
            List.of(GOD_PATER, GOD_LUNA, GOD_DEIROS, GOD_MEIDRIS, GOD_FILIS, GOD_TEMPO, GOD_NYTHROS);

    /** Lo que tiran y dejan colgado los dioses. */
    public static final RegistryObject<EntityType<GodProp>> GOD_PROP = ENTITY_TYPES.register("god_prop",
            () -> EntityType.Builder.<GodProp>of(GodProp::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("god_prop"));

    // ---- el Infierno
    public static final RegistryObject<EntityType<CaronteEntity>> CARONTE = ENTITY_TYPES.register("caronte",
            () -> EntityType.Builder.<CaronteEntity>of(CaronteEntity::new, MobCategory.MONSTER)
                    .sized(6.0F, 8.0F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("caronte"));

    public static final RegistryObject<EntityType<CerberoEntity>> CERBERO = ENTITY_TYPES.register("cerbero",
            () -> EntityType.Builder.<CerberoEntity>of(CerberoEntity::new, MobCategory.MONSTER)
                    .sized(7.5F, 9.0F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("cerbero"));
    public static final RegistryObject<EntityType<MinosEntity>> MINOS = ENTITY_TYPES.register("minos",
            () -> EntityType.Builder.<MinosEntity>of(MinosEntity::new, MobCategory.MONSTER)
                    .sized(6.5F, 15.0F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("minos"));
    public static final RegistryObject<EntityType<ArchangelEntity>> ARCANGEL = ENTITY_TYPES.register("arcangel",
            () -> EntityType.Builder.<ArchangelEntity>of(ArchangelEntity::new, MobCategory.MISC)
                    .sized(1.4F, 5.8F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("arcangel"));
    public static final RegistryObject<EntityType<AlectoEntity>> ALECTO = ENTITY_TYPES.register("alecto",
            () -> EntityType.Builder.<AlectoEntity>of(AlectoEntity::new, MobCategory.MONSTER)
                    .sized(5.0F, 10.5F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("alecto"));
    public static final RegistryObject<EntityType<AlmaEntity>> ALMA = ENTITY_TYPES.register("alma",
            () -> EntityType.Builder.<AlmaEntity>of(AlmaEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(6)
                    .fireImmune()
                    .build("alma"));
    public static final RegistryObject<EntityType<MalebrancheEntity>> MALEBRANCHE = ENTITY_TYPES.register("malebranche",
            () -> EntityType.Builder.<MalebrancheEntity>of(MalebrancheEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 2.9F)
                    .clientTrackingRange(6)
                    .fireImmune()
                    .build("malebranche"));
    public static final RegistryObject<EntityType<DiablilloEntity>> DIABLILLO = ENTITY_TYPES.register("diablillo",
            () -> EntityType.Builder.<DiablilloEntity>of(DiablilloEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.4F)
                    .clientTrackingRange(6)
                    .fireImmune()
                    .build("diablillo"));
    public static final RegistryObject<EntityType<HombreAlargadoEntity>> HOMBRE_ALARGADO = ENTITY_TYPES.register("hombre_alargado",
            () -> EntityType.Builder.<HombreAlargadoEntity>of(HombreAlargadoEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.95F)
                    .clientTrackingRange(8)
                    .fireImmune()
                    .build("hombre_alargado"));
    public static final RegistryObject<EntityType<AgarreEntity>> AGARRE = ENTITY_TYPES.register("agarre",
            () -> EntityType.Builder.<AgarreEntity>of(AgarreEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .clientTrackingRange(12)
                    .noSave()
                    .fireImmune()
                    .build("agarre"));
    public static final RegistryObject<EntityType<BarcaEntity>> BARCA_DE_CARONTE = ENTITY_TYPES.register("barca_de_caronte",
            () -> EntityType.Builder.<BarcaEntity>of(BarcaEntity::new, MobCategory.MISC)
                    .sized(1.9F, 0.7F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build("barca_de_caronte"));

    public static final RegistryObject<EntityType<HeavyBoltEntity>> HEAVY_BOLT = ENTITY_TYPES.register("heavy_bolt",
            () -> EntityType.Builder.<HeavyBoltEntity>of(HeavyBoltEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(10)
                    .build("heavy_bolt"));
    public static final RegistryObject<EntityType<SpellBoltEntity>> SPELL_BOLT = ENTITY_TYPES.register("spell_bolt",
            () -> EntityType.Builder.<SpellBoltEntity>of(SpellBoltEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(6)
                    .updateInterval(4)
                    .noSave()
                    .build("spell_bolt"));

    public static final RegistryObject<EntityType<AirSlashEntity>> AIR_SLASH = ENTITY_TYPES.register("air_slash",
            () -> EntityType.Builder.<AirSlashEntity>of(AirSlashEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(6)
                    .updateInterval(20)
                    .noSave()
                    .fireImmune()
                    .build("air_slash"));

    public static final RegistryObject<EntityType<MeteorEntity>> METEOR = ENTITY_TYPES.register("meteorito",
            () -> EntityType.Builder.<MeteorEntity>of(MeteorEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(20)
                    .updateInterval(20)
                    .noSave()
                    .fireImmune()
                    .build("meteorito"));

    private ModEntityTypes() {
    }

    public static void register(IEventBus modEventBus) {
        RealmCreature.register();
        ENTITY_TYPES.register(modEventBus);
    }
}
