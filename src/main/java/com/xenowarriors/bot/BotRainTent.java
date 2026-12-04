package com.xenowarriors.bot;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Caught in the rain: now and then while it's raining on you outside (at most every 30 minutes), one of your bots asks
 * to put up a tent - only where there's room for one: a flat patch of ground near you, open to the sky, with space for
 * the whole tent (9 wide, 7 deep, 5 high at the ridge). Say yes and it goes up there - a striped canvas A-frame with an
 * open front and a lantern under the ridge - and your bots head inside out of the rain. A little later they ask for a
 * tent party: a party (BotPartyTime - hats, cake, music, games, bonds) held inside the tent. The tent comes down by
 * itself once the rain's stopped (and any tent party's over), after 15 minutes, or when you go far away or log out;
 * only the tent's own blocks are taken away.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BotRainTent {
    private BotRainTent() {}

    public static final int GAP = 20 * 60 * 30, ASK_TICKS = 20 * 20, PARTY_ASK_AFTER = 20 * 15, LIFETIME = 20 * 60 * 15, DRY_TICKS = 20 * 30;
    /** Half-width (x: -4..4) and half-depth (z: -3..3) of the tent; the ridge is 4 above the floor. */
    public static final int HW = 4, HD = 3, RIDGE = 4;
    private static final String LAST = "xw_rain_tent_at";

    private static final class Tent {
        BlockPos center; long built, dryFor, partyAt; UUID asker; boolean partyAsked;
        final Map<BlockPos, BlockState> placed = new LinkedHashMap<>();
    }

    private static final Map<UUID, Tent> TENTS = new HashMap<>();
    /** (Tests) tents asked for / put up / taken down; tent parties asked for. */
    public static int asked, built, packed, partiesAsked;

    public static boolean has(ServerPlayer o) { return TENTS.containsKey(o.getUUID()); }
    public static BlockPos centerOf(ServerPlayer o) { Tent t = TENTS.get(o.getUUID()); return t == null ? null : t.center; }

    /** Raining on them, out in the open. */
    public static boolean rainedOn(ServerPlayer o) {
        BlockPos p = o.blockPosition();
        return o.level().isRaining() && o.level().isRainingAt(p.above()) && o.level().canSeeSky(p.above());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer o) || o instanceof FakePlayer) return;
        Tent t = TENTS.get(o.getUUID());
        if (t != null) { tentTick(o, t); return; }
        if (o.tickCount % 200 != 91) return;
        long now = o.level().getGameTime(), last = o.getPersistentData().getLong(LAST);
        if (last > 0 && now >= last && now - last < GAP) return;
        if (!rainedOn(o) || o.getRandom().nextInt(6) != 0) return;
        if (!BotSpar.quiet(o) || o.isSpectator() || o.getVehicle() != null || BotPartyTime.active(o) || !com.xenowarriors.modes.ModeRules.canGrief(o.serverLevel())) return;
        PartyBotEntity b = askingBot(o);
        if (b == null || site(o) == null) return;                              // (no room for a tent here: nobody asks)
        ask(b, o);
        o.getPersistentData().putLong(LAST, now);
    }

    private static PartyBotEntity askingBot(ServerPlayer o) {
        List<PartyBotEntity> bots = new ArrayList<>();
        for (PartyBotEntity b : PartyBots.bots(o)) if (!b.downed() && !b.journey() && b.getTarget() == null && b.distanceToSqr(o) < 16 * 16) bots.add(b);
        return bots.isEmpty() ? null : bots.get(o.getRandom().nextInt(bots.size()));
    }

    public static void ask(PartyBotEntity b, ServerPlayer o) {
        asked++;
        BotRequests.send(o, new com.xenowarriors.network.RequestPopupPacket(b.character().getDisplayName().getString() + " wants to put up a tent!",
                "It's pouring - a tent to keep everyone dry, right here.", "/xenotent yes " + b.getId(), "/xenotent no " + b.getId(), ASK_TICKS, 0xFF6FB8FF));
        o.displayClientMessage(Component.empty().append(b.label()).append(": \"Ugh, I'm soaked! Can we put up a tent?\"").withStyle(ChatFormatting.AQUA), false);
    }

    // ------------------------------------------------------------------ where it fits, and its shape

    /** The roof's height above the floor at this x offset (the A-frame), or -1 outside it. */
    static int roofAt(int dx) { int a = Math.abs(dx); return a > HW ? -1 : RIDGE - a; }

    /** Is this spot part of the tent (canvas), and which: 0 none, 1 roof, 2 back wall, 3 front wall. */
    static int partAt(int dx, int y, int dz) {
        int roof = roofAt(dx);
        if (roof < 0 || Math.abs(dz) > HD || y < 0 || y > roof) return 0;
        if (y == roof) return 1;
        if (dz == HD) return 2;
        if (dz == -HD && !(Math.abs(dx) <= 1 && y <= 2)) return 3;             // (the front's open in the middle: the way in)
        return 0;
    }

    /** A place near them with room for the whole tent: flat solid ground, nothing in the way, open to the sky. */
    public static BlockPos site(ServerPlayer o) {
        ServerLevel l = o.serverLevel();
        BlockPos me = o.blockPosition();
        for (int r = 0; r <= 6; r++) for (int ox = -r; ox <= r; ox++) for (int oz = -r; oz <= r; oz++) {
            if (Math.max(Math.abs(ox), Math.abs(oz)) != r) continue;
            for (int oy = 0; oy >= -1; oy--) {
                BlockPos c = me.offset(ox, oy, oz);
                if (fits(l, c)) return c;
            }
            BlockPos up = me.offset(ox, 1, oz);
            if (fits(l, up)) return up;
        }
        return null;
    }

    static boolean fits(ServerLevel l, BlockPos c) {
        if (!l.canSeeSky(c.above(RIDGE + 1))) return false;
        for (int dx = -HW; dx <= HW; dx++) for (int dz = -HD; dz <= HD; dz++) {
            BlockPos f = c.offset(dx, -1, dz);
            if (!l.getBlockState(f).isFaceSturdy(l, f, Direction.UP)) return false;        // (flat solid ground everywhere under it)
            for (int y = 0; y <= roofAt(dx); y++) {
                BlockPos p = c.offset(dx, y, dz);
                BlockState s = l.getBlockState(p);
                if (!s.isAir() && !s.canBeReplaced()) return false;           // (grass and flowers are fine; nothing solid)
                if (!s.getFluidState().isEmpty()) return false;
            }
        }
        return true;
    }

    /** Puts the tent up around this spot (its floor's centre). */
    public static boolean build(ServerPlayer o, BlockPos c) {
        if (TENTS.containsKey(o.getUUID()) || c == null) return false;
        ServerLevel l = o.serverLevel();
        Tent t = new Tent();
        t.center = c;
        t.built = l.getGameTime();
        for (int dx = -HW; dx <= HW; dx++) for (int dz = -HD; dz <= HD; dz++) for (int y = 0; y <= roofAt(dx); y++) {
            BlockPos p = c.offset(dx, y, dz);
            BlockState s = l.getBlockState(p);
            if (!s.isAir() && s.canBeReplaced()) l.removeBlock(p, false);     // (the grass inside is trodden flat)
            int part = partAt(dx, y, dz);
            if (part == 0) continue;
            BlockState canvas = part == 1 ? ((Math.floorMod(dz, 2) == 0) ? Blocks.WHITE_WOOL : Blocks.LIME_WOOL).defaultBlockState() : Blocks.GREEN_WOOL.defaultBlockState();
            l.setBlockAndUpdate(p, canvas);
            t.placed.put(p.immutable(), canvas);
        }
        BlockPos lamp = c.offset(0, RIDGE - 1, 0);                            // (a lantern hanging from the ridge)
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        if (l.getBlockState(lamp).isAir()) { l.setBlockAndUpdate(lamp, lantern); t.placed.put(lamp.immutable(), lantern); }
        TENTS.put(o.getUUID(), t);
        built++;
        l.playSound(null, c, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1F, 0.8F);
        l.playSound(null, c, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.BLOCKS, 1F, 1F);
        for (PartyBotEntity b : PartyBots.bots(o)) if (!b.downed() && b.level() == l && b.distanceToSqr(o) < 24 * 24) {   // (everyone in out of the rain)
            int k = Math.floorMod(b.getId(), 5) - 2;
            b.getNavigation().moveTo(c.getX() + 0.5 + k, c.getY(), c.getZ() + 0.5 + (Math.floorMod(b.getId(), 3) - 1), 1.1);
        }
        o.displayClientMessage(Component.literal("The tent's up - everyone in, out of the rain!").withStyle(ChatFormatting.AQUA), false);
        return true;
    }

    // ------------------------------------------------------------------ while it's up

    private static void tentTick(ServerPlayer o, Tent t) {
        if (o.tickCount % 20 != 7) return;
        ServerLevel l = o.serverLevel();
        long now = l.getGameTime();
        boolean party = BotPartyTime.tentParty(o);
        boolean raining = l.isRaining();
        t.dryFor = raining ? 0 : t.dryFor + 20;
        boolean far = o.level() != l || o.blockPosition().distSqr(t.center) > 64 * 64;
        if (!party && (far || t.dryFor >= DRY_TICKS || now - t.built > LIFETIME || now < t.built)) {
            pack(o, far ? "You left the tent behind - your bots packed it up." : t.dryFor >= DRY_TICKS ? "The rain's stopped - your bots pack the tent up." : "Your bots packed the tent up.");
            return;
        }
        if (!t.partyAsked && raining && !party && now - t.built >= PARTY_ASK_AFTER && BotSpar.quiet(o) && o.blockPosition().distSqr(t.center) < 12 * 12) {
            PartyBotEntity b = askingBot(o);
            if (b != null) {
                t.partyAsked = true;
                partiesAsked++;
                BotRequests.send(o, new com.xenowarriors.network.RequestPopupPacket(b.character().getDisplayName().getString() + " wants a tent party!",
                        "Stuck in here anyway - hats, cake and music in the tent!", "/xenotent party " + b.getId(), "/xenotent noparty " + b.getId(), ASK_TICKS, 0xFFFF6FD8));
                o.displayClientMessage(Component.empty().append(b.label()).append(": \"Since we're stuck in here... tent party?\"").withStyle(ChatFormatting.LIGHT_PURPLE), false);
            }
        }
    }

    /** Takes the tent down (only its own blocks, as they were put up). */
    public static void pack(ServerPlayer o, String why) {
        Tent t = TENTS.remove(o.getUUID());
        if (t == null) return;
        ServerLevel l = o.serverLevel();
        for (var en : t.placed.entrySet()) if (l.isLoaded(en.getKey()) && l.getBlockState(en.getKey()) == en.getValue()) l.removeBlock(en.getKey(), false);
        packed++;
        l.playSound(null, t.center, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1F, 0.9F);
        if (why != null) o.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.GRAY), false);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer o) pack(o, null); }

    @SubscribeEvent
    public static void onStopping(net.minecraftforge.event.server.ServerStoppingEvent e) {
        for (ServerPlayer o : e.getServer().getPlayerList().getPlayers()) pack(o, null);
        TENTS.clear();
    }

    // ------------------------------------------------------------------ the answers

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("xenotent")
                .then(Commands.literal("yes").then(Commands.argument("bot", IntegerArgumentType.integer()).executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "bot"), 0))))
                .then(Commands.literal("no").then(Commands.argument("bot", IntegerArgumentType.integer()).executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "bot"), 1))))
                .then(Commands.literal("party").then(Commands.argument("bot", IntegerArgumentType.integer()).executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "bot"), 2))))
                .then(Commands.literal("noparty").then(Commands.argument("bot", IntegerArgumentType.integer()).executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "bot"), 3)))));
    }

    private static int answer(ServerPlayer p, int id, int what) {
        com.xenowarriors.network.RequestPopupPacket.dismiss(p, what <= 1 ? "/xenotent yes " + id : "/xenotent party " + id);
        if (!(p.level().getEntity(id) instanceof PartyBotEntity b) || !p.getUUID().equals(b.ownerId())) return 0;
        switch (what) {
            case 0 -> {
                if (TENTS.containsKey(p.getUUID())) return 0;
                BlockPos c = site(p);
                if (c == null) { p.displayClientMessage(Component.literal("There's no room for a tent here any more.").withStyle(ChatFormatting.RED), true); return 0; }
                return build(p, c) ? 1 : 0;
            }
            case 1 -> { p.displayClientMessage(Component.empty().append(b.label()).append(": \"Fine... I'll just drip, then.\"").withStyle(ChatFormatting.GRAY), true); return 1; }
            case 2 -> {
                Tent t = TENTS.get(p.getUUID());
                if (t == null) return 0;
                if (!BotSpar.quiet(p)) { p.displayClientMessage(Component.literal("Not now - there's trouble about.").withStyle(ChatFormatting.RED), true); return 0; }
                return BotPartyTime.start(p, t.center, true) ? 1 : 0;
            }
            default -> { p.displayClientMessage(Component.empty().append(b.label()).append(": \"Okay, we'll just listen to the rain.\"").withStyle(ChatFormatting.GRAY), true); return 1; }
        }
    }

    /** (Tests) put a tent up here now / ask for the tent party now. */
    public static boolean buildForTest(ServerPlayer o) { return build(o, site(o)); }
    public static void partyAskNowForTest(ServerPlayer o) { Tent t = TENTS.get(o.getUUID()); if (t != null) t.built = o.level().getGameTime() - PARTY_ASK_AFTER; }

    /** The world closed: nothing carries over. (ServerReset) */
    public static void serverReset() { TENTS.clear(); }
}
