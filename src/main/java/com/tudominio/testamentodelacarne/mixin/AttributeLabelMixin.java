// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.PercentTiers;
import dev.shadowsoffire.attributeslib.api.IFormattableAttribute;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;

/** Apothic Attributes escribe todos los renglones de atributos (objetos, gemas, curios, efectos) con este metodo de cada uno: los porcentuales dicen ademas si son primarios o secundarios. */
@Mixin(Attribute.class)
public abstract class AttributeLabelMixin implements IFormattableAttribute {
    @Override
    public MutableComponent toComponent(AttributeModifier modifier, TooltipFlag flag) {
        return PercentTiers.mark(IFormattableAttribute.super.toComponent(modifier, flag), modifier.getOperation());
    }
}
