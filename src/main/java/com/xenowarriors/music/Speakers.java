package com.xenowarriors.music;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * The Bluetooth speaker: set it down, link a phone (its Music app - or just right-click it) and the mod's songs play
 * from it for everyone around, like a jukebox. Sneak + right-click stops it. At a party with no jukebox, your bots
 * link their phones to one (BotJukebox). Songs play once; a broken speaker goes quiet.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Speakers {
    private Speakers() {}

    public static final int LINK_RANGE = 16;
    private record Playing(ResourceKey<Level> dim, BlockPos pos, String song, long ends) {}
    /** "dim|pos" -> what's on */
    private static final Map<String, Playing> ON = new HashMap<>();
    /** (Tests) songs started on speakers. */
    public static int played;

    private static String key(Level l, BlockPos p) { return l.dimension().location() + "|" + p.asLong(); }

    public static boolean isSpeaker(BlockState s) { return s.getBlock() instanceof Block_; }

    /** The mod's songs, in a fixed order. */
    public static List<Item> songs() {
        List<Item> l = new ArrayList<>(com.xenowarriors.bot.BotJukebox.xwDiscs());
        l.sort(Comparator.comparing(i -> String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(i))));
        return l;
    }

    /** Plays this song on the speaker (whatever was on stops first). */
    public static void play(ServerLevel l, BlockPos pos, Item song) {
        if (!(song instanceof RecordItem rec) || !isSpeaker(l.getBlockState(pos))) return;
        stop(l, pos);
        l.levelEvent(1010, pos, Item.getId(song));                                // (as a jukebox does: everyone near hears it, "Now playing")
        ON.put(key(l, pos), new Playing(l.dimension(), pos.immutable(), String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(song)), l.getGameTime() + rec.getLengthInTicks() + 20));
        played++;
    }

    public static void stop(Level l, BlockPos pos) {
        if (ON.remove(key(l, pos)) != null) l.levelEvent(1011, pos, 0);
    }

    public static boolean playing(Level l, BlockPos pos) { return ON.containsKey(key(l, pos)); }
    public static String song(Level l, BlockPos pos) { Playing p = ON.get(key(l, pos)); return p == null ? "" : p.song; }

    /** The nearest speaker within reach of here, or null. */
    public static BlockPos nearest(Level l, BlockPos at, int r) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -4, -r), at.offset(r, 4, r)))
            if (isSpeaker(l.getBlockState(p)) && (best == null || p.distSqr(at) < best.distSqr(at))) best = p.immutable();
        return best;
    }

    /** The next song after this one (or the first). */
    public static Item next(String after) {
        List<Item> s = songs();
        if (s.isEmpty()) return null;
        for (int i = 0; i < s.size(); i++) if (String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.get(i))).equals(after)) return s.get((i + 1) % s.size());
        return s.get(0);
    }

    /** From the phone's Music app: play (or stop: empty song) on the nearest speaker. */
    public static void fromPhone(ServerPlayer p, String song) {
        if (!smartphone(p)) { p.displayClientMessage(Component.literal("Only a smartphone has Bluetooth").withStyle(ChatFormatting.RED), true); return; }
        BlockPos at = nearest(p.level(), p.blockPosition(), LINK_RANGE);
        if (at == null) { p.displayClientMessage(Component.literal("No Bluetooth speaker in range").withStyle(ChatFormatting.RED), true); return; }
        if (song.isEmpty()) { stop(p.level(), at); p.displayClientMessage(Component.literal("Speaker: stopped").withStyle(ChatFormatting.GRAY), true); return; }
        Item it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(net.minecraft.resources.ResourceLocation.tryParse(song));
        if (it == null || !songs().contains(it)) return;
        play(p.serverLevel(), at, it);
        p.displayClientMessage(Component.literal("🔊 Linked to the speaker: ").withStyle(ChatFormatting.AQUA).append(it instanceof RecordItem r ? r.getDisplayName() : new ItemStack(it).getHoverName()), true);
    }

    /** The phone they're using is a smartphone (the flip and brick phones have no Bluetooth): in a hand, else the first in their bag. */
    static boolean smartphone(ServerPlayer p) {
        ItemStack s = p.getMainHandItem().getItem() instanceof com.xenowarriors.item.PhoneItem ? p.getMainHandItem()
                : p.getOffhandItem().getItem() instanceof com.xenowarriors.item.PhoneItem ? p.getOffhandItem() : ItemStack.EMPTY;
        if (s.isEmpty()) for (ItemStack q : p.getInventory().items) if (q.getItem() instanceof com.xenowarriors.item.PhoneItem) { s = q; break; }
        return !s.isEmpty() && com.xenowarriors.item.PhoneItem.style(s) == 0;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || l.getGameTime() % 20 != 0 || ON.isEmpty()) return;
        for (Playing p : new ArrayList<>(ON.values())) {
            if (p.dim != l.dimension()) continue;
            if (!l.isLoaded(p.pos)) continue;
            if (!isSpeaker(l.getBlockState(p.pos)) || l.getGameTime() >= p.ends) stop(l, p.pos);   // (the song's over, or the speaker's gone)
        }
    }

    public static void serverReset() { ON.clear(); }

    /** The speaker block: a small box with a grille and a blue light. */
    public static final class Block_ extends HorizontalDirectionalBlock {
        private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 9, 12);
        public Block_(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (l.isClientSide) return InteractionResult.SUCCESS;
            if (player.isShiftKeyDown()) { stop(l, pos); player.displayClientMessage(Component.literal("Speaker: stopped").withStyle(ChatFormatting.GRAY), true); return InteractionResult.CONSUME; }
            ItemStack held = player.getItemInHand(hand);
            Item song = held.getItem() instanceof RecordItem && songs().contains(held.getItem()) ? held.getItem() : next(song(l, pos));
            if (song == null) return InteractionResult.PASS;
            play((ServerLevel) l, pos, song);
            player.displayClientMessage(Component.literal("🔊 Now playing: ").withStyle(ChatFormatting.AQUA).append(new ItemStack(song).getHoverName())
                    .append(Component.literal("  (sneak + right-click to stop)").withStyle(ChatFormatting.GRAY)), true);
            return InteractionResult.CONSUME;
        }

        @Override
        public void onRemove(BlockState s, Level l, BlockPos pos, BlockState now, boolean moved) {
            if (!s.is(now.getBlock()) && !l.isClientSide) stop(l, pos);
            super.onRemove(s, l, pos, now, moved);
        }
    }
}
