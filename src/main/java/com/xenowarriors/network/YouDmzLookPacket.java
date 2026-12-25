package com.xenowarriors.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: how one of your own characters looks in DragonMineZ (its saved "Character" part: hair, race, colours; empty: none), for your warriors' list. */
public record YouDmzLookPacket(int slot, CompoundTag look) {
    public static void encode(YouDmzLookPacket m, FriendlyByteBuf b) { b.writeVarInt(m.slot); b.writeNbt(m.look); }
    public static YouDmzLookPacket decode(FriendlyByteBuf b) { return new YouDmzLookPacket(b.readVarInt(), b.readNbt()); }
    public static void handle(YouDmzLookPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.compat.DmzSlotLooks.set(m.slot, m.look));
        ctx.get().setPacketHandled(true);
    }
}
