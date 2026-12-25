// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne;

import com.tudominio.testamentodelacarne.client.Recolored;
import io.redspace.ironsspellbooks.item.armor.NetheriteMageArmorItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

/** La Battlemage de gravitite: la de netherite de Iron's Spellbooks, con su misma forma y sus mismos atributos, y la tela del color de la gravitite. */
public class GravititeMageArmorItem extends NetheriteMageArmorItem {
    private static final ResourceLocation MODEL = new ResourceLocation("irons_spellbooks", "geo/netherite_armor.geo.json");
    private static final ResourceLocation TEXTURE = new ResourceLocation("irons_spellbooks", "textures/models/armor/netherite.png");
    private static final ResourceLocation ANIMATION = new ResourceLocation("irons_spellbooks", "animations/wizard_armor_animation.json");

    public GravititeMageArmorItem(ArmorItem.Type type) {
        super(type, new Properties());
    }

    /** ModItems la pide por aca: nombrar la clase alla obligaria a cargarla aunque falte Iron's Spellbooks. */
    static Item of(ArmorItem.Type type) {
        return new GravititeMageArmorItem(type);
    }

    @Override
    public GeoArmorRenderer<?> supplyRenderer() {
        return new GeoArmorRenderer<>(new GeoModel<GravititeMageArmorItem>() {
            @Override
            public ResourceLocation getModelResource(GravititeMageArmorItem item) {
                return MODEL;
            }

            @Override
            public ResourceLocation getTextureResource(GravititeMageArmorItem item) {
                return Recolored.of(TEXTURE, "gravitite_mage");
            }

            @Override
            public ResourceLocation getAnimationResource(GravititeMageArmorItem item) {
                return ANIMATION;
            }
        });
    }
}
