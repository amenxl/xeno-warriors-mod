package com.xenowarriors.network;

import com.xenowarriors.you.YouSlot;
import com.xenowarriors.you.YouSlots;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: the You slots screen - OPEN the list, PLAY a slot, CREATE a character in a slot, DELETE a slot, SKIN: give a slot its own skin (data.skin), DMZ_LOOK: drawn as its DragonMineZ character or not (data.dmzLook), COLOUR: its own colour (data.colour, -1 = its element's), IDLE: a borrowed idle (data.idle, see YouIdles), FEATURES: a Fox Kin's tail or a Skylander's wings and their colours (free once, then a Dragon Ball wish each time). */
public record YouActionPacket(int action, int slot, YouSlot data) {
    public static final int OPEN = 0, PLAY = 1, CREATE = 2, DELETE = 3, SKIN = 4, DMZ_LOOK = 5, COLOUR = 6, IDLE = 7, DMZ_HAIR = 8, FEATURES = 9, LOOK = 10, DLOOK = 11;

    public static void encode(YouActionPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.action); buf.writeVarInt(m.slot);
        buf.writeBoolean(m.data != null);
        if (m.data != null) m.data.write(buf);
    }
    public static YouActionPacket decode(FriendlyByteBuf buf) {
        int a = buf.readVarInt(), s = buf.readVarInt();
        return new YouActionPacket(a, s, buf.readBoolean() ? YouSlot.read(buf) : null);
    }
    public static void handle(YouActionPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) YouSlots.act(p, m.action, m.slot, m.data);
        ctx.get().setPacketHandled(true);
    }
}
