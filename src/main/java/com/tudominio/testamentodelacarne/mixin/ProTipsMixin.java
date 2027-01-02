// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Los consejos de la pantalla de carga son del Aether, que junta todas las claves "aether.pro_tips.line.*": los nuestros estan en los idiomas. Aca se sacan los que en este
 * modpack son mentira (armas y armaduras que se cambiaron) y los que cuentan lo que hay que descubrir jugando.
 */
@Pseudo
@Mixin(targets = "com.aetherteam.aether.client.TriviaGenerator", remap = false)
public abstract class ProTipsMixin {
    private static final String LINE = "aether.pro_tips.line.aether.";
    private static final Set<String> GONE = Set.of("phoenix_armor_submerging", "gravitite_armour_ability", "gravitite_tool_ability", "zanite_tool_ability", "skyroot_tool_ability",
            "holystone_tool_ability", "enchanted_gravitite_crafting", "gravitite_ore_enchanting", "golden_apples", "altar_repairing", "glowstone_portal_forming", "mimic_chest",
            "victory_medal_drop", "dungeon_rewards", "dungeon_tiers", "zephyr_shooting", "harvest_aechor_poison", "remedy_bucket_enchanting", "champs", "security", "slimes");

    @Shadow(remap = false)
    @Final
    private List<Component> trivia;

    @Inject(method = "generateTriviaList", at = @At("TAIL"), remap = false, require = 0)
    private void tcorigenes$own(CallbackInfo ci) {
        trivia.removeIf(line -> line.getContents() instanceof TranslatableContents text && text.getKey().startsWith(LINE) && GONE.contains(text.getKey().substring(LINE.length())));
    }
}
