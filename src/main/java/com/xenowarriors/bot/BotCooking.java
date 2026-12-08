package com.xenowarriors.bot;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A bot at your base that spots raw food (anything edible a smoker cooks: raw meat, fish, potatoes) in a chest there
 * cooks it for you - a run of errands (BotErrands, so it only happens when things are calm): to the chest, over to a
 * furnace, smoker or campfire at the base if there is one (or right there by the chest), a little while cooking, back to
 * the chest - where the raw food is swapped for the cooked. Nothing is carried in between, so nothing's lost if it's
 * called away. One bot at a time; a while between batches.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = com.xenowarriors.XenoWarriors.MOD_ID, bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.FORGE)
public final class BotCooking {
    private BotCooking() {}

    /** Ticks between looks (per player), and after a batch. */
    static final int LOOK = 20 * 10, REST = 20 * 30;
    /** Ticks it cooks a batch: a base, plus a bit for each item (up to MAX). */
    static final int COOK_BASE = 40, COOK_EACH = 4, COOK_MAX = 20 * 8;
    /** Seconds it has to get to each place. */
    static final int WALK_SECS = 30;
    /** How far from the chest it looks for a furnace, smoker or campfire. */
    static final int HEAT_REACH = 12;
    /** The errands' kinds. */
    static final String TO_CHEST = "cook", TO_HEAT = "cook_heat", COOKING = "cook_wait", BACK = "cook_back";

    static boolean isCook(BotErrands.Errand e) { return e != null && e.kind.startsWith("cook"); }

    static final class Job {
        final BlockPos chest, heat; final ItemStack raw; final int count; int done;
        Job(BlockPos chest, BlockPos heat, ItemStack raw, int count) { this.chest = chest; this.heat = heat; this.raw = raw; this.count = count; }
    }

    /** Each cooking bot's batch, and which bot is cooking for each player. */
    private static final Map<UUID, Job> JOB = new HashMap<>();
    private static final Map<UUID, UUID> COOK = new HashMap<>();
    /** When each player's bots may next look for raw food (game time). */
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    /** (Tests) batches cooked, items cooked. */
    public static int batches, cooked;

    /** What a smoker makes of this (empty: it isn't raw food). */
    static ItemStack cookedOf(ServerLevel l, ItemStack s) {
        if (s.isEmpty() || !s.isEdible()) return ItemStack.EMPTY;
        SimpleContainer c = new SimpleContainer(s.copyWithCount(1));
        return l.getRecipeManager().getRecipeFor(RecipeType.SMOKING, c, l).map(r -> r.assemble(c, l.registryAccess())).orElse(ItemStack.EMPTY);
    }

    /** A first errand for this bot (from BotErrands.pick): to a chest at the base with raw food in it - or null. */
    static BotErrands.Errand pick(PartyBotEntity b, ServerPlayer o) {
        if (!(b.level() instanceof ServerLevel l)) return null;
        long now = l.getGameTime();
        UUID cook = COOK.get(o.getUUID());
        if (cook != null) {                                                       // (someone's on it - unless it was called away)
            PartyBotEntity c = PartyBots.bots(o).stream().filter(x -> x.getUUID().equals(cook)).findFirst().orElse(null);
            if (c != null && isCook(c.errand)) return null;
            COOK.remove(o.getUUID()); JOB.remove(cook);
        }
        if (now < NEXT.getOrDefault(o.getUUID(), 0L)) return null;
        NEXT.put(o.getUUID(), now + LOOK);
        List<Container> cs = BotCrafting.baseChests(b);
        for (Container c : cs) {
            if (!(c instanceof BlockEntity be)) continue;
            for (int i = 0; i < c.getContainerSize(); i++) {
                ItemStack s = c.getItem(i);
                if (cookedOf(l, s).isEmpty()) continue;
                BlockPos chest = be.getBlockPos().immutable();
                JOB.put(b.getUUID(), new Job(chest, heatNear(l, chest), s.copyWithCount(1), s.getCount()));
                COOK.put(o.getUUID(), b.getUUID());
                PartyBots.testLog(b, "cook: " + s.getCount() + " " + s.getHoverName().getString() + " in a chest at the base");
                return errand(b, TO_CHEST, chest, WALK_SECS * 20);
            }
        }
        return null;
    }

    private static BotErrands.Errand errand(PartyBotEntity b, String kind, BlockPos at, int ticks) {
        return new BotErrands.Errand(kind, at, null, 0, 0, ItemStack.EMPTY, b.tickCount + ticks);
    }

