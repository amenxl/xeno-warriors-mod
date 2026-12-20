package com.xenowarriors.collection;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.stats.Stat;
import com.xenowarriors.stats.Stats;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.advancements.FrameType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Minecraft achievements (advancements - vanilla's and every other mod's, ours too) count for you: earning one gives
 * stat XP right away, and it goes in the Collection worth points by how hard it is (Easy 1, Normal 2, Hard 4, Very
 * Hard 8). Every 10 points: a Collection stat bonus, the same as every 100 enemies defeated. Recipe unlocks (no
 * display) don't count. Ones you already had before this came in are counted once, on your next login.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Achievements {
    public static final String KEY = "xw_achievements", POINTS = "xw_achievement_points";
    public static final String[] TIERS = {"Easy", "Normal", "Hard", "Very Hard"};
    public static final int[] TIER_POINTS = {1, 2, 4, 8};
    /** Stat XP on earning one, as a share of a level: Easy / Normal in one random stat, Hard / Very Hard in every stat. */
    static final float[] XP_SHARE = {0.25F, 0.5F, 0.5F, 1.0F};
    public static final int EVERY = 10;
    /** (Tests) */
    public static int earned, bonuses;

    private Achievements() {}

    private static CompoundTag root(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); }

    public static int points(Player p) { return root(p).getInt(POINTS); }

    public static boolean credited(Player p, String id) { return root(p).getCompound(KEY).contains(id); }

    /** 0 Easy .. 3 Very Hard; -1: not an achievement (a recipe unlock, or nothing shown). */
    public static int tier(Advancement a) {
        DisplayInfo d = a == null ? null : a.getDisplay();
        if (d == null) return -1;
        int t;
        if (d.getFrame() == FrameType.CHALLENGE) t = 3;
        else if (d.getFrame() == FrameType.GOAL) t = 2;
        else t = depth(a) >= 4 ? 1 : 0;                                    // (a task far down its tree: more to do before it)
        if (d.isHidden() && t < 3) t++;                                    // (a secret one: harder to come by)
        return t;
    }

    private static int depth(Advancement a) {
        int n = 0;
        for (Advancement p = a.getParent(); p != null && n < 64; p = p.getParent()) n++;
        return n;
    }

    @SubscribeEvent
    public static void onEarn(AdvancementEvent.AdvancementEarnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        credit(p, e.getAdvancement(), true);
    }

    /** Ones earned before this existed (or while it missed them): counted once, quietly, with one line about it. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 200 != 60) return;
        int n = 0, pts = 0, before = points(p);
        for (Advancement a : p.server.getAdvancements().getAllAdvancements()) {
            if (tier(a) < 0 || credited(p, a.getId().toString()) || !p.getAdvancements().getOrStartProgress(a).isDone()) continue;
            pts += credit(p, a, false);
            n++;
        }
        if (n == 0) return;
        int got = (before + pts) / EVERY - before / EVERY;
        p.sendSystemMessage(Component.literal("Achievements you already had now count: " + n + " (+" + pts + " Collection points"
                + (got > 0 ? ", " + got + " stat bonus" + (got == 1 ? "" : "es") : "") + ")").withStyle(ChatFormatting.GOLD));
    }

    /** Counts one achievement (once): its XP, its points, and any Collection bonus that brings. Returns the points. */
    public static int credit(ServerPlayer p, Advancement a, boolean live) {
        int t = tier(a);
        if (t < 0) return 0;
        String id = a.getId().toString();
        CompoundTag root = root(p);
        CompoundTag done = root.getCompound(KEY);
        if (done.contains(id)) return 0;
        done.putByte(id, (byte) t);
        root.put(KEY, done);
        int before = root.getInt(POINTS), after = before + TIER_POINTS[t];
        root.putInt(POINTS, after);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, root);
        earned++;
        String xp = giveXp(p, t);
        if (live) {
            Component title = a.getDisplay() == null ? Component.literal(id) : a.getDisplay().getTitle();
            p.sendSystemMessage(Component.literal("Achievement bonus (" + TIERS[t] + "): ").withStyle(ChatFormatting.GOLD)
                    .append(Component.empty().append(title).withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(" - " + xp + ", +" + TIER_POINTS[t] + " Collection point" + (TIER_POINTS[t] == 1 ? "" : "s")).withStyle(ChatFormatting.GOLD)));
        }
        for (int k = (before / EVERY + 1) * EVERY; k <= after; k += EVERY) {
            bonuses++;
            String b = Collection.statBonus(p);
            if (live) {
                p.sendSystemMessage(Component.literal(k + " achievement points! Collection bonus: " + b).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.3F);
            }
        }
        return TIER_POINTS[t];
    }

    /** The stat XP for one of this tier; what it gave, e.g. "+half a level of Attack XP". */
    private static String giveXp(ServerPlayer p, int t) {
        float share = XP_SHARE[t];
        if (t <= 1) {
            Stat s = Stat.values()[p.getRandom().nextInt(Stat.values().length)];
            Stats.addXp(p, s, share * s.needed(Stats.level(p, s)));
            return "+" + shareWords(share) + " of " + nice(s) + " XP";
        }
        for (Stat s : Stat.values()) Stats.addXp(p, s, share * s.needed(Stats.level(p, s)));
        return "+" + shareWords(share) + " of XP in every stat";
    }

    private static String shareWords(float f) { return f >= 1F ? "a level" : f >= 0.5F ? "half a level" : "a quarter level"; }

    private static String nice(Stat s) { return s.name().charAt(0) + s.name().substring(1).toLowerCase(); }

    /** For the Collection screen: every achievement in this world, its tier and whether you've earned it (by mod, then id). */
    public record Entry(Component title, Component desc, int tier, boolean done) {}

    public static List<Entry> list(ServerPlayer p) {
        List<Advancement> all = new ArrayList<>();
        for (Advancement a : p.server.getAdvancements().getAllAdvancements()) if (tier(a) >= 0) all.add(a);
        all.sort(Comparator.comparing((Advancement a) -> a.getId().getNamespace().equals("minecraft") ? 0 : a.getId().getNamespace().equals(XenoWarriors.MOD_ID) ? 1 : 2)
                .thenComparing(a -> a.getId().toString()));
        List<Entry> out = new ArrayList<>();
        for (Advancement a : all) {
            DisplayInfo d = a.getDisplay();
            boolean done = credited(p, a.getId().toString()) || p.getAdvancements().getOrStartProgress(a).isDone();
            boolean secret = d.isHidden() && !done;                            // (a secret one stays secret till you have it)
            out.add(new Entry(secret ? Component.literal("???") : d.getTitle(), secret ? Component.literal("A secret achievement") : d.getDescription(), tier(a), done));
        }
        return out;
    }
}
