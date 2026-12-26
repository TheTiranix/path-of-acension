// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.TimeCommand;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** /time cambia la hora de la dimension donde se escribe, que ahora es solo de ella (ver DayClock); el de vanilla se la cambia a todas. */
@Mixin(TimeCommand.class)
public abstract class TimeCommandMixin {
    @Redirect(method = {"m_139077_", "m_139082_"}, remap = false, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;m_129785_()Ljava/lang/Iterable;", remap = false)) // setTime, addTime
    private static Iterable<ServerLevel> tcorigenes$here(MinecraftServer server, CommandSourceStack source, int time) {
        return List.of(source.getLevel());
    }
}
