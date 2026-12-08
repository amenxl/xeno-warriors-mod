package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.BoundsPacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The invisible edge of a story mission's place (and its hub, side missions included) is shown: a wall of Karma light
 * in the storyline's colour, like the walls of a split fight - glowing up as you get close (client BoundsClient).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MissionBounds {
    private MissionBounds() {}

    private static final Map<UUID, String> SENT = new HashMap<>();
    /** (Tests) edges sent. */
    public static int sent;

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 20 != 9) return;
        StoryRun.Run r = StoryRun.runOf(p);
        String key = r == null || r.place == null ? "" : r.slot + "|" + r.place + "|" + r.path;
        if (key.equals(SENT.getOrDefault(p.getUUID(), ""))) return;
        SENT.put(p.getUUID(), key);
        if (key.isEmpty()) { ModNetwork.sendToPlayer(new BoundsPacket(false, 0, 0, 0, 0, 0, 0), p); return; }
        BlockPos c = StoryScenes.center(r.slot, r.place);
        int color = KarmaWallBlock.COLORS[KarmaWallBlock.tintFor(r.path)];
        ModNetwork.sendToPlayer(new BoundsPacket(true, c.getX() + 0.5, c.getZ() + 0.5, StoryRun.edge(r), StoryScenes.Y - 2, StoryScenes.Y + StoryRun.ISLAND_CEILING, color), p);
        sent++;
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) { SENT.remove(e.getEntity().getUUID()); }

    public static void serverReset() { SENT.clear(); }
}
