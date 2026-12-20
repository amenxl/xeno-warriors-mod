package com.xenowarriors.story;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.npc.HumanNpcEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.UUID;

/**
 * Kusini's Farm (Fox Girl's farm, in Mikiko's story). Talk to her at Mikiko's storyline hub and ask for a phone: she
 * hands you her old one - a cracked brick phone that still works - and you get her KF app. Through it (or when she
 * calls, which is rare) she asks you to take farm supplies to a customer: a crate in your bag, a customer somewhere
 * out there (glowing, "KF Customer"). Hand it over (right-click them) for pay and bond with Fox Girl. Turn one down
 * (or run out of time) and she hands it to Mikiko, or Zane and the Gang Brothers if you've met them - and if there's
 * nobody, it comes out of your paycheck.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FoxGirlFarm {
    private FoxGirlFarm() {}

    public static final String KEY = "xw_kf", CRATE = "xw_kf_crate", CUSTOMER = "xw_kf_customer";
    /** How long a delivery may take; the least wait between two of her calls (they're rare); asking again from the app. */
    public static final int TIME = 20 * 60 * 10, CALL_GAP = 20 * 60 * 90, ASK_GAP = 20 * 60 * 4;
    public static final float CALL_CHANCE = 0.03F, BOND = 25F;
    public static final int PAY = 180, DOCK = 120;
    private static final String[] GOODS = {"wheat", "eggs", "milk", "carrots", "potatoes", "hay bales", "pumpkins", "apples", "seeds", "honey"};
    private static final String[] NAMES = {"Mrs. Hanabi", "Old Ruto", "Kenji's Diner", "the Bakery", "Sora's Stall", "Grandpa Ito", "the Market", "Mina's Cafe"};
    /** (Tests) deliveries made, handed on, docked from pay, calls made. */
    public static int delivered, handedOn, docked, calls;

    static CompoundTag root(Player p) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!pers.contains(KEY)) { pers.put(KEY, new CompoundTag()); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers); }
        return pers.getCompound(KEY);
    }

    /** You have her phone (and the KF app). */
    public static boolean app(Player p) { return root(p).getBoolean("app"); }

    private static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    /** At Mikiko's storyline hub, talking to Fox Girl: her farm's choices come first. */
    static boolean here(ServerPlayer p) {
        StoryRun.Run r = StoryRun.runOf(p);
        return r != null && r.hub && ("mikiko".equals(r.path) || "farm".equals(r.place));   // (any season's visit to the farm: she's in her store)
    }

    /** What she offers: her old phone (once), a delivery, the front desk - or her usual (side mission, a race). */
    static void talk(ServerPlayer p, List<String> kinds, List<String> labels, List<StoryDefs.Line> lines) {
        if (!app(p)) { kinds.add(0, "kf_phone"); labels.add(0, "Ask for a phone"); }
        else { kinds.add(0, "kf_job"); labels.add(0, "Any deliveries? (Kusini's Farm)"); }
        kinds.add(1, "kf_desk"); labels.add(1, "Work the front desk");
        lines.add(0, new StoryDefs.Line("fox_girl", null, "Kusini's Farm's open - what do you need?", java.util.Map.of(), null, null, List.of()));
    }

    /** One of her farm choices was picked. */
    static void choose(ServerPlayer p, String kind) {
        switch (kind) {
            case "kf_phone" -> givePhone(p);
            case "kf_job" -> ask(p);
            case "kf_desk" -> FrontDesk.start(p);
            default -> {}
        }
    }

    static void givePhone(ServerPlayer p) {
        CompoundTag r = root(p);
        if (r.getBoolean("app")) return;
        r.putBoolean("app", true);
        ItemStack ph = com.xenowarriors.item.PhoneItem.foxGirls();
        if (!p.getInventory().add(ph)) p.drop(ph, false);
        say(p, "A phone? ...Here, take my old one. The screen's cracked and it's older than you, but it works. I put my farm's app on it - KF. I'll call when I need a hand.");
        p.sendSystemMessage(Component.literal("Got Fox Girl's old phone - and the KF (Kusini's Farm) app.").withStyle(ChatFormatting.GOLD));
        sync(p);
    }

    private static void say(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal("Fox Girl: ").withStyle(ChatFormatting.GOLD).append(Component.literal(text).withStyle(ChatFormatting.WHITE)));
    }

    // ---------------------------------------------------------------- a delivery

    public static boolean onJob(Player p) { return root(p).contains("job"); }

    /** From the app or at the hub: asking her for a delivery. */
    public static void ask(ServerPlayer p) {
        if (!app(p)) return;
        CompoundTag r = root(p);
        if (r.contains("job")) { say(p, "You've still got one out - " + r.getCompound("job").getString("for") + "'s waiting!"); return; }
        if (r.contains("offer")) { sync(p); return; }
        long wait = r.getLong("askAt") + ASK_GAP - now(p);
        if (wait > 0 && !p.isCreative()) { say(p, "Nothing right now. Check back in " + (wait / 1200 + 1) + " min."); return; }
        r.putLong("askAt", now(p));
        offer(p, false);
        accept(p);
    }

    /** Lines up a delivery (she called, or you asked). */
    static void offer(ServerPlayer p, boolean call) {
        CompoundTag o = new CompoundTag();
        var rnd = p.getRandom();
        o.putString("what", (2 + rnd.nextInt(4)) + " crates of " + GOODS[rnd.nextInt(GOODS.length)]);
        o.putString("for", NAMES[rnd.nextInt(NAMES.length)]);
        o.putLong("at", now(p));
        root(p).put("offer", o);
        if (call) {
            calls++;
            com.xenowarriors.bot.BotRequests.send(p, new com.xenowarriors.network.RequestPopupPacket("📞 Fox Girl (KF) is calling",
                    "A delivery: " + o.getString("what") + " for " + o.getString("for") + ". Take it?", "/xenokf yes", "/xenokf no", 20 * 30, 0xFFE8801A));
            var tone = com.xenowarriors.item.PhoneSettings.tone(p);
            float vol = com.xenowarriors.item.PhoneSettings.VOLUME_MULT[com.xenowarriors.item.PhoneSettings.get(p, com.xenowarriors.item.PhoneSettings.VOLUME)];
            for (int i = 0; i < tone.notes().length; i++) {
                float n = tone.notes()[i];
                if (n > 0 && vol > 0) com.xenowarriors.skill.ServerScheduler.later(i * tone.speed(), () -> p.playNotifySound(tone.sound(), SoundSource.PLAYERS, 0.9F * vol, n));
            }
        }
        sync(p);
    }

    /** You took it: a crate in your bag, the customer out there. */
    public static void accept(ServerPlayer p) {
        CompoundTag r = root(p), o = r.getCompound("offer");
        com.xenowarriors.network.RequestPopupPacket.dismiss(p, "/xenokf yes");
        if (!r.contains("offer") || r.contains("job")) return;
        r.remove("offer");
        ServerLevel l = p.serverLevel();
        BlockPos at = spot(l, p);
        if (at == null) { say(p, "Hm, no customers out this way. Never mind!"); sync(p); return; }
        HumanNpcEntity c = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(l);
        if (c == null) return;
        c.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getRandom().nextFloat() * 360F, 0);
        c.addTag(CUSTOMER);
        c.setCustomName(Component.literal("KF Customer: " + o.getString("for")).withStyle(ChatFormatting.GOLD));
        c.setCustomNameVisible(true);
        c.setPersistenceRequired();
        c.setGlowingTag(true);
        c.getPersistentData().putUUID("xw_kf_for", p.getUUID());
        l.addFreshEntity(c);
        ItemStack crate = new ItemStack(Items.BARREL);
        crate.getOrCreateTag().putBoolean(CRATE, true);
        crate.setHoverName(Component.literal("KF Delivery: " + o.getString("what")).withStyle(ChatFormatting.GOLD));
        if (!p.getInventory().add(crate)) p.drop(crate, false);
        CompoundTag job = o.copy();
        job.putLong("pos", at.asLong());
        job.putUUID("npc", c.getUUID());
        job.putLong("until", now(p) + TIME);
        job.putString("dim", l.dimension().location().toString());
        r.put("job", job);
        say(p, "Thanks! " + o.getString("what") + " for " + o.getString("for") + " - they're about " + (int) Math.sqrt(at.distSqr(p.blockPosition())) + " blocks " + dir(p.blockPosition(), at) + ". Ten minutes, okay?");
        sync(p);
    }

    /** A spot 50-110 blocks away, on the ground. */
    static BlockPos spot(ServerLevel l, ServerPlayer p) {
        for (int t = 0; t < 12; t++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, d = 50 + p.getRandom().nextInt(60);
            int x = (int) (p.getX() + Math.cos(a) * d), z = (int) (p.getZ() + Math.sin(a) * d);
            l.getChunk(x >> 4, z >> 4);
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (y > l.getMinBuildHeight() + 1 && !l.getBlockState(pos.below()).liquid() && l.getBlockState(pos).isAir()) return pos;
        }
        return null;
    }

    static String dir(BlockPos from, BlockPos to) {
        double a = Math.toDegrees(Math.atan2(to.getZ() - from.getZ(), to.getX() - from.getX()));
        String[] d = {"east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"};
        return d[Math.floorMod((int) Math.round(a / 45.0), 8)];
    }

    /** Is this person one of her customers? */
    public static boolean customer(HumanNpcEntity h) { return h.getTags().contains(CUSTOMER); }

    /** You right-clicked a customer: the delivery, if it's theirs and you have the crate. */
    public static void deliver(ServerPlayer p, HumanNpcEntity c) {
        CompoundTag r = root(p);
        CompoundTag job = r.getCompound("job");
        if (!r.contains("job") || !job.hasUUID("npc") || !job.getUUID("npc").equals(c.getUUID())) {
            p.displayClientMessage(Component.literal(c.getName().getString() + ": \"I'm waiting on a Kusini's Farm delivery.\"").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!takeCrate(p)) { p.displayClientMessage(Component.literal("You don't have the KF delivery crate").withStyle(ChatFormatting.RED), true); return; }
        r.remove("job");
        com.xenowarriors.economy.Money.add(p, PAY, true);
        com.xenowarriors.party.Bonds.addXp(p, "fox_girl", BOND);
        delivered++;
        p.displayClientMessage(Component.literal(c.getName().getString().replace("KF Customer: ", "") + ": \"Right on time - thank Fox Girl for me!\"").withStyle(ChatFormatting.GREEN), false);
        p.sendSystemMessage(Component.literal("Delivered for Kusini's Farm: +" + PAY + " Money, bond with Fox Girl up.").withStyle(ChatFormatting.GOLD));
        p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8F, 1.1F);
        leave(c);
        sync(p);
    }

    private static void leave(HumanNpcEntity c) {
        c.removeTag(CUSTOMER);
        c.setGlowingTag(false);
        c.setCustomName(null);
        com.xenowarriors.skill.ServerScheduler.later(20 * 20, () -> { if (c.isAlive()) c.discard(); });   // (off home with it)
    }

    static boolean takeCrate(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.hasTag() && s.getTag().getBoolean(CRATE)) { s.shrink(1); return true; }
        }
        return false;
    }

    /** You turned it down (or the time ran out): someone else takes it - or it comes out of your pay. */
    public static void decline(ServerPlayer p) {
        CompoundTag r = root(p);
        com.xenowarriors.network.RequestPopupPacket.dismiss(p, "/xenokf yes");
        CompoundTag job = r.contains("job") ? r.getCompound("job") : r.contains("offer") ? r.getCompound("offer") : null;
        if (job == null) return;
        boolean late = r.contains("job");
        r.remove("job"); r.remove("offer");
        if (late) {                                                               // (the crate and the customer go)
            takeCrate(p);
            if (job.hasUUID("npc")) for (ServerLevel l : p.server.getAllLevels())
                if (l.getEntity(job.getUUID("npc")) instanceof HumanNpcEntity c) { leave(c); c.discard(); }
        }
        String who = Story.met(p, "mikiko") ? "Mikiko" : Story.met(p, "zane") ? "Zane and the Gang Brothers" : null;
        if (who != null) {
            handedOn++;
            say(p, "No worries - " + who + (who.startsWith("Zane") ? " will" : " will") + " take it to " + job.getString("for") + ".");
        } else {
            long took = Math.min(DOCK, com.xenowarriors.economy.Money.get(p));
            if (took > 0) com.xenowarriors.economy.Money.take(p, took);
            docked++;
            say(p, "Nobody else can take it, so... that's coming out of your paycheck. (-" + took + " Money)");
        }
        sync(p);
    }

    // ---------------------------------------------------------------- now and then she calls (rarely)

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 1200 != 377) return;
        CompoundTag r = root(p);
        if (!r.getBoolean("app")) return;
        long now = now(p);
        if (r.contains("job") && now > r.getCompound("job").getLong("until")) {   // (out of time)
            p.sendSystemMessage(Component.literal("Your Kusini's Farm delivery ran out of time.").withStyle(ChatFormatting.RED));
            decline(p);
            return;
        }
        if (r.contains("offer") && now - r.getCompound("offer").getLong("at") > 20 * 60) { decline(p); return; }   // (the call went unanswered)
        if (r.contains("job") || r.contains("offer") || StoryRun.inRun(p) || now - r.getLong("callAt") < CALL_GAP) return;
        if (!hasPhone(p) || p.getRandom().nextFloat() >= CALL_CHANCE || com.xenowarriors.bot.BotRequests.inMenu(p)) return;
        r.putLong("callAt", now);
        offer(p, true);
    }

    static boolean hasPhone(ServerPlayer p) {
        for (ItemStack s : p.getInventory().items) if (s.getItem() instanceof com.xenowarriors.item.PhoneItem) return true;
        return p.getOffhandItem().getItem() instanceof com.xenowarriors.item.PhoneItem;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("xenokf")
                .then(Commands.literal("yes").executes(c -> { accept(c.getSource().getPlayerOrException()); return 1; }))
                .then(Commands.literal("no").executes(c -> { decline(c.getSource().getPlayerOrException()); return 1; })));
    }

    // ---------------------------------------------------------------- the KF app

    public static void sync(ServerPlayer p) {
        CompoundTag r = root(p), t = new CompoundTag();
        t.putBoolean("app", r.getBoolean("app"));
        if (r.contains("offer")) t.put("offer", r.getCompound("offer").copy());
        if (r.contains("job")) {
            CompoundTag j = r.getCompound("job").copy();
            BlockPos at = BlockPos.of(j.getLong("pos"));
            j.putInt("dist", (int) Math.sqrt(at.distSqr(p.blockPosition())));
            j.putString("dir", dir(p.blockPosition(), at));
            j.putInt("left", (int) Math.max(0, (j.getLong("until") - now(p)) / 20));
            t.put("job", j);
        }
        long wait = r.getLong("askAt") + ASK_GAP - now(p);
        t.putInt("wait", (int) Math.max(0, wait / 20));
        t.putInt("bond", com.xenowarriors.party.Bonds.level(p, "fox_girl"));
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.KfStatePacket(t), p);
    }

    @SubscribeEvent
    public static void onLogin(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p); }

    /** (Tests) */
    public static void giveForTest(ServerPlayer p) { givePhone(p); }
    public static void resetForTest(ServerPlayer p) { CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); pers.remove(KEY); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers); }
    public static UUID customerForTest(ServerPlayer p) { CompoundTag j = root(p).getCompound("job"); return j.hasUUID("npc") ? j.getUUID("npc") : null; }
    public static void offerForTest(ServerPlayer p) { offer(p, true); }
}
