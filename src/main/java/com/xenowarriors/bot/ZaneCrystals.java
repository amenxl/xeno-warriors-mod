package com.xenowarriors.bot;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.ka.Element;
import com.xenowarriors.network.RequestsPacket;
import com.xenowarriors.party.Bonds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Zane and Element Crystals (Season 3). In the phone's Requests app he asks you for the crystals Spell Casters drop
 * (big requests). At max bond with him (100) he works crystals for you - for the materials he asks:
 * <ul>
 * <li>a crystal of the element you pick (40 Corrupted Shards and 20 Sky Crystals);</li>
 * <li>or he puts that element straight into your own character as its second element (the same);</li>
 * <li>or he takes a crystal's element back out of your character (20 Corrupted Shards and 10 Sky Crystals) - so you
 * can take another.</li>
 * </ul>
 * Each piece of work: a short wait before the next (Zane needs a rest too).
 */
public final class ZaneCrystals {
    private ZaneCrystals() {}

    public static final String KEY = "zane";
    public static final int BOND = Bonds.MAX;
    public static final int MAKE_CORRUPTED = 40, MAKE_SKY = 20, REMOVE_CORRUPTED = 20, REMOVE_SKY = 10;
    /** Between two pieces of his work (minutes). */
    public static final int REST_MIN = 10;
    /** How likely a request from Zane is for crystals (with Season 3 unlocked). */
    static final float CRYSTAL_ASK = 0.5F;
    /** The services' keys in the app ("zane:make:fire"...). */
    public static final String MAKE = "zane:make", SECOND = "zane:second", REMOVE = "zane:remove";

    /** The elements he can make a crystal of (everything but Corruption and Void). */
    public static final Element[] CHOICES = java.util.Arrays.stream(Element.values()).filter(e -> e != Element.CORRUPTION && e != Element.VOID).toArray(Element[]::new);

    static boolean season(ServerPlayer p) { return com.xenowarriors.character.Seasons.unlocked(p.server, com.xenowarriors.foes.Foes.SEASON); }

    /** His crystal work is open to you: Season 3, and bond 100 with him. */
    public static boolean open(ServerPlayer p) { return season(p) && Bonds.level(p, KEY) >= BOND; }

    static Item corrupted() { return com.xenowarriors.item.ModItems.CORRUPTED_SHARD.get(); }
    static Item sky() { return com.xenowarriors.item.ModItems.SKY_CRYSTAL.get(); }

    /** A crystal request from him: one of the elements the Spell Casters carry (they drop those), 1-3 of them. */
    static Element requestElement(ServerPlayer p) { return Element.HUMAN[p.getRandom().nextInt(Element.HUMAN.length)]; }

    private static long restUntil(ServerPlayer p) { return p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getLong("xw_zane_rest"); }

    /** The app's entries for his work (when it's open to you). have: 1 if you have the materials. minutes: -1 ready, else his rest. */
    static List<RequestsPacket.Entry> entries(ServerPlayer p) {
        List<RequestsPacket.Entry> l = new ArrayList<>();
        if (!open(p)) return l;
        long t = p.server.overworld().getGameTime(), rest = restUntil(p);
        int wait = t < rest ? (int) Math.ceil((rest - t) / 1200.0) : -1;
        int c = BotItemRequests.have(p, corrupted()), s = BotItemRequests.have(p, sky());
        int canMake = c >= MAKE_CORRUPTED && s >= MAKE_SKY ? 1 : 0, canRemove = c >= REMOVE_CORRUPTED && s >= REMOVE_SKY ? 1 : 0;
        String zane = CharacterType.ZANE.getDisplayName().getString();
        l.add(new RequestsPacket.Entry(MAKE, CharacterType.ZANE.getId(), zane + ": make a crystal", new ItemStack(com.xenowarriors.you.YouItems.ELEMENT_CRYSTAL.get()), 0, 4, canMake, wait));
        var you = com.xenowarriors.you.You.slot(p);
        if (you != null && you.element2 == null) l.add(new RequestsPacket.Entry(SECOND, CharacterType.ZANE.getId(), zane + ": give " + you.name + " a second element", new ItemStack(com.xenowarriors.you.YouItems.ELEMENT_CRYSTAL.get()), 0, 5, canMake, wait));
        if (you != null && you.element2 != null) l.add(new RequestsPacket.Entry(REMOVE, CharacterType.ZANE.getId(), zane + ": take out " + you.name + "'s " + you.element2.title(), new ItemStack(corrupted()), 0, 6, canRemove, wait));
        return l;
    }

    /** (Tests) */
    public static int made, given, removed;

    /** One of his services ("zane:make:fire", "zane:second:ice", "zane:remove"): takes the materials, does the work. */
    static boolean serve(ServerPlayer p, String key) {
        if (!open(p)) { p.displayClientMessage(Component.literal("Zane only does crystal work for his closest friends (bond " + BOND + ")").withStyle(ChatFormatting.RED), true); return false; }
        long t = p.server.overworld().getGameTime();
        if (t < restUntil(p)) { p.displayClientMessage(Component.literal("Zane's resting - ask again in a few minutes").withStyle(ChatFormatting.GRAY), true); return false; }
        String[] parts = key.split(":");
        String what = parts.length > 1 ? parts[1] : "";
        Element el = parts.length > 2 ? Element.byId(parts[2]) : null;
        boolean remove = what.equals("remove");
        int needC = remove ? REMOVE_CORRUPTED : MAKE_CORRUPTED, needS = remove ? REMOVE_SKY : MAKE_SKY;
        if (!remove && (el == null || !java.util.Arrays.asList(CHOICES).contains(el))) return false;
        if (BotItemRequests.have(p, corrupted()) < needC || BotItemRequests.have(p, sky()) < needS) {
            p.displayClientMessage(Component.literal("Zane needs " + needC + " Corrupted Shards and " + needS + " Sky Crystals for that").withStyle(ChatFormatting.RED), true);
            return false;
        }
        String no = what.equals("second") ? com.xenowarriors.you.YouItems.giveSecond(p, el, false) : remove ? com.xenowarriors.you.YouItems.removeSecond(p, false) : null;
        if (no != null) { p.displayClientMessage(Component.literal(no).withStyle(ChatFormatting.RED), true); return false; }
        BotItemRequests.take(p, corrupted(), null, needC);
        BotItemRequests.take(p, sky(), null, needS);
        switch (what) {
            case "make" -> {
                ItemStack c = com.xenowarriors.you.YouItems.crystal(el);
                if (!p.getInventory().add(c)) p.drop(c, false);
                p.sendSystemMessage(Component.literal("Zane worked the shards into a " + el.title() + " Crystal for you!").withStyle(st -> st.withColor(el.color)));
                made++;
            }
            case "second" -> { com.xenowarriors.you.YouItems.giveSecond(p, el, true); p.sendSystemMessage(Component.literal("(Zane's work)").withStyle(ChatFormatting.DARK_PURPLE)); given++; }
            default -> { com.xenowarriors.you.YouItems.removeSecond(p, true); p.sendSystemMessage(Component.literal("(Zane drew it back out - you can take another crystal now)").withStyle(ChatFormatting.DARK_PURPLE)); removed++; }
        }
        var pers = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        pers.putLong("xw_zane_rest", t + REST_MIN * 1200L);
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, pers);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1F, 1.3F);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.5F);
        BotItemRequests.open(p);
        return true;
    }

    /** (Tests) no rest wait. */
    public static void restForTest(ServerPlayer p) {
        var pers = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        pers.remove("xw_zane_rest");
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, pers);
    }
}
