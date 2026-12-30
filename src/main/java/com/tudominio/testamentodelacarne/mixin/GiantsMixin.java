// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.boss.GodBossEntity;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A la forma final de los dioses se le puede pegar en cualquier parte del cuerpo (ver GodBossEntity.addGiants). */
@Mixin(Level.class)
public abstract class GiantsMixin {
    @Inject(method = "m_6249_", remap = false, at = @At("RETURN")) // getEntities(Entity, AABB, Predicate)
    private void tcorigenes$giants(Entity except, AABB box, Predicate<? super Entity> filter, CallbackInfoReturnable<List<Entity>> info) {
        GodBossEntity.addGiants((Level) (Object) this, box, EntityTypeTest.forClass(Entity.class), giant -> giant != except && filter.test(giant), info.getReturnValue());
    }

    @Inject(method = "m_260826_", remap = false, at = @At("TAIL")) // getEntities(EntityTypeTest, AABB, Predicate, List, int)
    private <T extends Entity> void tcorigenes$giantsOfType(EntityTypeTest<Entity, T> type, AABB box, Predicate<? super T> filter, List<? super T> found, int most, CallbackInfo info) {
        if (found.size() < most) {
            GodBossEntity.addGiants((Level) (Object) this, box, type, filter, found);
        }
    }
}
