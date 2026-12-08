package com.xenowarriors.home;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * The Home Key: shows its holder all their bases (HomeBases), takes them to one, and lets them name it. Every Base Kit
 * leaves one in its Home Chest; the shop sells spares.
 */
public final class HomeKeys {
    private HomeKeys() {}

    /** A spare at the shop. */
    public static final long PRICE = 500;
    /** Ticks between trips. */
    public static final int COOLDOWN = 100;
    /** (Tests) trips taken, names given. */
    public static int trips, renamed;

    /** They carry a Home Key (hands or bag). */
    public static boolean has(ServerPlayer p) {
        for (ItemStack s : p.getInventory().items) if (s.getItem() instanceof HomeKeyItem) return true;
        for (ItemStack s : p.getInventory().offhand) if (s.getItem() instanceof HomeKeyItem) return true;
        return false;
    }

    /** The key's list, sent to the player: their bases ("key", "name", "dim", "x", "y", "z", "here"). */
    public static void sync(ServerPlayer p) {
        ListTag l = new ListTag();
        HomeBases.Base in = HomeBases.at(p.level(), p.blockPosition());
        for (HomeBases.Base b : HomeBases.owned(p.server, p.getUUID())) {
            CompoundTag c = new CompoundTag();
            c.putString("key", HomeBases.key(b));
            c.putString("name", HomeBases.name(p.server, b));
            c.putString("dim", dimName(b.dim().location().toString()));
            c.putInt("x", b.pos().getX()); c.putInt("y", b.pos().getY()); c.putInt("z", b.pos().getZ());
            c.putBoolean("here", b.equals(in));
            l.add(c);
        }
        CompoundTag t = new CompoundTag();
        t.put("bases", l);
        t.putLong("stamp", p.level().getGameTime());
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.PhoneDataPacket("homekey", t), p);
    }

    static String dimName(String id) {
        return switch (id) {
            case "minecraft:overworld" -> "Overworld";
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end" -> "The End";
            default -> {
                String s = id.substring(id.indexOf(':') + 1).replace('_', ' ');
                yield s.isEmpty() ? id : Character.toUpperCase(s.charAt(0)) + s.substring(1);
            }
        };
    }

    /** Why they can't travel right now (null: they can). */
    public static String why(ServerPlayer p) {
        if (com.xenowarriors.story.StoryRun.inRun(p)) return "Not during Story Mode";
        if (com.xenowarriors.journey.Journey.inRun(p)) return "Not during a Journey";
        if (com.xenowarriors.tower.Tower.is(p.level())) return "Not in the Tower";
        if (com.xenowarriors.room.RoomTech.inAnyRoom(p)) return "Not from inside a room";
        if (com.xenowarriors.vr.Vr.inVr(p)) return "Not in VR";
        if (com.xenowarriors.mikiko.HekubladeRealm.inRealm(p)) return "Not from the Hekublade Realm";
        if (p.isPassenger()) return "Get off first";
        return null;
    }

    /** Takes them to that base (by key). */
    public static void go(ServerPlayer p, String key) {
        if (!has(p)) { tell(p, "You need a Home Key", ChatFormatting.RED); return; }
        HomeBases.Base b = HomeBases.byKey(p.server, key);
        if (b == null || !b.owner().equals(p.getUUID())) { tell(p, "That base is gone", ChatFormatting.RED); sync(p); return; }
        if (p.getCooldowns().isOnCooldown(com.xenowarriors.item.ModItems.HOME_KEY.get())) { tell(p, "The Home Key is still recharging", ChatFormatting.RED); return; }
        String why = why(p);
        if (why != null) { tell(p, why, ChatFormatting.RED); return; }
        ServerLevel to = p.server.getLevel(b.dim());
        if (to == null) { tell(p, "That base's world isn't there", ChatFormatting.RED); return; }
        BlockPos at = landing(to, b.pos());
        p.teleportTo(to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot(), 0F);
        p.fallDistance = 0;
        p.getCooldowns().addCooldown(com.xenowarriors.item.ModItems.HOME_KEY.get(), COOLDOWN);
        to.playSound(null, at, net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.2F);
        trips++;
        tell(p, "Welcome home: " + HomeBases.name(p.server, b), ChatFormatting.GOLD);
    }

    /** Names a base: "<key>|<name>" (a key is "<dimension>|<pos>", so the name is everything after the second bar). */
    public static void rename(ServerPlayer p, String arg) {
        int one = arg.indexOf('|'), two = one < 0 ? -1 : arg.indexOf('|', one + 1);
        if (two < 0) return;
        HomeBases.Base b = HomeBases.byKey(p.server, arg.substring(0, two));
        if (b == null || !b.owner().equals(p.getUUID())) { tell(p, "That base is gone", ChatFormatting.RED); sync(p); return; }
        HomeBases.rename(p.server, b, arg.substring(two + 1));
        renamed++;
        tell(p, "Base named: " + HomeBases.name(p.server, b), ChatFormatting.GOLD);
        sync(p);
    }

    /** Somewhere to stand next to the Home Chest (floor under, room for feet and head); the chest's top if nowhere. */
    static BlockPos landing(ServerLevel l, BlockPos chest) {
        l.getChunkAt(chest);
        for (int r = 1; r <= 4; r++)
            for (int dy : new int[]{0, -1, 1, 2})
                for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    BlockPos f = chest.offset(dx, dy, dz);
                    if (standable(l, f)) return f;
                }
        return chest.above();
    }

    static boolean standable(ServerLevel l, BlockPos f) {
        BlockState feet = l.getBlockState(f), head = l.getBlockState(f.above()), under = l.getBlockState(f.below());
        return feet.getCollisionShape(l, f).isEmpty() && feet.getFluidState().isEmpty()
                && head.getCollisionShape(l, f.above()).isEmpty() && head.getFluidState().isEmpty()
                && under.isFaceSturdy(l, f.below(), Direction.UP) && !under.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK);
    }

    /** A Base Kit's key, left in its Home Chest (the first free slot). */
    static void leaveIn(net.minecraft.world.Container chest) {
        for (int i = 0; i < chest.getContainerSize(); i++)
            if (chest.getItem(i).isEmpty()) { chest.setItem(i, new ItemStack(com.xenowarriors.item.ModItems.HOME_KEY.get())); return; }
    }

    private static void tell(ServerPlayer p, String s, ChatFormatting c) { p.displayClientMessage(Component.literal(s).withStyle(c), true); }

    /** (Tests) */
    public static List<HomeBases.Base> bases(ServerPlayer p) { return HomeBases.owned(p.server, p.getUUID()); }
}
