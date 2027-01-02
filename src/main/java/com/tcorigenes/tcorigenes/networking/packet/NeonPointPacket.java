// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.NeonPoint;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** El punto que hay que golpear ahora en el neon que esta minando (realm.NeonMining). done en -1: ninguno. */
public record NeonPointPacket(BlockPos pos, Vec3 point, Direction face, int done) {
    public static final NeonPointPacket NONE = new NeonPointPacket(BlockPos.ZERO, Vec3.ZERO, Direction.UP, -1);

    public NeonPointPacket(FriendlyByteBuf buf) {
        this(buf.readBlockPos(), new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readEnum(Direction.class), buf.readVarInt());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos).writeDouble(point.x).writeDouble(point.y).writeDouble(point.z);
        buf.writeEnum(face).writeVarInt(done);
    }

    public boolean handle(Supplier<Context> supplier) {
        Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> NeonPoint.set(this)));
        context.setPacketHandled(true);
        return true;
    }
}