    /** A furnace, smoker or campfire near the chest, the closest; null if none. */
    static BlockPos heatNear(ServerLevel l, BlockPos chest) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(chest.offset(-HEAT_REACH, -3, -HEAT_REACH), chest.offset(HEAT_REACH, 3, HEAT_REACH))) {
            BlockState s = l.getBlockState(p);
            if (!(s.getBlock() instanceof net.minecraft.world.level.block.FurnaceBlock || s.getBlock() instanceof net.minecraft.world.level.block.SmokerBlock
                    || s.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock)) continue;
            double d = p.distSqr(chest);
            if (d < bd) { bd = d; best = p.immutable(); }
        }
        return best;
    }

    /** It got to where its cooking errand was: the next errand (null: done, or nothing to cook any more). */
    static BotErrands.Errand arrived(PartyBotEntity b, ServerPlayer o, BotErrands.Errand e) {
        Job j = JOB.get(b.getUUID());
        if (j == null || !(b.level() instanceof ServerLevel l)) return end(b, o);
        switch (e.kind) {
            case TO_CHEST -> {
                if (count(l, j) == 0) return end(b, o);                           // (someone took it meanwhile)
                b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                l.playSound(null, j.chest, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.6F, 1F);
                if (j.heat != null) return errand(b, TO_HEAT, j.heat, WALK_SECS * 20);
                j.done = b.tickCount + cookTicks(j);
                return errand(b, COOKING, b.blockPosition(), cookTicks(j) + 40);
            }
            case TO_HEAT -> {
                j.done = b.tickCount + cookTicks(j);
                return errand(b, COOKING, j.heat, cookTicks(j) + 40);
            }
            case COOKING -> {
                BlockPos at = j.heat != null ? j.heat : b.blockPosition();
                if (b.tickCount % 10 == 0) {
                    l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5, 1, 0.1, 0.1, 0.1, 0.01);
                    l.sendParticles(ParticleTypes.SMOKE, b.getX(), b.getY() + 1.2, b.getZ(), 3, 0.2, 0.2, 0.2, 0.01);
                }
                if (b.tickCount % 20 == 0) l.playSound(null, at, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 1F);
                if (b.tickCount % 30 == 0) b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                return b.tickCount >= j.done ? errand(b, BACK, j.chest, WALK_SECS * 20) : e;
            }
            case BACK -> { finish(o, b, l, j); return end(b, o); }
            default -> { return end(b, o); }
        }
    }

    private static int cookTicks(Job j) { return Math.min(COOK_MAX, COOK_BASE + COOK_EACH * j.count); }

    private static BotErrands.Errand end(PartyBotEntity b, ServerPlayer o) {
        JOB.remove(b.getUUID());
        if (b.getUUID().equals(COOK.get(o.getUUID()))) COOK.remove(o.getUUID());
        return null;
    }

    /** How much of the raw food is still in the chest. */
    private static int count(ServerLevel l, Job j) {
        if (!(l.getBlockEntity(j.chest) instanceof Container c)) return 0;
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) if (ItemStack.isSameItemSameTags(c.getItem(i), j.raw)) n += c.getItem(i).getCount();
        return n;
    }

    /** Back at the chest: the raw food in it (as much as there was) swapped for the cooked. */
    private static void finish(ServerPlayer o, PartyBotEntity b, ServerLevel l, Job j) {
        NEXT.put(o.getUUID(), l.getGameTime() + REST);
        if (!(l.getBlockEntity(j.chest) instanceof Container c)) return;
        ItemStack out = cookedOf(l, j.raw);
        if (out.isEmpty()) return;
        int want = j.count, done = 0;
        for (int i = 0; i < c.getContainerSize() && want > 0; i++) {
            ItemStack s = c.getItem(i);
            if (!ItemStack.isSameItemSameTags(s, j.raw)) continue;
            int n = Math.min(want, s.getCount());
            s.shrink(n);
            if (s.isEmpty()) c.setItem(i, ItemStack.EMPTY);
            want -= n; done += n;
        }
        if (done == 0) return;                                                     // (someone took it meanwhile)
        int left = done * out.getCount();
        while (left > 0) {                                                         // (into the chest; what won't fit, its bag; then at its feet)
            ItemStack put = out.copyWithCount(Math.min(left, out.getMaxStackSize()));
            left -= put.getCount();
            ItemStack rest = insert(c, put);
            if (!rest.isEmpty()) rest = b.inventory.addItem(rest);
            if (!rest.isEmpty()) b.spawnAtLocation(rest);
        }
        c.setChanged();
        l.playSound(null, j.chest, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.6F, 1F);
        b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        batches++;
        cooked += done;
        PartyBots.testLog(b, "cook: cooked " + done);
        o.displayClientMessage(Component.empty().append(b.label()).append(" cooked " + done + " " + j.raw.getHoverName().getString() + " into " + out.getHoverName().getString()
                + " and put it back in the chest").withStyle(ChatFormatting.GOLD), false);
    }

    private static ItemStack insert(Container c, ItemStack s) {
        for (int i = 0; i < c.getContainerSize() && !s.isEmpty(); i++) {
            ItemStack in = c.getItem(i);
            if (in.isEmpty()) { c.setItem(i, s.copy()); return ItemStack.EMPTY; }
            if (ItemStack.isSameItemSameTags(in, s) && in.getCount() < in.getMaxStackSize()) {
                int n = Math.min(s.getCount(), in.getMaxStackSize() - in.getCount());
                in.grow(n); s.shrink(n);
            }
        }
        return s;
    }

    public static void serverReset() { JOB.clear(); COOK.clear(); NEXT.clear(); batches = cooked = 0; }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onStopped(net.minecraftforge.event.server.ServerStoppedEvent e) { JOB.clear(); COOK.clear(); NEXT.clear(); }   // (another world's times mean nothing here)

    /** (Tests) let its bots look now; who's cooking and how far along. */
    public static void readyForTest(ServerPlayer o) { NEXT.remove(o.getUUID()); }
    public static String stageForTest(ServerPlayer o) {
        UUID c = COOK.get(o.getUUID());
        if (c == null) return "-";
        PartyBotEntity b = PartyBots.bots(o).stream().filter(x -> x.getUUID().equals(c)).findFirst().orElse(null);
        Job j = JOB.get(c);
        return (b == null || b.errand == null ? "no errand" : b.errand.kind) + (j == null ? "" : j.heat == null ? " (no heat)" : " heat " + j.heat.toShortString());
    }
}
