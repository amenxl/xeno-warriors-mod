package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> client: a shopkeeper's shop (shop/Shopkeepers) - what's for sale, and today's tasks. Opens (or refreshes) the screen. */
public record ShopPacket(int shop, long money, List<Line> buy, List<Line> tasks) {
    /** For sale: item + price. A task: its reward (item), what to do (text), progress have/need, done. */
    public record Line(ItemStack item, String text, long price, int have, int need, boolean done) {}

    static void lines(FriendlyByteBuf b, List<Line> l) {
        b.writeVarInt(l.size());
        for (Line x : l) { b.writeItem(x.item); b.writeUtf(x.text); b.writeVarLong(x.price); b.writeVarInt(x.have); b.writeVarInt(x.need); b.writeBoolean(x.done); }
    }

    static List<Line> lines(FriendlyByteBuf b) {
        int n = b.readVarInt();
        List<Line> l = new ArrayList<>();
        for (int i = 0; i < n; i++) l.add(new Line(b.readItem(), b.readUtf(), b.readVarLong(), b.readVarInt(), b.readVarInt(), b.readBoolean()));
        return l;
    }

    public static void encode(ShopPacket m, FriendlyByteBuf b) { b.writeVarInt(m.shop); b.writeVarLong(m.money); lines(b, m.buy); lines(b, m.tasks); }
    public static ShopPacket decode(FriendlyByteBuf b) { return new ShopPacket(b.readVarInt(), b.readVarLong(), lines(b), lines(b)); }

    public static void handle(ShopPacket m, Supplier<NetworkEvent.Context> ctx) {
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> com.xenowarriors.client.ShopScreen.show(m));
    }
}
