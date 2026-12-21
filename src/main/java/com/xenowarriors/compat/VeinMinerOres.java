package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Vein Miner (the "mr_veinminer" datapack mod) for our ores and Kingdom Keys' (and Re:Mind's). That pack only knows
 * vanilla ore blocks by name, so with it installed we do the same for ours: break one of these ores with a pickaxe and
 * the whole vein of the same block comes out with it (drops, XP and tool wear as if each were mined). Its own settings
 * are kept: a pickaxe type switched off there (wood_pick, stone_pick... on its "settings" scoreboard) does nothing here
 * either, and its hunger setting applies. Corrupted Ore is left alone (each one lets souls out).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class VeinMinerOres {
    private VeinMinerOres() {}

    private static final int MAX = 64;
    private static boolean breaking;
    /** (Tests) blocks broken along with the first. */
    public static int extra;
    /** (Tests) on even without Vein Miner. */
    public static boolean force;

    static boolean on() { return force || ModList.get().isLoaded("mr_veinminer"); }

    /** One of the ores it works on: ours, Kingdom Keys' or Re:Mind's. */
    public static boolean ore(Block b) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(b);
        if (id == null) return false;
        String ns = id.getNamespace(), path = id.getPath();
        if (!ns.equals(XenoWarriors.MOD_ID) && !ns.equals("kingdomkeys") && !ns.equals("remind")) return false;
        if (path.equals("corrupted_ore")) return false;
        for (String part : path.split("_")) if (part.equals("ore")) return true;
        return false;
    }

    /** That pickaxe's switch in Vein Miner's settings (missing: on). */
    private static boolean pickOn(ServerPlayer p, ItemStack tool) {
        String key = tool.is(Items.NETHERITE_PICKAXE) ? "flex_pick" : tool.is(Items.DIAMOND_PICKAXE) ? "dia_pick" : tool.is(Items.IRON_PICKAXE) ? "iron_pick"
                : tool.is(Items.GOLDEN_PICKAXE) ? "gold_pick" : tool.is(Items.STONE_PICKAXE) ? "stone_pick" : tool.is(Items.WOODEN_PICKAXE) ? "wood_pick" : "flex_pick";
        return score(p, key) != 0;
    }

    /** A value on Vein Miner's "settings" scoreboard (-1: not there). */
    private static int score(ServerPlayer p, String holder) {
        var sb = p.server.getScoreboard();
        var obj = sb.getObjective("settings");
        if (obj == null || !sb.hasPlayerScore(holder, obj)) return -1;
        return sb.getOrCreatePlayerScore(holder, obj).getScore();
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (breaking || e.isCanceled() || !(e.getPlayer() instanceof ServerPlayer p) || !(e.getLevel() instanceof ServerLevel l) || !on()) return;
        if (p.isCreative() || p.isSpectator() || p instanceof net.minecraftforge.common.util.FakePlayer) return;
        Block b = e.getState().getBlock();
        if (!ore(b)) return;
        ItemStack tool = p.getMainHandItem();
        if (!(tool.getItem() instanceof PickaxeItem) || !pickOn(p, tool)) return;
        // the vein: the same block, touching (sides, top, bottom)
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        java.util.List<BlockPos> vein = new java.util.ArrayList<>();
        seen.add(e.getPos()); todo.add(e.getPos());
        while (!todo.isEmpty() && vein.size() < MAX) {
            BlockPos at = todo.poll();
            for (Direction d : Direction.values()) {
                BlockPos n = at.relative(d);
                if (seen.add(n) && l.getBlockState(n).is(b)) { vein.add(n); todo.add(n); if (vein.size() >= MAX) break; }
            }
        }
        if (vein.isEmpty()) return;
        breaking = true;
        try {
            for (BlockPos n : vein) {
                ItemStack t = p.getMainHandItem();
                if (t.isEmpty() || !(t.getItem() instanceof PickaxeItem)) break;   // (the pickaxe broke)
                if (p.gameMode.destroyBlock(n)) extra++;
            }
        } finally { breaking = false; }
        if (score(p, "hunger") >= 1) p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 40, 120, false, false));   // (its hunger setting)
    }
}
