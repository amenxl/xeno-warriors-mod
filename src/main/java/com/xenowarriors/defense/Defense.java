package com.xenowarriors.defense;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.PlayerCharacter;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Defense mode (the user: "think of Dungeon Defenders"): defend a giant crystal from waves of enemies, on 20 levels
 * over five maps, with up to four players.
 * <ul>
 *   <li><b>Build time</b> before each wave (a minute before the first, half a minute after): your inventory is put
 *   away and you get a Statue Token for every character you can play, Barricades, Traps and the Battle Horn. Arrows
 *   run down the lanes the enemies will come along. Statues and builds cost nothing but Mana (statues: a few each).</li>
 *   <li><b>Statues</b>: your characters, standing in stone on a pedestal, fighting from there - blasts at the nearest
 *   enemy, now and then one of their skills - as hard as you've raised that character (its stats).</li>
 *   <li><b>Waves</b>: your things back; enemies come out of the gates and go for the crystal (or you, or a barricade
 *   in their way). The boss of every fifth level comes in its last wave.</li>
 *   <li>Win: XP, Money, Kingdom Hearts materials, DragonMineZ's Senzu Beans - and the next level. Beat all 20 and
 *   Infinite opens: waves till the crystal falls, for a high score - and everything you win in it is kept.</li>
 *   <li>Whatever you win that doesn't fit goes into a chest where you come back out.</li>
 * </ul>
 * Upgrades (the menu, for Money): the crystal's max health. Its look: the Crystal, a Heart (Kingdom Keys), Shenron or
 * a Dragon Ball (DragonMineZ).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Defense {
    private Defense() {}

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, XenoWarriors.id("defense"));
    public static final int Y = 80, SPACING = 1024, MAX_PLAYERS = 4, MAX_ALIVE = 30;
    public static final int BUILD = 0, WAVE = 1, WON = 2, LOST = 3;
    public static final String ROOT = "xw_defense", STASH = "xw_def_stash", STATUE_TAG = "xw_def_statue", ENEMY_TAG = "xw_def_enemy";
    public static final float CRYSTAL_BASE = 400F, UPGRADE = 0.25F;
    public static final int MAX_UPGRADES = 12;
    public static final String[] LOOKS = {"crystal", "heart", "shenron", "dball1", "dball2", "dball3", "dball4", "dball5", "dball6", "dball7"};

    /** (Tests) */
    public static int wavesStarted, statuesPlaced, enemiesSpawned, levelsWon, shots, skillsUsed, trapsHit, barricadeHits;

    record Back(ResourceKey<Level> dim, Vec3 pos, float yaw) {}

    static final class Statue {
        final UUID id, owner; final BlockPos at; final String key; final int[] stats; long next;
        Statue(UUID id, UUID owner, BlockPos at, String key, int[] stats) { this.id = id; this.owner = owner; this.at = at; this.key = key; this.stats = stats; }
    }

    public static final class Run {
        int slot, level, gates, phase = BUILD, wave = 1, timer, mana, toSpawn, spawnCd, gateTurn, kills, end = -1, lostSight;
        boolean bossDue;
        long score;
        BlockPos center;
        DefenseMaps.Map map;
        UUID leader, crystal;
        float crystalMax;
        String look = "crystal";
        final Set<UUID> players = new LinkedHashSet<>();
        final Map<UUID, Back> back = new HashMap<>();
        final Set<UUID> enemies = new LinkedHashSet<>();
        final List<Statue> statues = new ArrayList<>();
        final Map<BlockPos, DefenseItems.Kind> traps = new LinkedHashMap<>();
        final Map<BlockPos, Float> walls = new LinkedHashMap<>();
        final Map<UUID, List<ItemStack>> won = new HashMap<>();
        ServerBossEvent barCrystal, barInfo;
    }

    private static final Map<Integer, Run> RUNS = new HashMap<>();
    private static final Map<UUID, Run> BY_PLAYER = new HashMap<>();

    public static boolean is(Level l) { return l.dimension() == LEVEL; }

    /** (The world closing) no runs carried into the next one - your things come back when you log in there. */
    public static void serverReset() { RUNS.clear(); BY_PLAYER.clear(); }
    public static boolean in(Player p) { return BY_PLAYER.containsKey(p.getUUID()); }
    public static Run runOf(Player p) { return BY_PLAYER.get(p.getUUID()); }

    static Component msg(String s, ChatFormatting c) { return Component.literal(s).withStyle(c); }

    // ------------------------------------------------------------------ progress (each player's own)

    static CompoundTag data(Player p) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag d = pers.getCompound(ROOT);
        pers.put(ROOT, d);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
        return d;
    }

    public static int beaten(Player p) { return data(p).getInt("beaten"); }
    public static long best(Player p) { return data(p).getLong("best"); }
    public static int upgrades(Player p) { return data(p).getInt("up"); }
    public static String look(Player p) { String l = data(p).getString("look"); return l.isEmpty() ? "crystal" : l; }
    public static long upgradeCost(int have) { return 1500L * (have + 1); }

    /** Looks this player can pick (Heart: Kingdom Keys; Shenron and the Dragon Balls: DragonMineZ). */
    public static boolean lookAvailable(String look) {
        if (look.equals("heart")) return net.minecraftforge.fml.ModList.get().isLoaded("kingdomkeys");
        if (look.equals("shenron") || look.startsWith("dball")) return net.minecraftforge.fml.ModList.get().isLoaded("dragonminez");
        return look.equals("crystal");
    }

    public static void cycleLook(ServerPlayer p) {
        String cur = look(p);
        int i = 0;
        for (int k = 0; k < LOOKS.length; k++) if (LOOKS[k].equals(cur)) i = k;
        for (int n = 1; n <= LOOKS.length; n++) {
            String next = LOOKS[(i + n) % LOOKS.length];
            if (lookAvailable(next)) { data(p).putString("look", next); break; }
        }
        Run r = runOf(p);
        if (r != null && p.getUUID().equals(r.leader)) { r.look = look(p); if (crystal(r) != null) crystal(r).setLook(r.look); }
        sendState(p);
    }

    public static void upgrade(ServerPlayer p) {
        int u = upgrades(p);
        if (u >= MAX_UPGRADES) { p.displayClientMessage(msg("The crystal is fully upgraded", ChatFormatting.GRAY), true); return; }
        long cost = upgradeCost(u);
        if (!p.isCreative() && !com.xenowarriors.economy.Money.take(p, cost)) { p.displayClientMessage(msg("Not enough Money (" + com.xenowarriors.economy.Money.fmt(cost) + ")", ChatFormatting.RED), true); return; }
        data(p).putInt("up", u + 1);
        p.displayClientMessage(msg("Crystal upgraded: +" + Math.round(UPGRADE * 100 * (u + 1)) + "% max health", ChatFormatting.AQUA), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1F, 1.2F);
        sendState(p);
    }

    public static void sendState(ServerPlayer p) {
        Run r = runOf(p);
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.DefensePacket(beaten(p), best(p), upgrades(p), look(p), r != null,
                com.xenowarriors.economy.Money.get(p)), p);
    }

    // ------------------------------------------------------------------ starting / joining / leaving

    static String blocked(ServerPlayer p) {
        return !p.isAlive() || p.isSpectator() ? "You can't start Defense right now"
                : in(p) ? "You're already defending"
                : com.xenowarriors.tower.Tower.is(p.level()) || is(p.level()) ? "Not from here"
                : com.xenowarriors.journey.Journey.inLobbyOrRun(p) ? "Not on a Journey"
                : com.xenowarriors.party.Duels.inDuel(p) || com.xenowarriors.party.Duels.isKnockedOut(p) ? "Not now"
                : com.xenowarriors.vr.Vr.is(p.level()) ? "Take the VR goggles off first"
                : com.xenowarriors.story.StoryRun.runOf(p) != null ? "Not during a story mission"
                : com.xenowarriors.mikiko.HekubladeRealm.inRealm(p) || com.xenowarriors.mikiko.HekubladeRealm.isPrisoner(p) ? "Not from inside a Hekublade"
                : p.server.getWorldData().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL ? "Defense doesn't open on Peaceful difficulty"
                : null;
    }

    /** From the menu: this level (0 = Infinite). */
    public static void start(ServerPlayer p, int level) {
        String why = blocked(p);
        if (why != null) { p.displayClientMessage(msg(why, ChatFormatting.RED), true); return; }
        if (level < 0 || level > DefenseLevels.LEVELS || (level == 0 && beaten(p) < DefenseLevels.LEVELS) || (level > 0 && level > beaten(p) + 1 && !p.isCreative())) {
            p.displayClientMessage(msg(level == 0 ? "Beat all 20 levels to open Infinite" : "Beat level " + (level - 1) + " first", ChatFormatting.RED), true);
            return;
        }
        ServerLevel l = p.server.getLevel(LEVEL);
        if (l == null) { p.sendSystemMessage(msg("The Defense dimension isn't loaded.", ChatFormatting.RED)); return; }
        int slot = 0;
        while (RUNS.containsKey(slot)) slot++;
        Run r = new Run();
        r.slot = slot;
        r.level = level;
        r.leader = p.getUUID();
        r.center = new BlockPos(slot * SPACING + SPACING / 2, Y, SPACING / 2);
        r.map = level == 0 ? DefenseMaps.MAPS.get(p.getRandom().nextInt(DefenseMaps.MAPS.size())) : DefenseLevels.map(level);
        r.gates = DefenseLevels.gates(level, r.map);
        r.look = look(p);
        RUNS.put(slot, r);
        DefenseMaps.build(l, r.center, r.map, r.gates);
        // who comes: you, and up to three of your party close by
        List<ServerPlayer> going = new ArrayList<>();
        going.add(p);
        for (ServerPlayer m : com.xenowarriors.party.Parties.members(p))
            if (m != p && going.size() < MAX_PLAYERS && m.level() == p.level() && m.distanceToSqr(p) < 32 * 32 && blocked(m) == null) going.add(m);
        r.crystalMax = CRYSTAL_BASE * (1F + UPGRADE * upgrades(p)) * (1F + 0.5F * (going.size() - 1));
        DefenseCrystalEntity c = DefenseEntities.CRYSTAL.get().create(l);
        if (c != null) {
            c.moveTo(r.center.getX() + 0.5, Y + 1, r.center.getZ() + 0.5, 0F, 0F);
            var h = c.getAttribute(Attributes.MAX_HEALTH);
            if (h != null) h.setBaseValue(r.crystalMax);
            c.setHealth(r.crystalMax);
            c.setLook(r.look);
            l.addFreshEntity(c);
            r.crystal = c.getUUID();
        }
        r.mana = 120 + 20 * Math.max(1, level);
        r.barCrystal = new ServerBossEvent(Component.literal("Crystal"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
        r.barInfo = new ServerBossEvent(Component.literal("Defense"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        for (ServerPlayer m : going) join(m, r);
        for (ServerPlayer m : com.xenowarriors.party.Parties.members(p))
            if (!going.contains(m)) m.sendSystemMessage(msg(p.getName().getString() + " started Defense (level " + (level == 0 ? "Infinite" : level) + ") - only " + MAX_PLAYERS + " can play at once.", ChatFormatting.GRAY));
        beginBuild(r, p.server);
    }

    static void join(ServerPlayer p, Run r) {
        ServerLevel l = p.server.getLevel(LEVEL);
        if (l == null) return;
        r.players.add(p.getUUID());
        r.back.put(p.getUUID(), new Back(p.level().dimension(), p.position(), p.getYRot()));
        BY_PLAYER.put(p.getUUID(), r);
        r.barCrystal.addPlayer(p);
        r.barInfo.addPlayer(p);
        // your bots wait for you (they'd only get in the way of the statues): put away like when you leave for the Tower
        for (PartyBotEntity b : new ArrayList<>(com.xenowarriors.bot.PartyBots.bots(p))) com.xenowarriors.bot.PartyBots.stashOne(p, b, "xw_def_bot");
        double a = r.players.size() * 1.4;
        p.teleportTo(l, r.center.getX() + 0.5 + Math.cos(a) * 5, Y + 1, r.center.getZ() + 0.5 + Math.sin(a) * 5, p.getYRot(), 0F);
        p.sendSystemMessage(msg("DEFENSE - " + r.map.name + (r.level == 0 ? " (Infinite)" : " - Level " + r.level + ": " + DefenseLevels.waves(r.level) + " waves") + ". Protect the crystal!", ChatFormatting.AQUA));
        p.sendSystemMessage(msg("Build time: place your statues, barricades and traps. Arrows show where the enemies will come from. Blow the Battle Horn when you're ready.", ChatFormatting.GRAY));
    }

    public static void leave(ServerPlayer p, String why) {
        Run r = BY_PLAYER.remove(p.getUUID());
        restore(p);
        if (r == null) return;
        r.players.remove(p.getUUID());
        if (r.barCrystal != null) r.barCrystal.removePlayer(p);
        if (r.barInfo != null) r.barInfo.removePlayer(p);
        if (p.getUUID().equals(r.leader) && !r.players.isEmpty()) r.leader = r.players.iterator().next();
        Back b = r.back.remove(p.getUUID());
        List<ItemStack> won = r.won.remove(p.getUUID());
        if (is(p.level()) && b != null) {
            ServerLevel to = p.server.getLevel(b.dim());
            if (to == null) to = p.server.overworld();
            p.teleportTo(to, b.pos().x, b.pos().y, b.pos().z, b.yaw(), 0F);
        }
        com.xenowarriors.bot.PartyBots.unstash(p, "xw_def_bot", null);               // (your bots back)
        if (won != null) give(p, won);
        if (why != null) p.sendSystemMessage(msg(why, ChatFormatting.GRAY));
        if (r.players.isEmpty()) close(r, p.server);
    }

    /** What you won: into your inventory - what doesn't fit, into a chest beside you. */
    static void give(ServerPlayer p, List<ItemStack> items) {
        List<ItemStack> over = new ArrayList<>();
        for (ItemStack s : items) if (!s.isEmpty() && !p.getInventory().add(s)) over.add(s);
        if (over.isEmpty()) return;
        ServerLevel l = p.serverLevel();
        BlockPos at = p.blockPosition().relative(p.getDirection());
        for (int i = 0; i < 6 && !(l.getBlockState(at).isAir() || l.getBlockState(at).canBeReplaced()); i++) at = at.above();
        boolean room = l.getBlockState(at).isAir() || l.getBlockState(at).canBeReplaced();
        if (room) l.setBlock(at, Blocks.CHEST.defaultBlockState(), 3);               // (never over a block that's there)
        int slot = 0;
        if (room && l.getBlockEntity(at) instanceof ChestBlockEntity chest) {
            Iterator<ItemStack> it = over.iterator();
            while (it.hasNext() && slot < chest.getContainerSize()) { chest.setItem(slot++, it.next()); it.remove(); }
        }
        for (ItemStack s : over) p.drop(s, false);
        p.sendSystemMessage(msg(room ? "Your rewards didn't all fit: the rest is in a chest beside you." : "Your rewards didn't all fit: the rest is on the ground by you.", ChatFormatting.GOLD));
    }

    static void close(Run r, MinecraftServer server) {
        ServerLevel l = server.getLevel(LEVEL);
        if (l != null) {
            for (UUID id : r.enemies) { Entity e = l.getEntity(id); if (e != null) e.discard(); }
            for (Statue s : r.statues) { Entity e = l.getEntity(s.id); if (e != null) { com.xenowarriors.bot.PartyBots.forgetFake(s.id); e.discard(); } }
            Entity c = r.crystal == null ? null : l.getEntity(r.crystal);
            if (c != null) c.discard();
            for (Entity e : l.getEntitiesOfClass(Entity.class, new AABB(r.center).inflate(DefenseMaps.R + 4, 20, DefenseMaps.R + 4), e -> e instanceof ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb || e.getTags().contains(ENEMY_TAG)))
                e.discard();
        }
        if (r.barCrystal != null) r.barCrystal.removeAllPlayers();
        if (r.barInfo != null) r.barInfo.removeAllPlayers();
        RUNS.remove(r.slot);
    }

    // ------------------------------------------------------------------ the inventory swap

    /** Puts their inventory away (saved with them: it comes back even after a crash) and hands out the build kit. */
    static void stash(ServerPlayer p, Run r) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!pers.contains(STASH)) {
            pers.put(STASH, p.getInventory().save(new ListTag()));
            p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
            p.getInventory().clearContent();
        }
        kit(p, r);
    }

    /** Their own inventory back (the build kit goes). */
    static void restore(ServerPlayer p) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!pers.contains(STASH)) return;
        List<ItemStack> keep = new ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.isEmpty() && !DefenseItems.is(s)) keep.add(s.copy());                // (anything picked up meanwhile stays yours)
        }
        p.getInventory().clearContent();
        p.getInventory().load(pers.getList(STASH, 10));
        pers.remove(STASH);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
        for (ItemStack s : keep) if (!p.getInventory().add(s)) p.drop(s, false);
    }

    /** The build kit: a token per playable character (not ones already standing), barricades, traps, the horn. */
    static void kit(ServerPlayer p, Run r) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (DefenseItems.is(inv.getItem(i))) inv.setItem(i, ItemStack.EMPTY);
        inv.add(new ItemStack(DefenseItems.HORN.get()));
        inv.add(new ItemStack(DefenseItems.BARRICADE.get(), 16));
        inv.add(new ItemStack(DefenseItems.SPIKE_TRAP.get(), 16));
        inv.add(new ItemStack(DefenseItems.FIRE_TRAP.get(), 16));
        inv.add(new ItemStack(DefenseItems.FROST_TRAP.get(), 16));
        boolean all = true;
        for (ItemStack token : tokens(p, r)) if (inv.getFreeSlot() < 0) all = false; else inv.add(token);
        if (!all) p.sendSystemMessage(msg("You have more characters than fit in your inventory: sneak and right-click a Statue Token to change who it is.", ChatFormatting.GRAY));
    }

    /** A Statue Token for each character they can play that isn't standing yet - their own characters too. */
    static List<ItemStack> tokens(ServerPlayer p, Run r) {
        List<ItemStack> l = new ArrayList<>();
        Set<String> standing = new java.util.HashSet<>();
        for (Statue s : r.statues) if (s.owner.equals(p.getUUID())) standing.add(s.key);
        for (CharacterType t : CharacterType.PLAYABLE) {
            if (!com.xenowarriors.character.Seasons.unlocked(p.server, t.season()) || !com.xenowarriors.story.Story.playable(p, t) || standing.contains(t.getId())) continue;
            l.add(DefenseItems.token(t.getId(), t.getDisplayName()));
        }
        for (int i = 0; i < com.xenowarriors.you.YouSlot.SLOTS; i++) {
            String k = PlayerCharacter.key(CharacterType.YOU, i);
            var s = com.xenowarriors.bot.PartyBots.ownSlot(p, k);
            if (s != null && !standing.contains(k)) l.add(DefenseItems.token(k, Component.literal(s.name == null || s.name.isEmpty() ? "You" : s.name)));
        }
        return l;
    }

    /** Sneak + right-click with a token: it becomes the next character that has no token in the inventory. */
    static ItemStack nextToken(ServerPlayer p, ItemStack held) {
        Run r = runOf(p);
        if (r == null || r.phase != BUILD) return held;
        Set<String> have = new java.util.HashSet<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (DefenseItems.is(s) && s.hasTag()) have.add(s.getTag().getString("char"));
        }
        String cur = held.getOrCreateTag().getString("char");
        List<ItemStack> all = tokens(p, r);
        int at = 0;
        for (int i = 0; i < all.size(); i++) if (all.get(i).getTag().getString("char").equals(cur)) at = i;
        for (int n = 1; n < all.size(); n++) {
            ItemStack s = all.get((at + n) % all.size());
            if (!have.contains(s.getTag().getString("char"))) {
                p.displayClientMessage(s.getHoverName(), true);
                return s;
            }
        }
        p.displayClientMessage(msg("You have a token for everyone already", ChatFormatting.GRAY), true);
        return held;
    }

    /** How many statues each player may have standing. */
    public static int statueCap(Run r) { return r.level == 0 ? 8 : Math.min(8, 3 + r.level / 4); }
    public static final int STATUE_MANA = 25;

    // ------------------------------------------------------------------ build phase / waves

    static void beginBuild(Run r, MinecraftServer server) {
        r.phase = BUILD;
        r.timer = DefenseLevels.buildSeconds(r.wave) * 20;
        for (UUID id : r.players) { ServerPlayer p = server.getPlayerList().getPlayer(id); if (p != null) stash(p, r); }
        tell(r, server, "Build time - wave " + r.wave + (r.level > 0 ? " of " + DefenseLevels.waves(r.level) : "") + " in " + r.timer / 20 + "s.", ChatFormatting.GREEN);
    }

    /** The Battle Horn: the wave now. */
    public static void ready(ServerPlayer p) {
        Run r = runOf(p);
        if (r == null || r.phase != BUILD) return;
        r.timer = Math.min(r.timer, 20);
        p.level().playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 2F, 1F);
    }

    static void startWave(Run r, MinecraftServer server) {
        r.phase = WAVE;
        int n = 0;
        for (UUID id : r.players) { ServerPlayer p = server.getPlayerList().getPlayer(id); if (p != null) { restore(p); n++; } }
        r.toSpawn = DefenseLevels.count(r.level, r.wave, Math.max(1, n));
        r.bossDue = DefenseLevels.bossWave(r.level, r.wave);
        r.spawnCd = 40;
        wavesStarted++;
        tell(r, server, "Wave " + r.wave + "! " + r.toSpawn + " enemies" + (r.bossDue ? " - and a boss!" : "") + ".", ChatFormatting.RED);
        ServerLevel l = server.getLevel(LEVEL);
        if (l != null) l.playSound(null, r.center, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3F, 0.8F);
    }

    static void tell(Run r, MinecraftServer server, String s, ChatFormatting c) {
        for (UUID id : r.players) { ServerPlayer p = server.getPlayerList().getPlayer(id); if (p != null) p.sendSystemMessage(msg(s, c)); }
    }

    static DefenseCrystalEntity crystal(Run r) {
        MinecraftServer s = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        ServerLevel l = s == null ? null : s.getLevel(LEVEL);
        return l != null && r.crystal != null && l.getEntity(r.crystal) instanceof DefenseCrystalEntity c ? c : null;
    }

    static void crystalHit(DefenseCrystalEntity c, float amount) {
        for (Run r : RUNS.values()) if (c.getUUID().equals(r.crystal)) {
            if (c.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.getX(), c.getY() + 2, c.getZ(), 10, 0.8, 1.2, 0.8, 0.2);
            if (c.getHealth() <= 0 && r.phase == WAVE) lose(r, c.getServer());   // (hurt has already taken it off)
        }
    }

    static void lose(Run r, MinecraftServer server) {
        if (r.phase == LOST || r.phase == WON) return;
        r.phase = LOST;
        r.end = 120;
        long score = r.level == 0 ? score(r) : 0;
        if (r.level == 0) for (UUID id : r.players) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && score > best(p)) { data(p).putLong("best", score); p.sendSystemMessage(msg("New best Infinite score: " + score + "!", ChatFormatting.GOLD)); }
        }
        tell(r, server, r.level == 0 ? "The crystal fell after " + (r.wave - 1) + " waves. Score: " + score + " - everything you won is yours." : "The crystal fell! Defense lost.", ChatFormatting.DARK_RED);
    }

    static long score(Run r) { return (long) Math.max(0, r.wave - 1) * 1000 + r.kills * 25L; }

    static void win(Run r, MinecraftServer server) {
        r.phase = WON;
        r.end = 200;
        levelsWon++;
        for (UUID id : r.players) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) continue;
            if (r.level > beaten(p)) data(p).putInt("beaten", r.level);
            reward(p, r, r.level, false);
            if (r.level == DefenseLevels.LEVELS) p.sendSystemMessage(msg("All 20 levels beaten - Infinite mode is open!", ChatFormatting.LIGHT_PURPLE));
        }
        tell(r, server, "Level " + r.level + " defended! Rewards are waiting for when you go back.", ChatFormatting.GOLD);
    }

    /** XP now; Money now; items (Kingdom Hearts materials, Senzu Beans) to take back with you. */
    static void reward(ServerPlayer p, Run r, int level, boolean wave) {
        int L = Math.max(1, level == 0 ? 3 + r.wave / 2 : level);
        float xp = wave ? 15F * L : 40F * L;
        for (var st : com.xenowarriors.stats.Stat.values()) com.xenowarriors.stats.Stats.addXp(p, st, xp);
        com.xenowarriors.economy.Money.add(p, wave ? 40L * L : 250L * L, true);
        List<ItemStack> items = r.won.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
        if (com.xenowarriors.compat.kk.Kk.loaded()) {
            int n = wave ? 1 : 2 + L / 3;
            for (int i = 0; i < n; i++) {
                int tier = Math.min(6, 1 + L / 5 + (p.getRandom().nextFloat() < 0.15F ? 1 : 0));
                var it = com.xenowarriors.compat.kk.KhMaterials.pickPublic(tier, p.getRandom());
                if (it != null) items.add(new ItemStack(it));
            }
        }
        if (net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) {
            var senzu = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("dragonminez", "senzu_bean"));
            if (senzu != null && senzu != net.minecraft.world.item.Items.AIR) items.add(new ItemStack(senzu, wave ? 1 : 1 + L / 5));
        }
        if (!wave) items.add(new ItemStack(com.xenowarriors.item.ModItems.KARMA_CRYSTAL.get(), 1 + L / 4));
    }

    // ------------------------------------------------------------------ placing

    public static void place(ServerPlayer p, DefenseItems.Kind kind, BlockPos clicked, ItemStack stack, Direction facing) {
        Run r = runOf(p);
        if (r == null || !is(p.level())) { p.displayClientMessage(msg("Defense mode only", ChatFormatting.GRAY), true); return; }
        if (r.phase != BUILD) { p.displayClientMessage(msg("Build between waves", ChatFormatting.GRAY), true); return; }
        int gx = clicked.getX() - r.center.getX(), gz = clicked.getZ() - r.center.getZ();
        if (clicked.getY() != Y || !r.map.isOpen(gx, gz) || gx * gx + gz * gz <= 9) { p.displayClientMessage(msg("Place it on the floor (not right by the crystal)", ChatFormatting.RED), true); return; }
        BlockPos at = clicked.above();
        ServerLevel l = p.serverLevel();
        if (!l.getBlockState(at).isAir() || !l.getBlockState(at.above()).isAir() || r.traps.containsKey(clicked) || r.walls.containsKey(at)) { p.displayClientMessage(msg("Something's already there", ChatFormatting.RED), true); return; }
        int cost = kind == DefenseItems.Kind.STATUE ? STATUE_MANA : kind.mana;
        if (r.mana < cost && !p.isCreative()) { p.displayClientMessage(msg("Not enough Mana (" + cost + " - you have " + r.mana + ")", ChatFormatting.RED), true); return; }
        switch (kind) {
            case STATUE -> { if (!statue(p, r, stack.getOrCreateTag().getString("char"), at)) return; stack.shrink(1); }
            case BARRICADE -> {
                Direction side = facing.getClockWise();
                int made = 0;
                for (int k = -1; k <= 1; k++) {
                    BlockPos b = at.relative(side, k);
                    int bx = b.getX() - r.center.getX(), bz = b.getZ() - r.center.getZ();
                    if (!r.map.isOpen(bx, bz) || !l.getBlockState(b).isAir() || !l.getBlockState(b.above()).isAir() || bx * bx + bz * bz <= 9) continue;
                    l.setBlock(b, Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
                    l.setBlock(b.above(), Blocks.SPRUCE_FENCE.defaultBlockState(), 3);
                    r.walls.put(b, wallHp(r));
                    made++;
                }
                if (made == 0) { p.displayClientMessage(msg("No room for a barricade there", ChatFormatting.RED), true); return; }
                stack.shrink(1);
            }
            case SPIKE, FIRE, FROST -> {
                // (easy to see where they are: a spiked iron plate, a glowing ember floor, an ice floor - and their sparks, see trapFx)
                l.setBlock(clicked, (kind == DefenseItems.Kind.SPIKE ? Blocks.CHISELED_DEEPSLATE : kind == DefenseItems.Kind.FIRE ? Blocks.SHROOMLIGHT : Blocks.BLUE_ICE).defaultBlockState(), 3);
                if (kind == DefenseItems.Kind.SPIKE) l.setBlock(at, Blocks.IRON_TRAPDOOR.defaultBlockState(), 3);
                r.traps.put(clicked, kind);
                stack.shrink(1);
            }
            default -> { return; }
        }
        if (!p.isCreative()) r.mana -= cost;
        l.playSound(null, at, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1F, 1F);
    }

    static float wallHp(Run r) { return 60F + 30F * Math.max(1, r.level == 0 ? 5 + r.wave : r.level); }

    static boolean statue(ServerPlayer p, Run r, String key, BlockPos at) {
        int mine = 0;
        for (Statue s : r.statues) if (s.owner.equals(p.getUUID())) mine++;
        if (mine >= statueCap(r)) { p.displayClientMessage(msg("You can have " + statueCap(r) + " statues here", ChatFormatting.RED), true); return false; }
        CharacterType t = PlayerCharacter.typeOfKey(key);
        if (t == null || t == CharacterType.NONE) return false;
        ServerLevel l = p.serverLevel();
        PartyBotEntity b = com.xenowarriors.bot.BotEntities.BOT.get().create(l);
        if (b == null) return false;
        b.setCharacter(t);
        String name = t.getDisplayName().getString();
        if (t == CharacterType.YOU) {
            var s = com.xenowarriors.bot.PartyBots.ownSlot(p, key);
            if (s == null) return false;
            b.setRivalLook(PlayerCharacter.slotOfKey(key), s.save());
            name = s.name == null || s.name.isEmpty() ? "You" : s.name;
        }
        b.applyLevel(com.xenowarriors.bot.PartyBots.levelFor(p, key));
        var sp = b.getAttribute(Attributes.MOVEMENT_SPEED); if (sp != null) sp.setBaseValue(0);
        var kb = b.getAttribute(Attributes.KNOCKBACK_RESISTANCE); if (kb != null) kb.setBaseValue(1);
        b.setStatue(true);
        b.setInvulnerable(true);
        b.setNoAi(true);                                                              // (stands still on its pedestal: no hovering, hopping or wandering - the shots and skills are ours)
        b.setNoGravity(true);
        b.setPersistenceRequired();
        b.addTag(STATUE_TAG);
        b.setCustomName(Component.literal("Statue of " + name).withStyle(ChatFormatting.GRAY));
        b.moveTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, p.getYRot() + 180F, 0F);
        l.setBlock(at, Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), 3);              // (its pedestal)
        l.addFreshEntity(b);
        int[] stats = p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.levelsOf(key).clone()).orElse(new int[3]);
        r.statues.add(new Statue(b.getUUID(), p.getUUID(), at.above(), key, stats));
        statuesPlaced++;
        l.sendParticles(ParticleTypes.CLOUD, b.getX(), b.getY() + 1, b.getZ(), 20, 0.4, 0.8, 0.4, 0.02);
        return true;
    }

    // ------------------------------------------------------------------ the tick

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || RUNS.isEmpty()) return;
        MinecraftServer server = e.getServer();
        ServerLevel l = server.getLevel(LEVEL);
        if (l == null) return;
        for (Run r : new ArrayList<>(RUNS.values())) {
            // anyone who's gone (logged out, left the dimension some other way)
            for (UUID id : new ArrayList<>(r.players)) {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p == null || !is(p.level())) { if (p != null) leave(p, null); else { r.players.remove(id); BY_PLAYER.remove(id); } }
            }
            if (r.players.isEmpty()) { close(r, server); continue; }
            tickRun(l, r, server);
        }
    }

    static void tickRun(ServerLevel l, Run r, MinecraftServer server) {
        long now = l.getGameTime();
        for (UUID id : r.players) {                                                     // (nobody goes into the void: a fall puts you back by the crystal)
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && is(p.level()) && p.getY() < Y - 4) {
                p.teleportTo(r.center.getX() + 0.5, Y + 1, r.center.getZ() + 3.5);
                p.setDeltaMovement(Vec3.ZERO); p.fallDistance = 0; p.hurtMarked = true;
                p.displayClientMessage(msg("Back to the crystal", ChatFormatting.GRAY), true);
            }
        }
        DefenseCrystalEntity c = crystal(r);
        if (r.end >= 0) {
            if (--r.end <= 0) for (UUID id : new ArrayList<>(r.players)) { ServerPlayer p = server.getPlayerList().getPlayer(id); if (p != null) leave(p, null); }
            bars(r, c);
            return;
        }
        // (only just made, or its chunk isn't loaded this moment - a low render distance: it isn't gone)
        if (c == null && (!l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(r.center)) || ++r.lostSight < 60)) { bars(r, null); return; }
        if (c == null || !c.isAlive()) { lose(r, server); return; }
        r.lostSight = 0;
        if (r.phase == BUILD) {
            if (--r.timer <= 0) startWave(r, server);
            if (now % 6 == 0) arrows(l, r, now);
        } else if (r.phase == WAVE) {
            if (r.toSpawn > 0 || r.bossDue) {
                if (--r.spawnCd <= 0 && r.enemies.size() < MAX_ALIVE) { spawnOne(l, r); r.spawnCd = Math.max(8, 30 - r.wave * 2); }
            }
            if (now % 10 == 0) enemies(l, r, c);
            if (r.toSpawn <= 0 && !r.bossDue && r.enemies.isEmpty()) {
                for (UUID id : r.players) { ServerPlayer p = server.getPlayerList().getPlayer(id); if (p != null && r.level == 0) reward(p, r, 0, true); }
                if (r.level > 0 && r.wave >= DefenseLevels.waves(r.level)) win(r, server);
                else { tell(r, server, "Wave " + r.wave + " cleared!", ChatFormatting.GREEN); r.wave++; beginBuild(r, server); }
            }
            if (r.wave <= 1 && now % 6 == 0 && r.enemies.size() < 3) arrows(l, r, now);
        }
        holdStatues(l, r);
        if (now % 5 == 0) statues(l, r, now);
        if (now % 20 == 0 && r.phase == WAVE) traps(l, r);
        if (now % 10 == 0) trapFx(l, r);
        bars(r, c);
    }

    static void bars(Run r, DefenseCrystalEntity c) {
        if (r.barCrystal == null) return;
        float hp = c == null ? 0 : c.getHealth();
        r.barCrystal.setName(Component.literal("Crystal  " + Math.round(hp) + " / " + Math.round(r.crystalMax)).withStyle(ChatFormatting.LIGHT_PURPLE));
        r.barCrystal.setProgress(Math.max(0F, Math.min(1F, hp / Math.max(1F, r.crystalMax))));
        String what = r.phase == BUILD ? "Build " + (r.timer / 20) + "s" : r.phase == WAVE ? "Enemies " + (r.toSpawn + r.enemies.size()) : r.phase == WON ? "Defended!" : "Lost";
        r.barInfo.setName(Component.literal((r.level == 0 ? "Infinite" : "Level " + r.level) + "  -  Wave " + r.wave + (r.level > 0 ? "/" + DefenseLevels.waves(r.level) : "")
                + "  -  " + what + "  -  Mana " + r.mana + (r.level == 0 ? "  -  Score " + score(r) : "")).withStyle(ChatFormatting.YELLOW));
        r.barInfo.setProgress(r.phase == BUILD ? Math.max(0F, Math.min(1F, r.timer / (DefenseLevels.buildSeconds(r.wave) * 20F))) : 1F);
        r.barInfo.setColor(r.phase == BUILD ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.RED);
    }

    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1F, 0.15F, 0.1F), 1.6F);

    /** The routes: arrows of light running down each lane in use, from its gate to the crystal; the gates swirl. */
    static void arrows(ServerLevel l, Run r, long now) {
        for (int i = 0; i < r.gates; i++) {
            List<DefenseMaps.P> lane = r.map.lanes.get(i);
            DefenseMaps.P g = lane.get(0);
            l.sendParticles(ParticleTypes.PORTAL, r.center.getX() + g.x() + 0.5, Y + 2, r.center.getZ() + g.z() + 0.5, 12, 0.8, 1, 0.8, 0.4);
            double total = 0;
            for (int k = 0; k + 1 < lane.size(); k++) total += len(lane.get(k), lane.get(k + 1));
            double phase = (now % 40) / 40.0 * 3.0;
            for (double d = phase; d < total - 4; d += 3.0) {
                double[] at = along(lane, d), next = along(lane, d + 0.6);
                double x = r.center.getX() + 0.5 + at[0], z = r.center.getZ() + 0.5 + at[1];
                l.sendParticles(RED, x, Y + 1.3, z, 1, 0, 0, 0, 0);
                // the arrowhead: two points behind, either side
                double dx = next[0] - at[0], dz = next[1] - at[1], n = Math.max(1e-4, Math.sqrt(dx * dx + dz * dz));
                dx /= n; dz /= n;
                l.sendParticles(RED, x - dx * 0.5 + dz * 0.4, Y + 1.3, z - dz * 0.5 - dx * 0.4, 1, 0, 0, 0, 0);
                l.sendParticles(RED, x - dx * 0.5 - dz * 0.4, Y + 1.3, z - dz * 0.5 + dx * 0.4, 1, 0, 0, 0, 0);
            }
        }
    }

    static double len(DefenseMaps.P a, DefenseMaps.P b) { return Math.hypot(b.x() - a.x(), b.z() - a.z()); }

    static double[] along(List<DefenseMaps.P> lane, double d) {
        for (int k = 0; k + 1 < lane.size(); k++) {
            double s = len(lane.get(k), lane.get(k + 1));
            if (d <= s || k + 2 == lane.size()) {
                double t = s == 0 ? 0 : Math.min(1, d / s);
                return new double[]{lane.get(k).x() + (lane.get(k + 1).x() - lane.get(k).x()) * t, lane.get(k).z() + (lane.get(k + 1).z() - lane.get(k).z()) * t};
            }
            d -= s;
        }
        DefenseMaps.P last = lane.get(lane.size() - 1);
        return new double[]{last.x(), last.z()};
    }

    static void spawnOne(ServerLevel l, Run r) {
        boolean boss = r.bossDue && r.toSpawn <= 0;
        String id = boss ? DefenseLevels.boss(r.level, l.random) : DefenseLevels.pick(r.level, r.wave, l.random);
        var type = DefenseLevels.type(id);
        Entity e = type == null ? null : type.create(l);
        if (!(e instanceof Mob m)) { if (e != null) e.discard(); if (boss) r.bossDue = false; else r.toSpawn--; return; }
        int gi = r.gateTurn++ % r.gates;
        DefenseMaps.P g = r.map.gate(gi);
        m.getPersistentData().putInt("xw_def_gate", gi);
        double x = r.center.getX() + g.x() + 0.5 + (l.random.nextDouble() - 0.5) * 3, z = r.center.getZ() + g.z() + 0.5 + (l.random.nextDouble() - 0.5) * 3;
        m.moveTo(x, Y + 1, z, l.random.nextFloat() * 360F, 0F);
        m.getPersistentData().putInt("xw_lvl", DefenseLevels.enemyLevel(r.level, r.wave) + (boss ? 10 : 0));
        m.addTag(ENEMY_TAG);
        m.setPersistenceRequired();
        try { m.finalizeSpawn(l, l.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.EVENT, null, null); } catch (Throwable ignored) {}
        if (boss) m.setCustomName(Component.literal("Defense Boss: ").append(m.getName()).withStyle(ChatFormatting.DARK_RED));
        l.addFreshEntity(m);
        r.enemies.add(m.getUUID());
        enemiesSpawned++;
        if (boss) r.bossDue = false; else r.toSpawn--;
        l.sendParticles(ParticleTypes.REVERSE_PORTAL, x, Y + 1.5, z, 20, 0.5, 1, 0.5, 0.05);
    }

    /** Every half second: the dead counted, the lost (fallen off) gone, and each one on its way to the crystal. */
    static void enemies(ServerLevel l, Run r, DefenseCrystalEntity c) {
        Iterator<UUID> it = r.enemies.iterator();
        while (it.hasNext()) {
            Entity e = l.getEntity(it.next());
            if (!(e instanceof Mob m) || !m.isAlive()) {
                it.remove();
                if (e == null || !e.isAlive()) { r.kills++; r.mana += 4; }
                continue;
            }
            if (m.getY() < Y - 3 || m.distanceToSqr(Vec3.atCenterOf(r.center)) > (DefenseMaps.R + 8) * (DefenseMaps.R + 8)) {   // (off the edge: back out of its gate)
                DefenseMaps.P g = r.map.gate(Math.min(r.gates - 1, Math.max(0, m.getPersistentData().getInt("xw_def_gate"))));
                m.teleportTo(r.center.getX() + g.x() + 0.5, Y + 1, r.center.getZ() + g.z() + 0.5);
                m.setDeltaMovement(Vec3.ZERO); m.fallDistance = 0;
                l.sendParticles(ParticleTypes.REVERSE_PORTAL, m.getX(), Y + 1.5, m.getZ(), 16, 0.4, 0.8, 0.4, 0.05);
                continue;
            }
            // a barricade in reach: it hacks at it
            BlockPos wall = null;
            for (BlockPos w : r.walls.keySet()) if (w.distToCenterSqr(m.position()) <= 2.6 * 2.6) { wall = w; break; }
            if (wall != null) {
                float dmg = (float) Math.max(2, m.getAttributeValue(Attributes.ATTACK_DAMAGE)) * 0.5F * (m.getPersistentData().getInt("xw_lvl") / 10F + 1F);
                float hp = r.walls.get(wall) - dmg;
                barricadeHits++;
                m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), wall.getX() + 0.5, wall.getY() + 1, wall.getZ() + 0.5, 8, 0.3, 0.5, 0.3, 0.1);
                if (hp <= 0) {
                    r.walls.remove(wall);
                    l.destroyBlock(wall.above(), false);
                    l.destroyBlock(wall, false);
                } else r.walls.put(wall, hp);
                continue;
            }
            // someone close by gets it; otherwise, the crystal
            LivingEntity t = m.getTarget();
            boolean nearPlayer = t instanceof Player pl && pl.isAlive() && !pl.isCreative() && pl.distanceToSqr(m) < 7 * 7;
            if (!nearPlayer) {
                Player close = null;
                for (UUID id : r.players) { Player p = l.getPlayerByUUID(id); if (p != null && p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceToSqr(m) < 5 * 5) close = p; }
                m.setTarget(close != null ? close : c);
                if (close == null) m.getNavigation().moveTo(c, 1.1);
            }
        }
    }

    /** Every half second: each trap shows where it is (sparks, embers, frost) and each barricade a glint, build time or not. */
    static void trapFx(ServerLevel l, Run r) {
        for (var en : r.traps.entrySet()) {
            BlockPos b = en.getKey();
            var fx = switch (en.getValue()) { case SPIKE -> ParticleTypes.CRIT; case FIRE -> ParticleTypes.FLAME; default -> ParticleTypes.SNOWFLAKE; };
            l.sendParticles(fx, b.getX() + 0.5, b.getY() + 1.15, b.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.01);
        }
        for (BlockPos w : r.walls.keySet()) l.sendParticles(ParticleTypes.WAX_ON, w.getX() + 0.5, w.getY() + 2.1, w.getZ() + 0.5, 1, 0.25, 0.1, 0.25, 0);
    }

    static void traps(ServerLevel l, Run r) {
        int L = Math.max(1, r.level == 0 ? 5 + r.wave : r.level);
        for (var en : r.traps.entrySet()) {
            BlockPos b = en.getKey();
            AABB box = new AABB(b.above()).inflate(en.getValue() == DefenseItems.Kind.FROST ? 2.5 : en.getValue() == DefenseItems.Kind.FIRE ? 1.5 : 0.8, 1, en.getValue() == DefenseItems.Kind.FROST ? 2.5 : en.getValue() == DefenseItems.Kind.FIRE ? 1.5 : 0.8);
            for (Mob m : l.getEntitiesOfClass(Mob.class, box, m -> m.getTags().contains(ENEMY_TAG) && m.isAlive())) {
                trapsHit++;
                switch (en.getValue()) {
                    case SPIKE -> { m.invulnerableTime = 0; m.hurt(l.damageSources().cactus(), 6F * (1F + L * 0.25F)); l.sendParticles(ParticleTypes.CRIT, m.getX(), m.getY() + 0.3, m.getZ(), 6, 0.3, 0.1, 0.3, 0.1); }
                    case FIRE -> { m.setSecondsOnFire(4); m.invulnerableTime = 0; m.hurt(l.damageSources().inFire(), 3F * (1F + L * 0.2F)); l.sendParticles(ParticleTypes.FLAME, m.getX(), m.getY() + 0.3, m.getZ(), 8, 0.3, 0.2, 0.3, 0.02); }
                    case FROST -> { m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3)); m.setTicksFrozen(Math.max(m.getTicksFrozen(), 100)); l.sendParticles(ParticleTypes.SNOWFLAKE, m.getX(), m.getY() + 1, m.getZ(), 8, 0.3, 0.5, 0.3, 0.02); }
                    default -> {}
                }
            }
        }
    }

    /** Every tick: each statue exactly on its pedestal, still. */
    static void holdStatues(ServerLevel l, Run r) {
        for (Statue s : r.statues) {
            if (!(l.getEntity(s.id) instanceof PartyBotEntity b)) continue;
            Vec3 at = Vec3.atBottomCenterOf(s.at);
            if (b.position().distanceToSqr(at) > 1e-4) b.teleportTo(at.x, at.y, at.z);
            b.setDeltaMovement(Vec3.ZERO);
        }
    }

    /** The statues: held on their pedestals, and fighting - a blast at the nearest enemy, now and then a skill. */
    static void statues(ServerLevel l, Run r, long now) {
        for (Statue s : r.statues) {
            if (!(l.getEntity(s.id) instanceof PartyBotEntity b) || !b.isAlive()) continue;
            Vec3 at = Vec3.atBottomCenterOf(s.at);
            if (b.position().distanceToSqr(at) > 0.04) b.teleportTo(at.x, at.y, at.z);
            b.setDeltaMovement(0, Math.min(0, b.getDeltaMovement().y), 0);
            b.getNavigation().stop();
            if (r.phase != WAVE || now < s.next) continue;
            Mob t = null;
            double best = 22 * 22;
            for (UUID id : r.enemies) {
                if (l.getEntity(id) instanceof Mob m && m.isAlive()) {
                    double d = m.distanceToSqr(b);
                    if (d < best && b.hasLineOfSight(m)) { best = d; t = m; }
                }
            }
            if (t == null) { b.setTarget(null); continue; }
            b.setTarget(t);
            float face = (float) (Math.toDegrees(Math.atan2(t.getZ() - b.getZ(), t.getX() - b.getX())) - 90.0);   // (no AI to turn it: turned here)
            b.setYRot(face); b.setYHeadRot(face); b.yBodyRot = face;
            float dmg = 4F * (1F + com.xenowarriors.stats.Stat.ATTACK.bonus(s.stats.length > 1 ? s.stats[1] : 0));
            if (l.random.nextFloat() < 0.3F && com.xenowarriors.bot.PartyBots.statueSkill(b, t, s.stats)) { skillsUsed++; s.next = now + 60; continue; }
            // a blast of their colour, straight at it
            Vec3 from = b.getEyePosition(), to = t.getBoundingBox().getCenter();
            int col = b.character().getColor();
            DustParticleOptions dust = new DustParticleOptions(new Vector3f(((col >> 16) & 255) / 255F, ((col >> 8) & 255) / 255F, (col & 255) / 255F), 1.2F);
            Vec3 step = to.subtract(from);
            int n = (int) Math.max(4, step.length() * 2);
            for (int k = 0; k <= n; k++) { Vec3 q = from.add(step.scale(k / (double) n)); l.sendParticles(dust, q.x, q.y, q.z, 1, 0, 0, 0, 0); }
            l.sendParticles(ParticleTypes.FLASH, to.x, to.y, to.z, 1, 0, 0, 0, 0);
            t.invulnerableTime = 0;
            t.hurt(l.damageSources().mobAttack(b), dmg);
            b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            l.playSound(null, b.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.5F, 1.6F);
            shots++;
            s.next = now + 30;
        }
    }

    // ------------------------------------------------------------------ dying / logging in and out

    /** Going down in Defense: back by the crystal, shaken, instead of dying (and dropping your things). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.isCanceled()) return;
        Run r = runOf(p);
        if (r == null || !is(p.level())) return;
        e.setCanceled(true);
        p.setHealth(p.getMaxHealth() * 0.5F);
        p.teleportTo(r.center.getX() + 0.5, Y + 1, r.center.getZ() + 3.5);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
        p.displayClientMessage(msg("Knocked back to the crystal!", ChatFormatting.RED), true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && in(p)) leave(p, null);
    }

    /** Back in after a crash or logging out inside: out of the Defense dimension, your things back. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        restore(p);
        if (!in(p)) com.xenowarriors.bot.PartyBots.unstash(p, "xw_def_bot", null);
        if (is(p.level()) && !in(p)) {
            var s = p.server.overworld().getSharedSpawnPos();
            p.teleportTo(p.server.overworld(), s.getX() + 0.5, s.getY() + 1, s.getZ() + 0.5, 0F, 0F);
        }
    }

    /** After a crash: what was left standing in an arena (an old crystal, statues, enemies) doesn't come back with it. */
    @SubscribeEvent
    public static void onJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !e.loadedFromDisk() || !is(e.getLevel())) return;
        Entity en = e.getEntity();
        if (!(en instanceof DefenseCrystalEntity) && !en.getTags().contains(ENEMY_TAG) && !en.getTags().contains(STATUE_TAG)) return;
        for (Run r : RUNS.values()) {                                                  // (one of a defense going on now, its chunk back: that stays)
            if (en.getUUID().equals(r.crystal) || r.enemies.contains(en.getUUID())) return;
            for (Statue s : r.statues) if (s.id.equals(en.getUUID())) return;
        }
        e.setCanceled(true);
    }

    /** The arena stays as it is: no breaking or placing blocks there (but for creative), and explosions break nothing. */
    @SubscribeEvent
    public static void onBreak(net.minecraftforge.event.level.BlockEvent.BreakEvent e) {
        if (e.getLevel() instanceof Level l && is(l) && !e.getPlayer().isCreative()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlace(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent e) {
        if (e.getLevel() instanceof Level l && is(l) && !(e.getEntity() instanceof Player pl && pl.isCreative())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplode(net.minecraftforge.event.level.ExplosionEvent.Detonate e) {
        if (is(e.getLevel())) e.getAffectedBlocks().clear();
    }

    // ------------------------------------------------------------------ tests

    public static BlockPos testCenter(ServerPlayer p) { Run r = runOf(p); return r == null ? null : r.center; }
    public static int testPhase(ServerPlayer p) { Run r = runOf(p); return r == null ? -1 : r.phase; }
    public static int testWave(ServerPlayer p) { Run r = runOf(p); return r == null ? 0 : r.wave; }
    public static int testEnemies(ServerPlayer p) { Run r = runOf(p); return r == null ? 0 : r.enemies.size() + r.toSpawn; }
    public static int testStatues(ServerPlayer p) { Run r = runOf(p); return r == null ? 0 : r.statues.size(); }
    public static void testMana(ServerPlayer p, int m) { Run r = runOf(p); if (r != null) r.mana = m; }
    public static String testMap(ServerPlayer p) { Run r = runOf(p); return r == null ? "" : r.map.name; }
    public static void testKillAll(ServerPlayer p) {
        Run r = runOf(p);
        if (r == null) return;
        r.toSpawn = 0; r.bossDue = false;
        for (UUID id : r.enemies) { Entity e = p.serverLevel().getEntity(id); if (e != null) e.kill(); }
    }
    /** (Tests) every character has a token, or can be reached by changing one. */
    public static boolean testTokens(ServerPlayer p) {
        Run r = runOf(p);
        if (r == null) return false;
        int held = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(DefenseItems.TOKEN.get())) held++;
        List<ItemStack> all = tokens(p, r);
        if (held == all.size()) return true;
        Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (!p.getInventory().getItem(i).is(DefenseItems.TOKEN.get())) continue;
            for (int n = 0; n < all.size(); n++) {
                seen.add(p.getInventory().getItem(i).getTag().getString("char"));
                p.getInventory().setItem(i, nextToken(p, p.getInventory().getItem(i)));
            }
        }
        XenoWarriors.LOGGER.info("XW defense tokens: {} held, {} characters, {} reached", held, all.size(), seen.size());
        return seen.size() == all.size();
    }
    public static void testBeaten(ServerPlayer p, int n) { data(p).putInt("beaten", n); }
    public static int testBuilt(ServerPlayer p) { Run r = runOf(p); return r == null ? 0 : r.traps.size() + r.walls.size(); }
    public static int testMana(ServerPlayer p) { Run r = runOf(p); return r == null ? 0 : r.mana; }
    public static float testCrystal(ServerPlayer p) { Run r = runOf(p); DefenseCrystalEntity c = r == null ? null : crystal(r); return c == null ? -1 : c.getHealth(); }
}
