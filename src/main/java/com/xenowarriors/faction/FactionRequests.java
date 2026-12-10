package com.xenowarriors.faction;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.PhoneSidesPacket;
import com.xenowarriors.network.RequestsPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * The factions ask things of you on the phone, so you can grow your standing with them:
 * - Requests app: each faction wants some items (theirs: the Government metal and electronics, the Sky Rebellion
 *   munitions, the Sky Patrol & Skylanders sky stuff, townsfolk food and supplies). Give them for standing and Money;
 *   say no and they ask for something else in a few minutes.
 * - Side Missions app: each faction has a job - beat so many of their enemies out in the world (not on story or
 *   side missions). Take it, and when it's done the standing and Money come in by themselves.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class FactionRequests {
    private FactionRequests() {}

    public static final String PREFIX = "fac:";
    /** Standing / Money for a request, by tier (common, uncommon, rare); and for a job. */
    public static final int[] REP = {15, 25, 40}, MONEY = {100, 250, 500};
    public static final int JOB_REP = 40, JOB_MONEY = 400;
    /** After giving or saying no: the next request in this long; after a job, the next job in this long (ticks). */
    public static final long NEXT_REQUEST = 20 * 60 * 5, NEXT_JOB = 20 * 60 * 20;
    /** (Tests) requests given, jobs done. */
    public static int given, jobsDone;

    record Want(String item, int n, int tier) {}

    static final Want[][] WANTS = {
        {new Want("iron_ingot", 12, 0), new Want("copper_ingot", 20, 0), new Want("redstone", 24, 0), new Want("quartz", 16, 1), new Want("gold_ingot", 8, 1), new Want("diamond", 2, 2)},   // GOV
        {new Want("gunpowder", 10, 0), new Want("arrow", 32, 0), new Want("obsidian", 8, 1), new Want("ender_pearl", 3, 1), new Want("tnt", 4, 1), new Want("blaze_rod", 4, 2)},        // SR
        {new Want("feather", 16, 0), new Want("lapis_lazuli", 12, 0), new Want("amethyst_shard", 10, 1), new Want("glowstone_dust", 12, 1), new Want("phantom_membrane", 3, 2)},        // SKY
        {new Want("bread", 12, 0), new Want("wheat", 24, 0), new Want("oak_log", 32, 0), new Want("cooked_beef", 8, 1), new Want("leather", 8, 1), new Want("white_wool", 12, 1)},       // TOWN
    };

    record Job(String title, String what, int need) {}

    static final Job[] JOBS = {
        new Job("Clean up the corruption", "Beat Corrupted Souls, corrupted animals or Sky Rebels", 6),
        new Job("Hit the Government", "Beat Government agents", 5),
        new Job("Drive off the raiders", "Beat Sky Haters, raiders or corrupted foes", 6),
        new Job("Keep the roads safe", "Beat hostile monsters", 15),
    };

    static boolean counts(Faction f, LivingEntity dead) {
        boolean corrupted = dead instanceof com.xenowarriors.corrupted.CorruptedVillagerEntity || dead instanceof com.xenowarriors.corrupted.CorruptedSoulEntity
                || dead instanceof com.xenowarriors.corrupted.CSoulBossEntity || com.xenowarriors.corrupted.CorruptedAnimals.isCorrupted(dead);
        return switch (f) {
            case GOV -> corrupted || dead instanceof com.xenowarriors.sr.SrMemberEntity;
            case SR -> dead instanceof com.xenowarriors.gov.GovAgentEntity;
            case SKY -> corrupted || dead instanceof com.xenowarriors.npc.HumanNpcEntity h && (h.raider() || h.skyHater());
            case TOWN -> dead instanceof net.minecraft.world.entity.monster.Enemy;
        };
    }

    // ---------------------------------------------------------------- data

    static CompoundTag root(Player p) {
        CompoundTag per = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag t = per.getCompound("xw_fac_req");
        per.put("xw_fac_req", t);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, per);
        return t;
    }

    static CompoundTag of(Player p, Faction f) {
        CompoundTag r = root(p), q = r.getCompound(f.name());
        r.put(f.name(), q);
        return q;
    }

    static long now(ServerPlayer p) { return p.serverLevel().getGameTime(); }

    static Item item(CompoundTag q) { Item i = ForgeRegistries.ITEMS.getValue(new ResourceLocation(q.getString("item"))); return i == null ? Items.AIR : i; }

    /** Their current request (a new one picked when it's time). False: still waiting. */
    static boolean open(ServerPlayer p, Faction f) {
        CompoundTag q = of(p, f);
        if (q.contains("item")) return true;
        if (now(p) < q.getLong("until")) return false;
        Want[] ws = WANTS[f.ordinal()];
        Want w = ws[p.getRandom().nextInt(ws.length)];
        q.putString("item", "minecraft:" + w.item); q.putInt("n", w.n); q.putInt("tier", w.tier);
        return true;
    }

    static int have(ServerPlayer p, Item i) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.is(i)) n += s.getCount();
        return n + com.xenowarriors.compat.MissionBag.count(p, s -> s.is(i));   // (the party's Mission Bag counts as yours)
    }

    /** What the factions' open requests are still short of: {item, null, how many more, who asked}. */
    public static List<Object[]> shortfalls(ServerPlayer p) {
        List<Object[]> out = new ArrayList<>();
        for (Faction f : Faction.values()) {
            CompoundTag q = of(p, f);
            if (!q.contains("item")) continue;
            Item i = item(q);
            int gap = q.getInt("n") - have(p, i);
            if (i != Items.AIR && gap > 0) out.add(new Object[]{i, null, gap, "the " + f.title + "' request"});
        }
        return out;
    }

    // ---------------------------------------------------------------- the Requests app

    public static List<RequestsPacket.Entry> entries(ServerPlayer p) {
        List<RequestsPacket.Entry> l = new ArrayList<>();
        for (Faction f : Faction.values()) {
            CompoundTag q = of(p, f);
            if (open(p, f)) {
                Item i = item(q);
                l.add(new RequestsPacket.Entry(PREFIX + f.name(), "", f.title, new ItemStack(i), q.getInt("n"), q.getInt("tier"), have(p, i), -1));
            } else l.add(new RequestsPacket.Entry(PREFIX + f.name(), "", f.title, ItemStack.EMPTY, 0, 0, 0, (int) Math.ceil((q.getLong("until") - now(p)) / 1200.0)));
        }
        return l;
    }

    static Faction faction(String key) {
        try { return Faction.valueOf(key.substring(PREFIX.length())); } catch (Exception e) { return null; }
    }

    public static boolean give(ServerPlayer p, String key) {
        Faction f = faction(key);
        if (f == null || !open(p, f)) return false;
        CompoundTag q = of(p, f);
        Item i = item(q);
        int n = q.getInt("n"), tier = Math.max(0, Math.min(2, q.getInt("tier")));
        if (i == Items.AIR || have(p, i) < n) {
            p.displayClientMessage(Component.literal("You don't have enough yet").withStyle(ChatFormatting.RED), true);
            return false;
        }
        int left = n;
        for (ItemStack s : p.getInventory().items) if (left > 0 && s.is(i)) { int k = Math.min(left, s.getCount()); s.shrink(k); left -= k; }
        if (left > 0) com.xenowarriors.compat.MissionBag.take(p, s -> s.is(i), left);   // (the rest from the Mission Bag)
        q.remove("item");
        q.putLong("until", now(p) + NEXT_REQUEST);
        Reputation.add(p, f, REP[tier]);
        Reputation.taskDone(p, f);
        com.xenowarriors.economy.Money.add(p, MONEY[tier], true);
        p.displayClientMessage(Component.literal("The " + f.title + " thank you: +" + REP[tier] + " standing").withStyle(ChatFormatting.GREEN), false);
        given++;
        return true;
    }

    public static void decline(ServerPlayer p, String key) {
        Faction f = faction(key);
        if (f == null) return;
        CompoundTag q = of(p, f);
        q.remove("item");
        q.putLong("until", now(p) + NEXT_REQUEST);
    }

    // ---------------------------------------------------------------- the Side Missions app (jobs)

    /** status: 0 ready to take, 1 waiting (ticks), 3 on it (waitTicks = beaten so far). */
    public static List<PhoneSidesPacket.Entry> sides(ServerPlayer p) {
        List<PhoneSidesPacket.Entry> l = new ArrayList<>();
        for (Faction f : Faction.values()) {
            CompoundTag q = of(p, f);
            Job j = JOBS[f.ordinal()];
            long wait = q.getLong("jobUntil") - now(p);
            int st = q.getBoolean("job") ? 3 : wait > 0 ? 1 : 0;
            String what = st == 3 ? j.what + ": " + q.getInt("kills") + "/" + j.need : j.what + " (" + j.need + ") - +" + JOB_REP + " standing";
            l.add(new PhoneSidesPacket.Entry(PREFIX + f.name(), j.title, f.title, st, st == 3 ? q.getInt("kills") : (int) Math.max(0, Math.min(Integer.MAX_VALUE, wait)), false, what));
        }
        return l;
    }

    /** Take a faction's job. Null: taken; else why not. */
    public static String take(ServerPlayer p, int idx) {
        Faction[] fs = Faction.values();
        if (idx < 0 || idx >= fs.length) return "No such job.";
        Faction f = fs[idx];
        CompoundTag q = of(p, f);
        if (q.getBoolean("job")) return "You're already on it.";
        long wait = q.getLong("jobUntil") - now(p);
        if (wait > 0) return "The " + f.title + " have nothing for you yet - " + (wait / 1200 + 1) + " min.";
        String away = com.xenowarriors.modes.Travel.why(p);                      // (its fight may be in an arena: not from Aurora City, a Room...)
        if (away != null) return away + ".";
        if (!com.xenowarriors.item.PhoneBattery.use(p, com.xenowarriors.item.PhoneBattery.OPEN)) return "Your phone's battery is dead.";
        q.putBoolean("job", true); q.putInt("kills", 0);
        Job j = JOBS[idx];
        p.displayClientMessage(Component.literal(f.title + ": " + j.title + " - " + j.what + " (" + j.need + ")").withStyle(ChatFormatting.GOLD), false);
        FactionJobArenas.start(p, f, j.need);                                    // (its enemies to you: here if they're around, else an arena)
        return null;
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (dead.level().isClientSide) return;
        ServerPlayer p = com.xenowarriors.collection.Collection.credit(e.getSource().getEntity());
        if (p == null || (!dead.getTags().contains(FactionJobArenas.TAG) && Reputation.mission(p, dead)) || com.xenowarriors.tower.Tower.is(dead.level()) || com.xenowarriors.vr.Vr.inVr(dead)) return;
        for (Faction f : Faction.values()) {
            CompoundTag q = of(p, f);
            if (!q.getBoolean("job") || !counts(f, dead)) continue;
            int k = q.getInt("kills") + 1;
            Job j = JOBS[f.ordinal()];
            if (k < j.need) { q.putInt("kills", k); p.displayClientMessage(Component.literal(f.title + ": " + k + "/" + j.need).withStyle(ChatFormatting.GRAY), true); continue; }
            q.putBoolean("job", false); q.remove("kills");
            q.putLong("jobUntil", now(p) + NEXT_JOB);
            Reputation.add(p, f, JOB_REP);
            Reputation.taskDone(p, f);
            com.xenowarriors.economy.Money.add(p, JOB_MONEY, true);
            p.displayClientMessage(Component.literal(f.title + ": " + j.title + " done! +" + JOB_REP + " standing").withStyle(ChatFormatting.GREEN), false);
            jobsDone++;
        }
    }

    /** On this faction's job now. */
    static boolean onJob(ServerPlayer p, Faction f) { return of(p, f).getBoolean("job"); }

    /** How many more the job needs. */
    static int jobLeft(ServerPlayer p, Faction f) { return JOBS[f.ordinal()].need - of(p, f).getInt("kills"); }

    /** (Tests) ready now. */
    public static void readyForTest(ServerPlayer p) { for (Faction f : Faction.values()) { CompoundTag q = of(p, f); q.remove("until"); q.remove("jobUntil"); q.remove("item"); q.remove("job"); } }
}
