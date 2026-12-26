// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Pedidos de alejandr0. Los cuatro sets divinos completos dan clemencia climatica (inmune al frio y al calor). Ademas, la solar es inmune al fuego y a la lava;
 * la lunar, al wither y a los efectos que consumen como el (WASTING); la primal, al aturdimiento de tierra (ver ElementalDamageEvents) y al retroceso; y la
 * polar (Divine Winter) tiene resistencia al hielo y es inmune a la lentitud. Lo mismo dice DivineArmorTooltip: si cambia algo aca, va tambien alla.
 * Ademas, toda inmunidad al fuego (efecto, set solar, criatura inmune) da inmunidad al calor (hipertermia de Tough As
 * Nails y su desgaste de sed extra, ver TanCompat#isExtremeHeat).
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class ClimateImmunity {
    private static final String SOLAR = "solar_crystal_";
    private static final String LUNAR = "lunar_stone_";
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Los que van comiendo la vida o la curacion de a poco, como el wither. */
    private static final Set<String> WASTING = Set.of("minecraft:wither", "cataclysm:abyssal_burn", "cataclysm:abyssal_curse", "eeeabsmobs:erode_effect",
            "irons_spellbooks:blight", "sculkhorde:corroded", "morerelics:corrosion", "alexscaves:irradiated");
    private static final UUID ROOTED = UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000051");

    private ClimateImmunity() {
    }

    private static boolean isWasting(MobEffect effect) {
        ResourceLocation id = ForgeRegistries.MOB_EFFECTS.getKey(effect);
        return id != null && WASTING.contains(id.toString());
    }

    private static boolean wearsSet(Player player, String namespace, String prefix) {
        for (EquipmentSlot slot : ARMOR) {
            if (!matches(player.getItemBySlot(slot), namespace, prefix) && !matches(inCurios(player, slot), namespace, prefix)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matches(ItemStack stack, String namespace, String prefix) {
        ResourceLocation id = stack.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals(namespace) && id.getPath().startsWith(prefix);
    }

    /** Pedido de alejandr0: las piezas que protegen del clima tambien valen en los slots head/chest/legs/feet de Curios. */
    public static ItemStack inCurios(Player player, EquipmentSlot slot) {
        if (!ModList.get().isLoaded("curios")) {
            return ItemStack.EMPTY;
        }
        return CuriosGloves.first(player, switch (slot) {
            case HEAD -> "head_clothes";
            case CHEST -> "chest_clothes";
            case LEGS -> "legs_clothes";
            default -> "feet_clothes";
        });
    }

    public static boolean wearsSolarSet(Player player) {
        return wearsSet(player, "celestisynth", SOLAR);
    }

    public static boolean wearsLunarSet(Player player) {
        return wearsSet(player, "celestisynth", LUNAR);
    }

    public static boolean wearsPolarSet(Player player) {
        return wearsSet(player, "testamentodelacarne", "divine_winter_");
    }

    public static boolean wearsPrimalSet(Player player) {
        return wearsSet(player, "testamentodelacarne", "divine_primal_");
    }

    public static boolean wearsYetiSet(Player player) {
        return wearsSet(player, "twilightforest", "yeti_");
    }

    /** Set completo de Ignitium (Cataclysm): inmune al fuego y al calor (pedido de alejandr0). */
    public static boolean wearsIgnitiumSet(Player player) {
        return wearsSet(player, "cataclysm", "ignitium_");
    }

    /** Set completo de Skymetal (antes Cursium, Cataclysm): inmune al daño por caida. */
    public static boolean wearsSkymetalSet(Player player) {
        return wearsSet(player, "cataclysm", "cursium_");
    }

    /** Set completo de Ghost Warrior (EEEAB's Mobs): inmune al wither. */
    public static boolean wearsGhostWarriorSet(Player player) {
        return wearsSet(player, "eeeabsmobs", "ghost_warrior_");
    }

    /** Inmune al wither: Divine Lunar Armor y Ghost Warrior. */
    public static boolean isWitherImmune(Player player) {
        return wearsLunarSet(player) || wearsGhostWarriorSet(player);
    }

    /** Inmunidad al frio: sets divinos (solar/lunar) y set completo de Yeti. */
    public static boolean isColdImmune(Player player) {
        return wearsImmunitySet(player) || wearsYetiSet(player);
    }

    public static boolean wearsImmunitySet(Player player) {
        return wearsSolarSet(player) || wearsLunarSet(player) || wearsPolarSet(player) || wearsPrimalSet(player);
    }

    public static boolean isFireImmune(Player player) {
        return player.hasEffect(MobEffects.FIRE_RESISTANCE) || player.fireImmune() || wearsSolarSet(player)
                || wearsIgnitiumSet(player);
    }

    public static boolean isHeatImmune(Player player) {
        return isFireImmune(player) || wearsImmunitySet(player);
    }

    private static void refresh(Player player, MobEffect effect) {
        if (effect != null) {
            player.addEffect(new MobEffectInstance(effect, 100, 0, true, false, false));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide || event.player.tickCount % 20 != 0) {
            return;
        }
        Player player = event.player;
        boolean solar = wearsSolarSet(player);
        if (isWitherImmune(player)) {
            player.removeEffect(MobEffects.WITHER);
        }
        if (wearsLunarSet(player)) {
            player.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(ClimateImmunity::isWasting).toList().forEach(player::removeEffect);
        }
        boolean polar = wearsPolarSet(player);
        if (polar) {
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }
        root(player, wearsPrimalSet(player));
        if (wearsIgnitiumSet(player)) {
            refresh(player, MobEffects.FIRE_RESISTANCE);
        }
        if (!wearsImmunitySet(player)) {
            if (wearsYetiSet(player)) {
                refresh(player, ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("toughasnails", "ice_resistance")));
            }
            return;
        }
        if (solar) {
            refresh(player, MobEffects.FIRE_RESISTANCE);
        }
        if (polar) {
            refresh(player, ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("toughasnails", "ice_resistance")));
        }
        refresh(player, ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("toughasnails", "climate_clemency")));
    }

    /** Nada lo mueve: 100% de resistencia al retroceso mientras lleve la primal. */
    private static void root(Player player, boolean on) {
        var resistance = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (resistance == null || (resistance.getModifier(ROOTED) != null) == on) {
            return;
        }
        if (on) {
            resistance.addTransientModifier(new AttributeModifier(ROOTED, "Divine Primal", 1.0, AttributeModifier.Operation.ADDITION));
        } else {
            resistance.removeModifier(ROOTED);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_FIRE) && isFireImmune(player)) {
            event.setCanceled(true);
        } else if (source.is(DamageTypes.FREEZE) && isColdImmune(player)) {
            event.setCanceled(true);
        } else if (source.is(DamageTypes.WITHER) && isWitherImmune(player)) {
            event.setCanceled(true);
        } else if (source.typeHolder().unwrapKey().map(k -> k.location().getPath().equals("hyperthermia")).orElse(false)
                && isHeatImmune(player)) {
            event.setCanceled(true);
        }
    }

    /** Skymetal: sin daño de caida. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && wearsSkymetalSet(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        MobEffect effect = event.getEffectInstance().getEffect();
        if (effect == MobEffects.WITHER && isWitherImmune(player) || isWasting(effect) && wearsLunarSet(player) || effect == MobEffects.MOVEMENT_SLOWDOWN && wearsPolarSet(player)) {
            event.setResult(Event.Result.DENY);
        }
    }
}
