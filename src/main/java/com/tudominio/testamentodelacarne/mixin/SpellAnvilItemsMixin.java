// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.item.UpgradeOrbItem;
import io.redspace.ironsspellbooks.jei.ArcaneAnvilRecipe;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Las recetas del yunque arcano que Iron's Spells le da a JEI al entrar al mundo. Buscaba cada objeto del juego en cada solapa del creativo, uno por uno (un millon de objetos creados), y hacia una
 * receta por cada objeto con cada orbe de mejora: ahora los visibles se anotan una vez y cada objeto tiene una sola receta, que va pasando por los orbes.
 */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.jei.ArcaneAnvilRecipeMaker", remap = false)
public abstract class SpellAnvilItemsMixin {
    @Inject(method = "getVisibleItems", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void tcorigenes$once(CallbackInfoReturnable<List<Item>> cir) {
        Set<Item> shown = Collections.newSetFromMap(new IdentityHashMap<>());
        for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
            for (ItemStack stack : tab.getSearchTabDisplayItems()) {
                shown.add(stack.getItem());
            }
        }
        cir.setReturnValue(ForgeRegistries.ITEMS.getValues().stream().filter(shown::contains).toList());
    }

    @Inject(method = "getUpgradeRecipes", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void tcorigenes$oneEach(List<Item> items, CallbackInfoReturnable<Stream<ArcaneAnvilRecipe>> cir) {
        List<ItemStack> orbs = ForgeRegistries.ITEMS.getValues().stream().filter(item -> item instanceof UpgradeOrbItem).map(ItemStack::new).toList();
        if (!orbs.isEmpty()) {
            cir.setReturnValue(items.stream().map(ItemStack::new).filter(Utils::canBeUpgraded).map(stack -> new ArcaneAnvilRecipe(stack, orbs)));
        }
    }
}
