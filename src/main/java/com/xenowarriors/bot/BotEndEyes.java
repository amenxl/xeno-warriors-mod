package com.xenowarriors.bot;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * At an End portal: your bots fill it. With you close to a portal frame that's missing Eyes of Ender, a bot teammate
 * with an Eye of Ender - or what one takes (an Ender Pearl and Blaze Powder, or a Blaze Rod to grind) - makes one,
 * walks over and sets it in an empty frame, one after another until they've run out. The last eye opens the portal,
 * as it would for you.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BotEndEyes {
    private BotEndEyes() {}

    public static final int SCAN_R = 12, SCAN_H = 6, REACH = 4;
    /** bot -> the frame it's taking an eye to */
    private static final Map<UUID, BlockPos> GOING = new HashMap<>();
    private static final Map<UUID, Long> GAVE_UP = new HashMap<>();
    /** (Tests) eyes set in frames by bots, eyes they made, portals they opened. */
    public static int placed, crafted, opened;

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer o) || o instanceof FakePlayer || o.tickCount % 10 != 4) return;
        try { tick(o); } catch (Throwable t) { XenoWarriors.LOGGER.warn("Bots and the End portal", t); }
    }

    /** Portal frames close to the player without an eye. */
    static List<BlockPos> emptyFrames(ServerLevel l, BlockPos c) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-SCAN_R, -SCAN_H, -SCAN_R), c.offset(SCAN_R, SCAN_H, SCAN_R))) {
            BlockState s = l.getBlockState(p);
            if (s.is(Blocks.END_PORTAL_FRAME) && !s.getValue(EndPortalFrameBlock.HAS_EYE)) out.add(p.immutable());
        }
        return out;
    }

    static void tick(ServerPlayer o) {
        List<PartyBotEntity> bots = PartyBots.bots(o);
        if (bots.isEmpty()) return;
        ServerLevel l = o.serverLevel();
        long now = l.getGameTime();
        // the ones already on their way
        for (PartyBotEntity b : bots) {
            BlockPos to = GOING.get(b.getUUID());
            if (to == null) continue;
            if (b.level() != l || b.downed() || b.getTarget() != null || !empty(l, to)) { GOING.remove(b.getUUID()); continue; }
            if (b.blockPosition().distSqr(to) <= REACH * REACH) { place(o, b, l, to); GOING.remove(b.getUUID()); }
            else b.getNavigation().moveTo(to.getX() + 0.5, to.getY() + 1, to.getZ() + 0.5, 1.15);
        }
        if (o.tickCount % 40 != 4) return;                                      // (a fresh look every 2 seconds)
        List<BlockPos> frames = emptyFrames(l, o.blockPosition());
        if (frames.isEmpty()) return;
        frames.removeAll(GOING.values());
        for (PartyBotEntity b : bots) {
            if (frames.isEmpty()) break;
            if (GOING.containsKey(b.getUUID()) || b.level() != l || b.downed() || b.journey() || b.sparring() || b.getTarget() != null || BotErrands.danger(b) != null) continue;
            if (b.distanceToSqr(o) > 24 * 24 || GAVE_UP.getOrDefault(b.getUUID(), 0L) > now) continue;
            if (!eyeReady(o, b)) { GAVE_UP.put(b.getUUID(), now + 20 * 30); continue; }   // (nothing to make one from: it looks again in a bit)
            BlockPos f = nearest(frames, b.blockPosition());
            frames.remove(f);
            GOING.put(b.getUUID(), f);
        }
    }

    private static boolean empty(ServerLevel l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        return s.is(Blocks.END_PORTAL_FRAME) && !s.getValue(EndPortalFrameBlock.HAS_EYE);
    }

    private static BlockPos nearest(List<BlockPos> l, BlockPos from) {
        BlockPos best = l.get(0);
        for (BlockPos p : l) if (p.distSqr(from) < best.distSqr(from)) best = p;
        return best;
    }

    /** Has an Eye of Ender - or makes one now (grinding a Blaze Rod first if it must). */
    static boolean eyeReady(ServerPlayer o, PartyBotEntity b) {
        if (b.inventory.total(Items.ENDER_EYE) > 0) return true;
        if (b.inventory.total(Items.ENDER_PEARL) == 0) return false;
        if (b.inventory.total(Items.BLAZE_POWDER) == 0 && b.inventory.total(Items.BLAZE_ROD) > 0)
            BotCrafting.craftRecipe(b, new ResourceLocation("minecraft", "blaze_powder"));
        ItemStack made = BotCrafting.craftRecipe(b, new ResourceLocation("minecraft", "ender_eye"));
        if (made == null || b.inventory.total(Items.ENDER_EYE) == 0) return false;
        crafted++;
        o.displayClientMessage(Component.empty().append(b.label()).append(" made an Eye of Ender for the portal.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    /** Sets an eye in the frame (as you would) - the last one opens the portal. */
    static void place(ServerPlayer o, PartyBotEntity b, ServerLevel l, BlockPos pos) {
        BlockState st = l.getBlockState(pos);
        if (!st.is(Blocks.END_PORTAL_FRAME) || st.getValue(EndPortalFrameBlock.HAS_EYE)) return;
        if (!eyeReady(o, b) || !takeEye(b)) return;
        BlockState with = st.setValue(EndPortalFrameBlock.HAS_EYE, true);
        Block.pushEntitiesUp(st, with, l, pos);
        l.setBlock(pos, with, 2);
        l.updateNeighbourForOutputSignal(pos, Blocks.END_PORTAL_FRAME);
        l.levelEvent(1503, pos, 0);
        b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        b.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5);
        placed++;
        var match = EndPortalFrameBlock.getOrCreatePortalShape().find(l, pos);
        if (match != null) {
            BlockPos corner = match.getFrontTopLeft().offset(-3, 0, -3);
            for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) l.setBlock(corner.offset(i, 0, j), Blocks.END_PORTAL.defaultBlockState(), 2);
            l.globalLevelEvent(1038, corner.offset(1, 0, 1), 0);
            opened++;
            o.displayClientMessage(Component.empty().append(b.label()).append(" set the last Eye of Ender - the End portal is open!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), false);
        } else o.displayClientMessage(Component.empty().append(b.label()).append(" set an Eye of Ender in the portal frame.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static boolean takeEye(PartyBotEntity b) {
        for (int i = 0; i < b.inventory.getContainerSize(); i++) {
            ItemStack s = b.inventory.getItem(i);
            if (s.is(Items.ENDER_EYE)) { s.shrink(1); b.inventory.setChanged(); return true; }
        }
        return false;
    }

    /** (Tests) a bot sets an eye in this frame now (making one if it must). */
    public static boolean placeForTest(ServerPlayer o, PartyBotEntity b, BlockPos pos) {
        int was = placed;
        place(o, b, o.serverLevel(), pos);
        return placed > was;
    }

    public static void serverReset() { GOING.clear(); GAVE_UP.clear(); }
}
