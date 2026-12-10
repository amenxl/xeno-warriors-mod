package com.xenowarriors.vehicle;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Pirate raids: now and then, out on the water in a boat or a ship (anywhere in the Overworld with open water round
 * you), a pirate ship comes for you - a dark-sailed ship crewed by pirates. It fires its cannons as it closes in, pulls
 * up alongside and its crew leap aboard to fight. Beat the whole crew and the pirates' ship gives up its treasure
 * (a chest left floating where it sinks) and Money for everyone nearby; sink the ship itself first and the same. It
 * sails off if you get far away. Its ship can't be boarded or taken.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PirateRaids {
    private PirateRaids() {}

    public static final String PIRATE = "xw_pirate", SHIP = "xw_pirate_ship";
    private static final String NEXT = "xw_pirate_next", TARGET = "xw_pirate_target", ALONE = "xw_pirate_alone", RAID = "xw_pirate_raid";
    static final int CHECK = 400, GAP = 20 * 60 * 8;
    static final float CHANCE = 0.10F;
    /** (Tests) raids, cannonballs fired, pirates who boarded, raids beaten. */
    public static int raids, fired, boarded, beaten;

    public static boolean is(VehicleEntity v) { return v.getTags().contains(SHIP); }

    // ------------------------------------------------------------------ when one comes

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % CHECK != 191) return;
        if (!(p.level() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD || p.isCreative() || p.isSpectator()) return;
        if (l.getGameTime() < p.getPersistentData().getLong(NEXT) || p.getRandom().nextFloat() >= CHANCE) return;
        if (!onWater(l, p) || com.xenowarriors.modes.ModeRules.inMode(p)) return;
        if (spawnFor(p) != null) p.getPersistentData().putLong(NEXT, l.getGameTime() + GAP);
    }

    /** In a boat or a ship on the water (or swimming), with open water round about for a ship to come. */
    public static boolean onWater(ServerLevel l, ServerPlayer p) {
        Entity at = p.getRootVehicle();
        boolean wet = at.isInWater() || at instanceof VehicleEntity v && v.afloat() || at instanceof net.minecraft.world.entity.vehicle.Boat
                || l.getFluidState(at.blockPosition().below()).is(FluidTags.WATER);
        if (!wet) return false;
        int open = 0;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            if (CorruptShips.open(l, (int) Math.floor(p.getX() + Math.cos(a) * 30), (int) Math.floor(p.getZ() + Math.sin(a) * 30), 2)) open++;
        }
        return open >= 3;                                                         // (somewhere for it to sail in from)
    }

    /** A pirate ship comes for this player (34-48 blocks off, on open water). The ship, or null if there was no room. */
    public static VehicleEntity spawnFor(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel l)) return null;
        if (!l.getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(200), v -> is(v) || v.kind.corrupt()).isEmpty()) return null;   // (one at a time)
        for (int tries = 0; tries < 16; tries++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = 34 + p.getRandom().nextDouble() * 14;
            int x = (int) Math.floor(p.getX() + Math.cos(a) * r), z = (int) Math.floor(p.getZ() + Math.sin(a) * r);
            if (!CorruptShips.open(l, x, z, 3) || !CorruptShips.open(l, x + 5, z, 2) || !CorruptShips.open(l, x - 5, z, 2) || !CorruptShips.open(l, x, z + 5, 2) || !CorruptShips.open(l, x, z - 5, 2)) continue;
            int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
            double surf = top + l.getFluidState(new BlockPos(x, top, z)).getHeight(l, new BlockPos(x, top, z));
            VehicleEntity v = place(l, x + 0.5, surf - VehicleEntity.DRAFT, z + 0.5, p);
            if (v != null) {
                p.displayClientMessage(Component.literal("Sails on the horizon - PIRATES! They're coming about to board you!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
                l.playSound(null, v.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2F, 1.1F);
                return v;
            }
        }
        return null;
    }

    /** (Tests too) the pirates' ship and its crew, here, after this player. */
    public static VehicleEntity place(ServerLevel l, double x, double y, double z, ServerPlayer p) {
        VehicleEntity v = Vehicles.TYPES.get(VehicleKind.SHIP).get().create(l);
        if (v == null) return null;
        float yaw = (float) (Math.atan2(p.getZ() - z, p.getX() - x) * 180 / Math.PI) - 90F;
        v.moveTo(x, y, z, yaw, 0F);
        v.yBodyRot = yaw; v.yHeadRot = yaw;
        v.setVariant(1);                                                         // (the dark one)
        v.addTag(SHIP);
        v.getPersistentData().putUUID(TARGET, p.getUUID());
        l.addFreshEntity(v);
        int crew = 4 + l.random.nextInt(3);
        for (int i = 0; i < crew; i++) {
            var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(l);
            if (h == null) continue;
            h.moveTo(x, y + 3, z, yaw, 0F);
            try { h.finalizeSpawn(l, l.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), MobSpawnType.EVENT, null, null); } catch (Throwable ignored) {}
            boolean captain = i == 0;
            h.makeStoryFighter(captain ? 60F : 28F, captain ? 7F : 5F);
            h.setCustomName(Component.literal(captain ? "Pirate Captain" : "Pirate").withStyle(captain ? ChatFormatting.GOLD : ChatFormatting.RED));
            h.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(captain ? Items.DIAMOND_SWORD : l.random.nextFloat() < 0.35F ? Items.IRON_AXE : Items.IRON_SWORD));
            h.setDropChance(EquipmentSlot.MAINHAND, 0.08F);
            if (captain) h.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            h.addTag(PIRATE);
            if (captain) h.addTag(VehicleEntity.NPC_DRIVER_TAG);                    // (the captain steers)
            h.getPersistentData().putUUID(RAID, v.getUUID());
            h.setPersistenceRequired();
            l.addFreshEntity(h);
            h.startRiding(v, true);
        }
        raids++;
        return v;
    }

    // ------------------------------------------------------------------ the raid

    /** Every server tick of a pirate ship (VehicleEntity): it closes in firing, comes alongside, and its crew board. */
    static void tick(VehicleEntity v) {
        if (!(v.level() instanceof ServerLevel l)) return;
        Player t = quarry(v, l);
        List<LivingEntity> crew = crew(v, l);
        if (crew.isEmpty() && v.tickCount > 40) { sink(v, l, true); return; }       // (the whole crew beaten: they give up their treasure)
        if (t == null) {
            int alone = v.getPersistentData().getInt(ALONE) + 1;
            v.getPersistentData().putInt(ALONE, alone);
            v.npcDriveTo(v.position(), 0);
            if (alone > 20 * 60) leave(v, l, crew);
            return;
        }
        v.getPersistentData().putInt(ALONE, 0);
        if (v.tickCount % 20 == 0 && t instanceof ServerPlayer tsp) com.xenowarriors.raid.RaidHelp.assist(l, crew, java.util.List.of(tsp), false);   // (the crew outlined red - they stay on their ship)
        if (v.tickCount % 20 == 0) for (LivingEntity c : crew) if (c instanceof net.minecraft.world.entity.Mob m && (m.getTarget() == null || !m.getTarget().isAlive())) m.setTarget(t);
        double d = Math.sqrt(v.distanceToSqr(t));
        // sail in and come alongside (about 5 blocks off their side)
        Vec3 from = new Vec3(v.getX() - t.getX(), 0, v.getZ() - t.getZ());
        if (from.lengthSqr() < 1) from = new Vec3(1, 0, 0);
        v.npcDriveTo(t.position().add(from.normalize().scale(5)), d > 12 ? 0.9 : 0.35);
        // the guns, while it's still coming in
        if (v.tickCount % 70 == 0 && d < 40 && d > 9 && v.driver() != null) { CorruptShips.fire(v, l, t); fired++; }
        // alongside: they board, one after another
        if (d < 9 && v.tickCount % 15 == 0) {
            for (Entity e : new ArrayList<>(v.getPassengers())) {
                if (!(e instanceof net.minecraft.world.entity.Mob m) || !e.getTags().contains(PIRATE) || e.getTags().contains(VehicleEntity.NPC_DRIVER_TAG)) continue;
                m.stopRiding();
                Vec3 land = t.position().add((l.random.nextDouble() - 0.5) * 3, 0.6, (l.random.nextDouble() - 0.5) * 3);
                m.teleportTo(land.x, land.y, land.z);
                m.setDeltaMovement(0, 0.2, 0);
                m.setTarget(t);
                l.sendParticles(ParticleTypes.CLOUD, land.x, land.y, land.z, 8, 0.3, 0.2, 0.3, 0.02);
                l.playSound(null, BlockPos.containing(land), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1F, 0.8F);
                boarded++;
                break;                                                            // (one at a time)
            }
        }
    }

    private static Player quarry(VehicleEntity v, ServerLevel l) {
        if (v.getPersistentData().hasUUID(TARGET)) {
            Player p = l.getPlayerByUUID(v.getPersistentData().getUUID(TARGET));
            if (p != null && p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceToSqr(v) < 96 * 96) return p;
        }
        Player p = l.getNearestPlayer(v.getX(), v.getY(), v.getZ(), 64, x -> x.isAlive() && !x.isSpectator() && !((Player) x).isCreative());
        if (p != null) v.getPersistentData().putUUID(TARGET, p.getUUID());
        return p;
    }

    /** Its pirates still standing - aboard, or already over on your deck. */
    static List<LivingEntity> crew(VehicleEntity v, ServerLevel l) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, v.getBoundingBox().inflate(80), x -> x.isAlive() && x.getTags().contains(PIRATE)
                && x.getPersistentData().hasUUID(RAID) && x.getPersistentData().getUUID(RAID).equals(v.getUUID()))) out.add(e);
        return out;
    }

    /** Beaten (crew gone) or sunk: its treasure floats where it goes down, Money for everyone near. */
    static void sink(VehicleEntity v, ServerLevel l, boolean crewBeaten) {
        beaten++;
        for (LivingEntity c : crew(v, l)) { c.removeTag(VehicleEntity.NPC_DRIVER_TAG); }
        l.sendParticles(ParticleTypes.SPLASH, v.getX(), v.getY() + 1.2, v.getZ(), 120, 3, 0.5, 6, 0.2);
        l.sendParticles(ParticleTypes.LARGE_SMOKE, v.getX(), v.getY() + 2, v.getZ(), 40, 2, 1, 4, 0.03);
        l.playSound(null, v.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1F, 0.7F);
        double top = v.waterTop();
        BlockPos at = Double.isNaN(top) ? v.blockPosition() : BlockPos.containing(v.getX(), top - 0.5, v.getZ());
        for (int k = 0; k < 3 && !(l.getBlockState(at).isAir() || l.getBlockState(at).is(Blocks.WATER)); k++) at = at.above();
        boolean wet = l.getFluidState(at).is(FluidTags.WATER);
        if (l.setBlock(at, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, wet), 3) && l.getBlockEntity(at) instanceof ChestBlockEntity c)
            c.setLootTable(l.random.nextInt(2) == 0 ? BuiltInLootTables.BURIED_TREASURE : BuiltInLootTables.SHIPWRECK_TREASURE, l.random.nextLong());
        long pay = 250 + l.random.nextInt(251);
        for (ServerPlayer p : l.getEntitiesOfClass(ServerPlayer.class, v.getBoundingBox().inflate(64))) {
            com.xenowarriors.economy.Money.add(p, pay, true);
            p.displayClientMessage(Component.literal(crewBeaten ? "The pirates are beaten! Their ship goes down - its treasure chest floats on the waves." : "The pirate ship sinks! Its treasure chest floats on the waves.").withStyle(ChatFormatting.GOLD), false);
        }
        for (Entity e : new ArrayList<>(v.getPassengers())) e.stopRiding();
        v.discard();
    }

    /** Nobody about: it sails off (gone, with whoever's still aboard). */
    private static void leave(VehicleEntity v, ServerLevel l, List<LivingEntity> crew) {
        for (LivingEntity c : crew) c.discard();
        for (Entity e : new ArrayList<>(v.getPassengers())) e.discard();
        v.discard();
    }
}
