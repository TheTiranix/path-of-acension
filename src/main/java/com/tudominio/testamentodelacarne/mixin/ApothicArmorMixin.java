// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.resources.ResourceLocation;
import com.tcorigenes.tcorigenes.weapon.ArmorFormula;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Apothic Attributes desvía los golpes a su propia cuenta, a / (a + armadura), que protege menos cuanto más fuerte es el golpe. La perforación de armadura, y la dureza
 * que la resiste, se aplican antes y siguen igual.
 */
@Pseudo
@Mixin(targets = "dev.shadowsoffire.attributeslib.api.ALCombatRules", remap = false)
public abstract class ApothicArmorMixin {
    /** Lo que pasa la perforacion de Apotheosis: la dureza solo frena ese exceso. */
    @Inject(method = "getDamageAfterArmor", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tcorigenes$pierce(LivingEntity target, DamageSource source, float damage, float armor, float toughness, CallbackInfoReturnable<Float> cir) {
        float left = armor;
        if (source.getEntity() instanceof LivingEntity attacker) {
            left = armor * (1.0F - tcorigenes$of(attacker, "armor_shred")) - tcorigenes$of(attacker, "armor_pierce");
        }
        cir.setReturnValue(left < armor ? ArmorFormula.pierced(damage, armor, left, toughness) : damage * ArmorFormula.taken(armor));
    }

    private static float tcorigenes$of(LivingEntity attacker, String name) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation("attributeslib", name));
        return attribute == null || attacker.getAttribute(attribute) == null ? 0.0F : Math.max(0.0F, (float) attacker.getAttributeValue(attribute));
    }

    @Inject(method = "getArmorDamageReduction", at = @At("HEAD"), cancellable = true, remap = false)
    private static void testamentodelacarne$fixedArmor(float damage, float armor, float toughness, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(ArmorFormula.taken(armor));
    }
}
