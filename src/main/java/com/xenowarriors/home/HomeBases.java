package com.xenowarriors.home;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Bases: a Home Chest claims the land within {@value #R} blocks of it (every height) for whoever placed it.
 * <ul>
 *   <li>Only the owner breaks or builds there (Creative operators too). Their own bots still chop trees and mine ore
 *       there; nobody else's.</li>
 *   <li>Nothing tears it up: explosions, mobs (creepers, Endermen, the Wither...), DragonMineZ ki blasts and skills
 *       that break blocks - the blocks stay.</li>
 *   <li>A ring of light shows its edge (client BaseRingClient) - yours green, someone else's red.</li>
 *   <li>A new Home Chest can't go within {@value #GAP} blocks of another base's chest (so no circle sits inside or
 *       across another).</li>
 * </ul>
 * Home Chests placed before this came in are bases too (claimed as they load, when they don't crowd another).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HomeBases extends SavedData {
    public static final int R = 150, GAP = 300;

    public record Base(ResourceKey<Level> dim, BlockPos pos, UUID owner) {
        boolean covers(Level l, int x, int z) {
            if (l.dimension() != dim) return false;
            long dx = x - pos.getX(), dz = z - pos.getZ();
            return dx * dx + dz * dz <= (long) R * R;
        }
    }

    private final List<Base> bases = new ArrayList<>();
    /** The names players gave their bases (by key()). */
    private final Map<String, String> names = new HashMap<>();
    /** The running server's bases (null: none loaded yet). */
    private static volatile List<Base> cache = List.of();

    /** (Tests) blocks kept from breaking, placements stopped, chests refused. */
    public static int kept, stopped, refused;

    public static HomeBases get(MinecraftServer s) {
        HomeBases h = s.overworld().getDataStorage().computeIfAbsent(HomeBases::load, HomeBases::new, "xenowarriors_bases");
        cache = List.copyOf(h.bases);
        return h;
    }

    private static HomeBases load(CompoundTag t) {
        HomeBases h = new HomeBases();
        for (var e : t.getList("bases", 10)) {
            CompoundTag c = (CompoundTag) e;
            ResourceLocation d = ResourceLocation.tryParse(c.getString("dim"));
            if (d == null || !c.hasUUID("owner")) continue;
            Base b = new Base(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, d), BlockPos.of(c.getLong("pos")), c.getUUID("owner"));
            h.bases.add(b);
            if (!c.getString("name").isEmpty()) h.names.put(key(b), c.getString("name"));
        }
        return h;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        ListTag l = new ListTag();
        for (Base b : bases) {
            CompoundTag c = new CompoundTag();
            c.putString("dim", b.dim.location().toString());
            c.putLong("pos", b.pos.asLong());
            c.putUUID("owner", b.owner);
            String n = names.get(key(b));
            if (n != null) c.putString("name", n);
            l.add(c);
        }
        t.put("bases", l);
        return t;
    }

    // ------------------------------------------------------------------ the list

    /** The base covering this spot, or null. */
    public static Base at(LevelAccessor level, BlockPos pos) {
        if (!(level instanceof Level l) || l.isClientSide) return null;
        List<Base> c = cache;
        if (c.isEmpty()) return null;
        for (Base b : c) if (b.covers(l, pos.getX(), pos.getZ())) return b;
        return null;
    }

    /** Inside someone's base. */
    public static boolean protects(LevelAccessor level, BlockPos pos) { return at(level, pos) != null; }

    /** Another base's chest closer than GAP to here (not counting the one at {@code except}). */
    public static Base crowding(Level l, BlockPos pos, BlockPos except) {
        for (Base b : cache) {
            if (b.dim != l.dimension() || b.pos.equals(except)) continue;
            long dx = pos.getX() - b.pos.getX(), dz = pos.getZ() - b.pos.getZ();
            if (dx * dx + dz * dz < (long) GAP * GAP) return b;
        }
        return null;
    }

    /** A Home Chest placed: its base. False if it's too close to another. */
    public static boolean claim(MinecraftServer s, Level l, BlockPos pos, UUID owner) {
        HomeBases h = get(s);
        for (Base b : h.bases) if (b.dim == l.dimension() && b.pos.equals(pos)) return true;
        if (crowding(l, pos, null) != null) return false;
        h.bases.add(new Base(l.dimension(), pos.immutable(), owner));
        h.setDirty();
        cache = List.copyOf(h.bases);
        return true;
    }

    /** Its Home Chest is gone: so is the base. */
    public static void unclaim(MinecraftServer s, Level l, BlockPos pos) {
        HomeBases h = get(s);
        if (h.bases.removeIf(b -> b.dim == l.dimension() && b.pos.equals(pos))) { h.names.remove(l.dimension().location() + "|" + pos.asLong()); h.setDirty(); cache = List.copyOf(h.bases); }
    }

    // ------------------------------------------------------------------ names (the Home Key)

    public static final String DEFAULT_NAME = "Home Base";
    public static final int NAME_MAX = 32;

    /** A base's key: "<dimension>|<chest pos as a long>". */
    public static String key(Base b) { return b.dim.location() + "|" + b.pos.asLong(); }

    /** A player's bases, oldest first. */
    public static List<Base> owned(MinecraftServer s, UUID owner) {
        List<Base> l = new ArrayList<>();
        for (Base b : get(s).bases) if (b.owner.equals(owner)) l.add(b);
        return l;
    }

    /** The base with this key, or null. */
    public static Base byKey(MinecraftServer s, String key) {
        for (Base b : get(s).bases) if (key(b).equals(key)) return b;
        return null;
    }

    public static String name(MinecraftServer s, Base b) {
        String n = get(s).names.get(key(b));
        return n == null || n.isEmpty() ? DEFAULT_NAME : n;
    }

    /** Names it (no colour codes, trimmed, at most NAME_MAX letters; blank: back to the default). */
    public static void rename(MinecraftServer s, Base b, String name) {
        String n = clean(name);
        HomeBases h = get(s);
        if (n.isEmpty()) h.names.remove(key(b)); else h.names.put(key(b), n);
        h.setDirty();
    }

    /** Names it only if it has no name yet (a Base Kit names its base after itself). */
    public static void nameIfUnset(MinecraftServer s, Level l, BlockPos pos, String name) {
        HomeBases h = get(s);
        for (Base b : h.bases) if (b.dim == l.dimension() && b.pos.equals(pos)) { if (!h.names.containsKey(key(b))) { h.names.put(key(b), clean(name)); h.setDirty(); } return; }
    }

    static String clean(String name) {
        String n = name == null ? "" : name.replaceAll("\u00a7.?", "").replaceAll("\\p{Cntrl}", "").trim();
        return n.length() > NAME_MAX ? n.substring(0, NAME_MAX).trim() : n;
    }

    /** The bases near a spot (for the rings). */
    public static List<Base> near(Level l, double x, double z, double within) {
        List<Base> out = new ArrayList<>();
        for (Base b : cache) {
            if (b.dim != l.dimension()) continue;
            double dx = x - b.pos.getX(), dz = z - b.pos.getZ();
            if (dx * dx + dz * dz < within * within) out.add(b);
        }
        return out;
    }

    // ------------------------------------------------------------------ who may

    private static boolean builder(Player p) { return p.isCreative() && p.hasPermissions(2); }

    /** May this player break / build here. */
    public static boolean may(Player p, LevelAccessor level, BlockPos pos) {
        Base b = at(level, pos);
        return b == null || p == null || builder(p) || b.owner.equals(p.getUUID());
    }

    /** May this bot break a block here (its owner's base: yes - trees, ore; anyone else's: no). */
    public static boolean botMay(com.xenowarriors.bot.PartyBotEntity bot, LevelAccessor level, BlockPos pos) {
        Base b = at(level, pos);
        return b == null || b.owner.equals(bot.ownerId());
    }

    private static void tell(Player p, Base b) {
        if (!(p instanceof ServerPlayer sp) || sp.tickCount - sp.getPersistentData().getInt("xw_base_told") < 20) return;
        sp.getPersistentData().putInt("xw_base_told", sp.tickCount);
        ServerPlayer o = sp.server.getPlayerList().getPlayer(b.owner);
        String who = o != null ? o.getGameProfile().getName() + "'s" : "someone's";
        sp.displayClientMessage(Component.literal("This is " + who + " base - only they can build or break here").withStyle(ChatFormatting.RED), true);
    }

    // ------------------------------------------------------------------ the rules

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent e) {
        Player p = e.getPlayer();
        if (p == null || may(p, e.getLevel(), e.getPos())) return;
        if (p instanceof FakePlayer) { e.setCanceled(true); kept++; return; }
        e.setCanceled(true);
        kept++;
        tell(p, at(e.getLevel(), e.getPos()));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (e.getLevel().isClientSide()) return;
        // a new Home Chest: not within GAP of another base
        if (e.getPlacedBlock().getBlock() instanceof HomeChestBlock && e.getLevel() instanceof Level l) {
            Base c = crowding(l, e.getPos(), e.getPos());
            boolean extra = c != null && e.getEntity() instanceof Player pl && c.owner.equals(pl.getUUID()) && c.covers(l, e.getPos().getX(), e.getPos().getZ());   // (another chest in your own base: fine - just storage)
            if (c != null && !extra) {
                e.setCanceled(true);
                refused++;
                if (e.getEntity() instanceof ServerPlayer sp) {
                    long dx = e.getPos().getX() - c.pos.getX(), dz = e.getPos().getZ() - c.pos.getZ();
                    sp.displayClientMessage(Component.literal("Too close to another base (" + Math.round(Math.sqrt(dx * dx + dz * dz)) + " blocks - a base needs " + GAP + ")").withStyle(ChatFormatting.RED), true);
                }
                return;
            }
        }
        if (e.getEntity() instanceof Player p) {
            if (may(p, e.getLevel(), e.getPos())) return;
            e.setCanceled(true);
            stopped++;
            tell(p, at(e.getLevel(), e.getPos()));
        } else if (e.getEntity() != null && protects(e.getLevel(), e.getPos())
                && !(e.getEntity() instanceof com.xenowarriors.bot.PartyBotEntity b && botMay(b, e.getLevel(), e.getPos()))) {
            e.setCanceled(true);                                                // (an Enderman putting a block down, someone else's bot...)
            stopped++;
        }
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent e) {
        if (e.getTarget() == null || e.getLevel().isClientSide || !(e.getTarget() instanceof net.minecraft.world.phys.BlockHitResult hit)) return;
        BlockPos at = hit.getBlockPos();
        if (may(e.getEntity(), e.getLevel(), at) && may(e.getEntity(), e.getLevel(), at.relative(hit.getDirection()))) return;
        e.setCanceled(true);
        stopped++;
        tell(e.getEntity(), at(e.getLevel(), at) != null ? at(e.getLevel(), at) : at(e.getLevel(), at.relative(hit.getDirection())));
    }

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock e) {
        if (e.getLevel().isClientSide || may(e.getEntity(), e.getLevel(), e.getPos())) return;
        e.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }

    /** Explosions still hurt, but the base stays. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onExplode(ExplosionEvent.Detonate e) {
        if (cache.isEmpty()) return;
        int n = e.getAffectedBlocks().size();
        e.getAffectedBlocks().removeIf(p -> protects(e.getLevel(), p));
        kept += n - e.getAffectedBlocks().size();
    }

    @SubscribeEvent
    public static void onLivingDestroy(LivingDestroyBlockEvent e) {
        if (!protects(e.getEntity().level(), e.getPos())) return;
        if (e.getEntity() instanceof com.xenowarriors.bot.PartyBotEntity b && botMay(b, e.getEntity().level(), e.getPos())) return;
        e.setCanceled(true);
        kept++;
    }

    @SubscribeEvent
    public static void onMobGrief(EntityMobGriefingEvent e) {
        if (e.getEntity() == null || e.getEntity() instanceof Player || e.getEntity().level().isClientSide) return;
        if (e.getEntity() instanceof com.xenowarriors.bot.PartyBotEntity b && botMay(b, b.level(), b.blockPosition())) return;
        if (protects(e.getEntity().level(), e.getEntity().blockPosition())) e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }

    // ------------------------------------------------------------------ the rings, to players near a base

    private static final Map<UUID, String> SENT = new HashMap<>();

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 40 != 21) return;
        List<Base> near = near(p.level(), p.getX(), p.getZ(), R + 120);
        StringBuilder key = new StringBuilder(p.level().dimension().location().toString());
        for (Base b : near) key.append('|').append(b.pos.asLong()).append(b.owner.equals(p.getUUID()) ? 'y' : 'n');
        if (key.toString().equals(SENT.get(p.getUUID()))) return;
        SENT.put(p.getUUID(), key.toString());
        List<long[]> l = new ArrayList<>();
        for (Base b : near) l.add(new long[]{b.pos.asLong(), b.owner.equals(p.getUUID()) ? 1 : 0});
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.BasesPacket(l), p);
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) { SENT.remove(e.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onStarted(net.minecraftforge.event.server.ServerStartedEvent e) { get(e.getServer()); }

    public static void serverReset() { cache = List.of(); SENT.clear(); kept = stopped = refused = 0; }
}
