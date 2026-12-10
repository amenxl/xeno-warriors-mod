package com.xenowarriors.story;

import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;

import java.util.Set;

/**
 * The show's title cards (the user's art, textures/gui/titlecard/<key>.png): the first time someone shows up in your
 * story - met, standing in a scene, or one of the foes you fight - their card slides across the screen (client
 * TitleCardOverlay), once per player - ever (through dying and coming back too). Season 2 storylines use the Season 2 cards (Rhalix, Kyrie, Sintrie), and Rhalix's
 * Lunar training his Moon Goddess Apprentice card.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = com.xenowarriors.XenoWarriors.MOD_ID, bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.FORGE)
public final class StoryCards {
    private StoryCards() {}

    /** Every card there is. */
    public static final Set<String> CARDS = Set.of("ava", "chase", "euphoria", "fox_girl", "garry", "gracie", "keita", "moon_goddess", "kiara", "kyle",
            "kyrie", "kyrie_s2", "lexy", "logan", "maddie", "max", "max_s2", "persephone", "ranrea", "sainea", "koixea", "rhalix", "rhalix_s2", "rhalix_lunar",
            "sam", "senju", "stevie", "technica", "ultima", "xylan", "yuri", "zack", "zane", "kaeru", "kaitlyn", "kill", "mimicry", "athrea", "sky_haters", "farm_flyer",
            "xwr_ff", "xwr_sp", "xwr_sr", "xwr_gov", "recarnetwork", "mikiko", "mikiko_young",
            "id_rhalix", "id_max", "id_sam", "id_koixea", "id_sainea", "id_kyle", "id_sku");
    static final String SEEN = "xw_cards_seen";
    /** (Tests) cards shown. */
    public static int shown;

    /** The card for a story person ("rhalix", "rhalix:soul", "npc:moon_goddess", "maddie_guard") in this storyline, or null. */
    public static String cardFor(String token, String path, String missionId) {
        if (token == null) return null;
        String k = token.startsWith("npc:") ? token.substring(4) : StoryRun.bodyOf(token);
        if (k.equals("maddie_guard")) k = "maddie";
        boolean s2 = path != null && path.startsWith("s2");
        if (k.equals("rhalix") && "b3m".equals(missionId)) return "rhalix_lunar";
        if (s2 && CARDS.contains(k + "_s2")) return k + "_s2";
        return CARDS.contains(k) ? k : null;
    }

    /** A foe's entity id ("xenowarriors:sr_logan") to its card, if it's someone with one. */
    public static String cardForEntity(String id, String path) {
        if (id == null) return null;
        String p = id.substring(id.indexOf(':') + 1);
        for (String part : p.split("_")) { String c = cardFor(part, path, null); if (c != null) return c; }
        return null;
    }

    /** Shows the card if this player hasn't seen it. */
    public static void show(ServerPlayer p, String card) {
        if (card == null || p instanceof FakePlayer || !CARDS.contains(card)) return;
        if (seen(p, card)) return;
        net.minecraft.nbt.CompoundTag root = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        ListTag seen = root.getList(SEEN, 8);
        seen.add(StringTag.valueOf(card));
        root.put(SEEN, seen);
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, root);
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.TitleCardPacket(card), p);
        long now = p.serverLevel().getGameTime();
        UNTIL.merge(p.getUUID(), now + CARD_TICKS, (was, add) -> Math.max(was, now) + CARD_TICKS);   // (one after another on their screen)
        shown++;
    }

    /** How long a card's on screen (client TitleCardOverlay: in, hold, out). */
    public static final int CARD_TICKS = 72;
    /** Till when each player has a title card up (a story fight waits for it). */
    private static final java.util.Map<java.util.UUID, Long> UNTIL = new java.util.HashMap<>();

    /** A title card on their screen right now. */
    public static boolean showing(ServerPlayer p) {
        Long u = UNTIL.get(p.getUUID());
        if (u == null) return false;
        if (u <= p.serverLevel().getGameTime()) { UNTIL.remove(p.getUUID()); return false; }
        return true;
    }

    /** Something else on their screen the fight waits for (a mission's loading screen): this many ticks from now. */
    public static void hold(ServerPlayer p, int ticks) {
        long now = p.serverLevel().getGameTime();
        UNTIL.merge(p.getUUID(), now + ticks, (was, add) -> Math.max(was, now) + ticks);
    }

    /** They clicked it away: what's left on their screen now. */
    public static void skipped(ServerPlayer p, int left) {
        Long u = UNTIL.get(p.getUUID());
        if (u == null) return;
        long now = p.serverLevel().getGameTime();
        UNTIL.put(p.getUUID(), Math.min(u, now + Math.max(0, Math.min(left, 6 * CARD_TICKS))));
        skips++;
    }

    /** (Tests) cards clicked away. */
    public static int skips;

    public static void serverReset() { UNTIL.clear(); }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onStopped(net.minecraftforge.event.server.ServerStoppedEvent e) { serverReset(); }

    /**
     * Seen this card already - ever (kept where it lasts through dying: it used to be forgotten when you respawned, so
     * the cards came back; the old list still counts).
     */
    public static boolean seen(ServerPlayer p, String card) {
        for (ListTag l : new ListTag[]{p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getList(SEEN, 8), p.getPersistentData().getList(SEEN, 8)})
            for (int i = 0; i < l.size(); i++) if (l.getString(i).equals(card)) return true;
        return false;
    }

    /** (Tests) forget the cards this player has seen. */
    public static void forgetForTest(ServerPlayer p) {
        p.getPersistentData().remove(SEEN);
        net.minecraft.nbt.CompoundTag root = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        root.remove(SEEN);
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, root);
    }

    /** A storyline's own Xeno Warriors Recarnet logo (the user's: red and orange the Freedom Fighters, purple and yellow the Sky Patrol, dark red and grey the SR, green and purple the Government), shown when you start it. */
    public static String logoFor(String path) {
        if (path == null) return null;
        return switch (path) {
            case "mikiko", "s2_blade", "s2_ffr" -> "xwr_ff";
            case "rhalix", "s2_sp", "s2_spr" -> "xwr_sp";
            case "sr" -> "xwr_sr";
            case "gov" -> "xwr_gov";
            default -> null;
        };
    }

    /** The first time you join: RecarNetwork's logo (the channel that makes the show). */
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onLogin(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !"1".equals(System.getenv("XW_UITEST"))) show(p, "recarnetwork");   // (not in the UI tests: it would sit over their first shots)
    }
}
