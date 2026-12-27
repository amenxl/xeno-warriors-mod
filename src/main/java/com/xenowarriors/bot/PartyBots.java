package com.xenowarriors.bot;

import com.mojang.authlib.GameProfile;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.party.Parties;
import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.SkillPool;
import com.xenowarriors.stats.Stat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Bot teammates: adding them (the pick screen), their skills (used through a stand-in player so every character skill
 * works for them), leveling the owner's saved stats for that character, mining mode, going down and being revived,
 * sparring with your bot, carrying (both ways), saving them while you're offline, and keeping parties at 4.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PartyBots {
    public static final int BLEED_OUT = 30 * 20, REJOIN_COOLDOWN = 5 * 60 * 20, MAX_BOTS = 3;
    public static final long SPAR_XP_COOLDOWN = 30L * 60 * 20;                  // the spar XP boost: once every 30 minutes

    /** The spar XP boost is ready for this player (none in the last 30 minutes). */
    public static boolean sparBoostReady(ServerPlayer p) {
        long now = p.level().getGameTime(), last = p.getPersistentData().getLong(SPAR_LAST);
        return last == 0 || now < last || now - last >= SPAR_XP_COOLDOWN;
    }
    private static final String RECORDS = "xw_bots", REJOIN = "xw_bot_rejoin_", SPAR_LAST = "xw_spar_xp_last";
    private static final Map<UUID, UUID> FAKE_TO_BOT = new HashMap<>();
    private static final Map<UUID, FakePlayer> FAKES = new HashMap<>();

    private PartyBots() {}

    // ---------------------------------------------------------------- who's on the team

    /** Live bots by owner (kept by the bots themselves as they enter and leave the world). */
    static final Map<UUID, Set<PartyBotEntity>> LIVE = new HashMap<>();

    public static List<PartyBotEntity> bots(ServerPlayer owner) {
        Set<PartyBotEntity> set = LIVE.get(owner.getUUID());
        if (set == null) return List.of();
        List<PartyBotEntity> out = new ArrayList<>();
        for (PartyBotEntity b : set) if (b.isAlive() && !b.isRemoved()) out.add(b);
        return out;
    }

    static void track(PartyBotEntity b, boolean add) {
        if (b.level().isClientSide || b.ownerId() == null) return;
        if (add) LIVE.computeIfAbsent(b.ownerId(), k -> new LinkedHashSet<>()).add(b);
        else { Set<PartyBotEntity> s = LIVE.get(b.ownerId()); if (s != null) { s.remove(b); if (s.isEmpty()) LIVE.remove(b.ownerId()); } }
    }

    /** Party HUD rows for this player's bots. */
    public static List<com.xenowarriors.network.PartySyncPacket.Member> syncMembers(ServerPlayer owner) {
        List<com.xenowarriors.network.PartySyncPacket.Member> out = new ArrayList<>();
        for (PartyBotEntity b : bots(owner))
            out.add(new com.xenowarriors.network.PartySyncPacket.Member(b.getUUID(), (b.ownCharacter() && b.you() != null ? b.you().name : b.shownName()) + " (" + owner.getName().getString() + ")",
                    b.getHealth(), b.getMaxHealth(), b.karma, 100F, b.character().ordinal(), b.downed(), false,
                    b.getX(), b.getY(), b.getZ(), b.level().dimension().location().toString(), true, b.botLevel(), 0F, com.xenowarriors.compat.kk.KkBotLevels.level(owner, b.charKey())));
        return out;
    }

    private static final Set<UUID> SOLO_SYNCED = new HashSet<>();
    static final List<Map.Entry<UUID, CompoundTag>> LEFT_BEHIND = new ArrayList<>();
    /** Bots whose chunk left the world (their records are in LEFT_BEHIND): discarded next server tick. */
    static final List<PartyBotEntity> STRANDED = new ArrayList<>();

    /** (UI tests) a "XW-TEST bots5 ..." line. */
    public static void testLog(PartyBotEntity b, String s) {
        if (System.getenv("XW_UITEST") != null) XenoWarriors.LOGGER.info("XW-TEST bots5 {} {}", b == null ? "-" : b.charKey(), s);
    }

    /** (Tests) how many bot records wait for this owner. */
    public static int waitingFor(UUID owner) { int n = 0; for (var e : LEFT_BEHIND) if (e.getKey().equals(owner)) n++; return n; }

    // ---------------------------------------------------------------- surviving a crash

    /**
     * The owner's live bots, written into their saved player data: right before the player is written to disk (see
     * mixin.PlayerSaveSnapshotMixin - every autosave, /save-all, logout) and every second as a fallback. A bot is never
     * saved with the world (shouldBeSaved), so without this a crash or a killed server lost everything bots carried.
     * The snapshot sits in the same file as the character inventories it was checked out of, so the two are always
     * from the same moment: a restart brings the bots back exactly as that save had them, never twice (it's taken off
     * at login, as the logout records are).
     */
    private static final String LIVE_SNAPSHOT = "xw_bots_live";
    /** Owners whose bots this server run has brought back at login (until they log out): only they get a snapshot. */
    private static final Set<UUID> READY = new HashSet<>();
    private static boolean hookSeen;

    /** Called (by the mixin) right before any player is written out. Never throws: saving must not fail because of bots. */
    public static void beforePlayerSave(ServerPlayer p) {
        try {
            if (p.getServer() == null || !p.getServer().isSameThread()) return;
            if (!hookSeen && READY.contains(p.getUUID())) { hookSeen = true; XenoWarriors.LOGGER.info("XW bots: live bots are written into the owner's save before each player save"); }
            snapshot(p);
        } catch (Throwable t) {
            XenoWarriors.LOGGER.warn("Couldn't write bot teammates into {}'s save", p.getGameProfile().getName(), t);
        }
    }

    /** The owner's bots as records in their persisted data (a downed one marked: it goes home, as at a logout). */
    static void snapshot(ServerPlayer p) {
        if (p instanceof FakePlayer || !READY.contains(p.getUUID())) return;
        ListTag list = new ListTag();
        for (PartyBotEntity b : bots(p)) {
            CompoundTag r;
            if (b.journey()) {                                                   // (a Journey teammate: only its finds, which come to you)
                r = new CompoundTag();
                r.putString("char", b.charKey());
                r.putBoolean("journey", true);
                r.put("inv", b.inventory.createTag());
            } else {
                r = b.record();
                if (b.downed()) r.putBoolean("down", true);
            }
            list.add(r);
        }
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (list.isEmpty()) persisted.remove(LIVE_SNAPSHOT); else persisted.put(LIVE_SNAPSHOT, list);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    /** A record from the logout list or a crash snapshot, back at login. */
    private static void restore(ServerPlayer p, CompoundTag rec) {
        if (rec.getBoolean("journey")) {                                         // (its finds come to you, as at a logout)
            ListTag inv = rec.getList("inv", 10);
            for (int i = 0; i < inv.size(); i++) { ItemStack it = ItemStack.of(inv.getCompound(i)); if (!it.isEmpty() && !p.getInventory().add(it)) p.drop(it, false); }
            return;
        }
        if (rec.getBoolean("down")) { homeFromRecord(p, rec); return; }          // (down when the server went: it went home, as at a logout)
        String key = rec.getString("char");
        CharacterType ct = com.xenowarriors.character.PlayerCharacter.typeOfKey(key);
        if (ct == CharacterType.NONE || ct == CharacterType.YOU && !ownExists(p, key)) { homeFromRecord(p, rec); return; }   // (one of your own you've since deleted: its things come home)
        if (!canFollowTo(ct, p.level()) || com.xenowarriors.journey.Journey.inLobbyOrRun(p) || bots(p).stream().anyMatch(b -> b.charKey().equals(key))) {
            LEFT_BEHIND.add(Map.entry(p.getUUID(), rec));                         // (waits outside the Hekublade / until the Journey's over - see onServerTick)
            return;
        }
        spawn(p, ct, rec);
    }

    /** (Tests) forget what this server run knows about the player (as a restart would). */
    public static void resetForCrashTest(ServerPlayer p) { READY.remove(p.getUUID()); }

    /** (Tests) the bot records in this player's crash snapshot right now. */
    public static int snapshotSize(ServerPlayer p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getList(LIVE_SNAPSHOT, 10).size(); }

    /** Players with bots but no party still get the party cards (them + their bots). */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!STRANDED.isEmpty()) {                                                // (their records are on the waiting list: the old copies go)
            for (PartyBotEntity b : new ArrayList<>(STRANDED)) if (!b.isRemoved()) { forgetFake(b.getUUID()); b.discard(); }
            STRANDED.clear();
        }
        if (!LEFT_BEHIND.isEmpty()) {
            List<Map.Entry<UUID, CompoundTag>> list = new ArrayList<>(LEFT_BEHIND);
            LEFT_BEHIND.clear();
            for (var e : list) {
                ServerPlayer o = event.getServer().getPlayerList().getPlayer(e.getKey());
                if (o == null) { LEFT_BEHIND.add(e); continue; }                    // (owner offline: kept for when they're back)
                String key = e.getValue().getString("char");
                CharacterType ct = com.xenowarriors.character.PlayerCharacter.typeOfKey(key);
                if (ct == CharacterType.YOU && !ownExists(o, key)) { homeFromRecord(o, e.getValue()); continue; }
                if (!canFollowTo(ct, o.level())) { LEFT_BEHIND.add(e); continue; }          // (waits outside the Hekublade)
                if (!o.isAlive() || com.xenowarriors.journey.Journey.inLobbyOrRun(o) || placeNear(o, ct.skylander() || ct == CharacterType.ULTIMA || ct == CharacterType.MIKIKO) == null) { LEFT_BEHIND.add(e); continue; }   // (dead, on a Journey, or high in the air over nothing: once there's ground)
                if (bots(o).stream().noneMatch(b -> b.charKey().equals(key))) spawn(o, ct, e.getValue());
                else homeFromRecord(o, e.getValue());                               // (that character came back another way meanwhile: its things go home, not into thin air)
            }
        }
        if (event.getServer().getTickCount() % 20 == 7)                          // (the save hook keeps it exact; this is the fallback)
            for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) snapshot(p);
        if (event.getServer().getTickCount() % 10 != 5) return;
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            if (Parties.inParty(p)) { SOLO_SYNCED.remove(p.getUUID()); continue; }
            List<com.xenowarriors.network.PartySyncPacket.Member> list = syncMembers(p);
            if (list.isEmpty()) {
                if (SOLO_SYNCED.remove(p.getUUID())) ModNetwork.sendToPlayer(new com.xenowarriors.network.PartySyncPacket(List.of()), p);
                continue;
            }
            list.add(0, new com.xenowarriors.network.PartySyncPacket.Member(p.getUUID(), p.getName().getString(), p.getHealth(), p.getMaxHealth(),
                    com.xenowarriors.karma.Karma.get(p), p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.karmaMax).orElse(com.xenowarriors.karma.Karma.MAX), ModCapabilities.getType(p).ordinal(), false, true,
                    p.getX(), p.getY(), p.getZ(), p.level().dimension().location().toString(), false,
                    com.xenowarriors.stats.Stats.characterLevel(p), com.xenowarriors.stats.Stats.progress(p), com.xenowarriors.compat.kk.Kk.loaded() ? com.xenowarriors.compat.kk.Kk.level(p) : 0));
            ModNetwork.sendToPlayer(new com.xenowarriors.network.PartySyncPacket(list), p);
            SOLO_SYNCED.add(p.getUUID());
        }
    }

    /** Players + bots in this player's party. */
    public static int partySize(ServerPlayer p) {
        int n = 0;
        for (ServerPlayer m : Parties.members(p)) n += 1 + bots(m).size();
        return n;
    }

    public static PartyBotEntity botOf(Entity e) {
        if (e instanceof PartyBotEntity b) return b;
        if (e instanceof FakePlayer f && FAKE_TO_BOT.containsKey(f.getUUID()) && f.level() instanceof ServerLevel s
                && s.getEntity(FAKE_TO_BOT.get(f.getUUID())) instanceof PartyBotEntity b) return b;
        return null;
    }

    /**
     * Two on the same side who are sparring each other right now: a bot and its owner (a 1-on-1 spar), two bots in a
     * bot-vs-bot spar, or opponents in a 2v2 team spar ({@link BotSpar.Match}). A bot's stand-in player counts as the bot.
     */
    public static boolean sparFoes(Entity a, Entity b) {
        if (a == null || b == null) return false;
        PartyBotEntity ba = botOf(a), bb = botOf(b);
        Entity x = ba != null ? ba : a, y = bb != null ? bb : b;
        if (x == y) return false;
        if (BotSpar.inMatch(x) || BotSpar.inMatch(y)) return BotSpar.teamFoes(x, y);
        if (ba != null && ba.sparring() && (ba.sparringOwner() && y == ba.owner() || ba.sparFoe != null && ba.sparFoe.equals(y.getUUID()))) return true;
        return bb != null && bb.sparring() && (bb.sparringOwner() && x == bb.owner() || bb.sparFoe != null && bb.sparFoe.equals(x.getUUID()));
    }

    /** On the bot's side: its owner, the owner's party, their pets and the other bots. */
    public static boolean friendly(PartyBotEntity bot, Entity e) {
        UUID owner = bot.ownerId();
        if (owner == null || e == null) return false;
        if (e == bot) return true;
        PartyBotEntity other = botOf(e);
        if (other != null) return owner.equals(other.ownerId()) || Parties.sameParty(owner, other.ownerId());
        if (e instanceof Player p) return p.getUUID().equals(owner) || Parties.sameParty(owner, p.getUUID());
        if (e instanceof com.xenowarriors.soul.SoulEntity soul) { UUID so = soul.ownerId(); return so != null && (so.equals(owner) || Parties.sameParty(owner, so)); }   // (a Soul Splitter's soul)
        UUID petOwner = Parties.petOwner(e);
        return petOwner != null && (petOwner.equals(owner) || Parties.sameParty(petOwner, owner));
    }

    // ---------------------------------------------------------------- adding

    /** The pick screen: characters you're not playing and that aren't already with you. */
    public static void openPick(ServerPlayer p) {
        Set<String> taken = new HashSet<>();
        for (ServerPlayer m : Parties.members(p)) { taken.add(ModCapabilities.getType(m).getId()); if (m == p) taken.add(myKey(p)); for (PartyBotEntity b : bots(m)) taken.add(b.charKey()); }
        List<String> cooling = new ArrayList<>();
        long now = p.level().getGameTime();
        for (CharacterType t : CharacterType.PLAYABLE) if (p.getPersistentData().getLong(REJOIN + t.getId()) > now) cooling.add(t.getId());
        for (int i = 0; i < com.xenowarriors.you.YouSlot.SLOTS; i++) { String k = com.xenowarriors.character.PlayerCharacter.key(CharacterType.YOU, i); if (p.getPersistentData().getLong(REJOIN + k) > now) cooling.add(k); }
        for (var e : LEFT_BEHIND) if (e.getKey().equals(p.getUUID())) taken.add(e.getValue().getString("char"));   // (one waiting outside the Hekublade is still on the team)
        for (int i = 0; i < com.xenowarriors.you.YouSlot.SLOTS; i++) { String k = com.xenowarriors.character.PlayerCharacter.key(CharacterType.YOU, i); if (com.xenowarriors.story.BonusSends.away(p, k)) taken.add(k); }   // (off on a bonus mission)
        int waiting = waitingFor(p.getUUID());
        String fusedWith = com.xenowarriors.compat.DmzFusion.fusedChar(p);     // (the bot you're fused with is still on the team)
        if (fusedWith != null) { taken.add(fusedWith); waiting++; }
        int limit = Parties.limit();
        int free = Math.max(0, Math.min(limit - 1 - bots(p).size() - waiting, limit - partySize(p) - waiting));   // (you plus the rest makes a full party: 4 unless /xeno partylimit)
        p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> com.xenowarriors.you.YouSlots.sendDmzLooks(p, d));   // (their pictures)
        ModNetwork.sendToPlayer(new com.xenowarriors.network.OpenBotPickPacket(taken.toArray(new String[0]), cooling.toArray(new String[0]), free, limit, OffDuty.forPick(p), ownForPick(p)), p);
    }

    /** How many more people / bots fit in this player's party right now. */
    public static int room(ServerPlayer p) {
        int free = Parties.limit() - partySize(p) - waitingFor(p.getUUID());
        if (com.xenowarriors.compat.DmzFusion.fusedChar(p) != null) free--;
        return free;
    }

    public static void add(ServerPlayer p, String[] ids) {
        if (!p.isAlive() || com.xenowarriors.vr.Vr.is(p.level())) return;   // (not from the death screen or inside VR)
        if (com.xenowarriors.journey.Journey.inLobbyOrRun(p)) { p.sendSystemMessage(Component.literal("No bot teammates on a Journey - it's just you and your partner.").withStyle(ChatFormatting.RED)); return; }
        int free = Parties.limit() - partySize(p) - waitingFor(p.getUUID());     // (ones waiting outside the Hekublade still take their place)
        Set<String> taken = new HashSet<>();
        for (ServerPlayer m : Parties.members(p)) { taken.add(ModCapabilities.getType(m).getId()); if (m == p) taken.add(myKey(p)); for (PartyBotEntity b : bots(m)) taken.add(b.charKey()); }
        for (var e : LEFT_BEHIND) if (e.getKey().equals(p.getUUID())) taken.add(e.getValue().getString("char"));   // (one waiting outside the Hekublade is still on the team)
        String fusedWith = com.xenowarriors.compat.DmzFusion.fusedChar(p);     // (so is the bot you're fused with: no second copy of it)
        if (fusedWith != null) { taken.add(fusedWith); free--; }
        for (String id : ids) {
            if (id.matches("you\\d+")) {                                         // one of your own characters
                if (free <= 0) { p.sendSystemMessage(Component.literal("Your party is full (" + Parties.limit() + " people and bots).").withStyle(ChatFormatting.RED)); return; }
                if (taken.contains(id) || !ownExists(p, id)) continue;
                var s = ownSlot(p, id);
                if (com.xenowarriors.story.BonusSends.away(p, id)) { p.sendSystemMessage(Component.literal(s.name + " is away: " + com.xenowarriors.story.BonusSends.label(p, id) + ".").withStyle(ChatFormatting.RED)); continue; }
                if (p.getPersistentData().getLong(REJOIN + id) > p.level().getGameTime()) { p.sendSystemMessage(Component.literal(s.name + " is still recovering - try again later.").withStyle(ChatFormatting.RED)); continue; }
                if (!canFollowTo(CharacterType.YOU, p.level())) { p.sendSystemMessage(Component.literal(s.name + " can't come into the Hekublade (only Kaeru can).").withStyle(ChatFormatting.RED)); continue; }
                if (spawnKey(p, id, null) != null) { taken.add(id); free--; }
                continue;
            }
            CharacterType t = CharacterType.byId(id);
            if (free <= 0) { p.sendSystemMessage(Component.literal("Your party is full (" + Parties.limit() + " people and bots).").withStyle(ChatFormatting.RED)); return; }
            if (t == CharacterType.NONE || !Arrays.asList(CharacterType.PLAYABLE).contains(t) || taken.contains(id)) continue;
            if (!canFollowTo(t, p.level())) { p.sendSystemMessage(Component.literal(t.getDisplayName().getString() + " can't come into the Hekublade (only Kaeru can).").withStyle(ChatFormatting.RED)); continue; }
            if ((t == CharacterType.AIONI && taken.contains("rhalix")) || (t == CharacterType.RHALIX && taken.contains("aioni"))) {
                p.sendSystemMessage(Component.literal("Ai-oni and Rhalix can never be in the same party.").withStyle(ChatFormatting.RED)); continue; }
            if (com.xenowarriors.character.Seasons.highest(p.server) < t.season()) { p.sendSystemMessage(Component.literal(t.getDisplayName().getString() + " is Season " + t.season() + " content.").withStyle(ChatFormatting.RED)); continue; }
            if (!com.xenowarriors.story.Story.botAllowed(p, t)) {
                String nm = com.xenowarriors.story.StoryRun.notAsBot(p, t);
                p.sendSystemMessage(Component.literal(nm != null ? "Story mode: " + nm + " - they can't join this mission as a bot." : "Story mode: you haven't met " + t.getDisplayName().getString() + " yet.").withStyle(ChatFormatting.RED)); continue; }
            if (p.getPersistentData().getLong(REJOIN + id) > p.level().getGameTime()) {
                p.sendSystemMessage(Component.literal(t.getDisplayName().getString() + " is still recovering - try again later.").withStyle(ChatFormatting.RED)); continue;
            }
            if (!OffDuty.mayJoin(p, t)) continue;                              // (busy off duty: only a high bond calls them back)
            if (spawn(p, t, null) != null) OffDuty.joined(p, t);
            taken.add(id);
            free--;
        }
    }

    public static PartyBotEntity spawn(ServerPlayer p, CharacterType t, CompoundTag record) {
        return spawnKey(p, t == CharacterType.YOU && record != null ? record.getString("char") : t.getId(), record);
    }

    /** Your save key for the character you're playing ("mikiko", "you3"). */
    public static String myKey(ServerPlayer p) { return p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(com.xenowarriors.character.PlayerCharacter::key).orElse(ModCapabilities.getType(p).getId()); }

    /** One of your own characters (by save key), if it's still there. */
    public static com.xenowarriors.you.YouSlot ownSlot(ServerPlayer p, String key) {
        int slot = com.xenowarriors.character.PlayerCharacter.slotOfKey(key);
        if (slot < 0 || slot >= com.xenowarriors.you.YouSlot.SLOTS) return null;
        var s = p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.youSlots[slot]).orElse(null);
        return s != null && s.exists() ? s : null;
    }

    public static boolean ownExists(ServerPlayer p, String key) { return ownSlot(p, key) != null; }

    /** Your own characters for the pick screen. */
    static List<com.xenowarriors.network.OpenBotPickPacket.Own> ownForPick(ServerPlayer p) {
        List<com.xenowarriors.network.OpenBotPickPacket.Own> l = new ArrayList<>();
        for (int i = 0; i < com.xenowarriors.you.YouSlot.SLOTS; i++) {
            String k = com.xenowarriors.character.PlayerCharacter.key(CharacterType.YOU, i);
            var s = ownSlot(p, k);
            if (s != null) l.add(new com.xenowarriors.network.OpenBotPickPacket.Own(i, s.copy(), levelFor(p, k)));
        }
        return l;
    }

    /** A bot of this character (save key: "mikiko", or "you3" for one of your own). */
    public static PartyBotEntity spawnKey(ServerPlayer p, String key, CompoundTag record) {
        CharacterType t = com.xenowarriors.character.PlayerCharacter.typeOfKey(key);
        if (t == CharacterType.YOU && !ownExists(p, key)) return null;
        PartyBotEntity b = BotEntities.BOT.get().create(p.serverLevel());
        if (b == null) return null;
        b.setCharacter(t);
        b.setOwner(p.getUUID());
        if (t == CharacterType.YOU) b.setYouSlot(com.xenowarriors.character.PlayerCharacter.slotOfKey(key));
        dress(b, p);
        b.applyLevel(levelFor(p, key));
        com.xenowarriors.compat.DmzBotStats.apply(b);                           // (with DragonMineZ: its character's health and strength, before its saved health goes back in)
        com.xenowarriors.party.Bonds.applyHealth(b);                            // (its bond hearts too, like its owner's - also before the saved health)
        if (record != null) b.loadRecord(record);
        else {                                                                   // a fresh teammate: their own inventory, as you left it
            CompoundTag saved = com.xenowarriors.character.CharacterInventories.checkOut(p, key);
            for (ItemStack lost : b.inventory.loadBag(com.xenowarriors.character.CharacterInventories.mainItems(saved))) if (!p.getInventory().add(lost)) p.drop(lost, false);
            for (ItemStack lost : b.inventory.loadExtra(BotBags.take(p, key))) if (!p.getInventory().add(lost)) p.drop(lost, false);   // (its extra tabs, waiting for it in your save)
            ItemStack[] arm = com.xenowarriors.character.CharacterInventories.armour(saved);
            for (int i = 0; i < 4; i++) b.setItemSlot(com.xenowarriors.character.CharacterInventories.ARMOUR_SLOTS[i], arm[i]);
            b.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, arm[4]);
            b.getPersistentData().put("xw_inv_kept", saved);
        }
        if (!teleportNear(b, p)) b.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);   // (nowhere to stand: beside them, never at the world's origin)
        b.setYRot(p.getYRot());
        p.serverLevel().addFreshEntity(b);
        com.xenowarriors.party.Bonds.applyTeamBots(p);                          // (the bots back before it: their bond hearts with it come in now - with their saved health)
        p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, b.getX(), b.getY() + 1, b.getZ(), 12, .3, .5, .3, .02);
        if (record == null) p.sendSystemMessage(Component.literal("").append(b.label()).append(" joined your party (level " + b.botLevel() + ").").withStyle(ChatFormatting.AQUA));
        return b;
    }

    /**
     * A story mission's ally of this player's character: the same as when you add it to your party - its level, stats and
     * DragonMineZ character (spawn does those) and now its gear too: a copy of its armour, offhand and bag (its saved
     * things stay where they are; the copy goes with it when the mission ends). It can be revived, and revives.
     */
    public static void storyAlly(PartyBotEntity b, ServerPlayer o) {
        b.getPersistentData().putBoolean(PartyBotEntity.STORY_ALLY, true);
        b.getPersistentData().remove("xw_inv_kept");
        CompoundTag saved = com.xenowarriors.character.CharacterInventories.saved(o, b.charKey());
        if (saved.isEmpty()) return;
        b.inventory.loadBag(com.xenowarriors.character.CharacterInventories.mainItems(saved));
        ItemStack[] arm = com.xenowarriors.character.CharacterInventories.armour(saved);
        for (int i = 0; i < 4; i++) b.setItemSlot(com.xenowarriors.character.CharacterInventories.ARMOUR_SLOTS[i], arm[i]);
        b.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, arm[4]);
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) b.setDropChance(slot, 0F);   // (a copy: nothing drops)
    }

    /** The level this player has raised a character to (their own saved stats for it). */
    public static int levelFor(ServerPlayer p, CharacterType t) { return levelFor(p, t.getId()); }

    /** The same, by save key ("you3" for one of your own). */
    public static int levelFor(ServerPlayer p, String key) {
        return p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> {
            int[] lv = d.levelsOf(key);
            int sum = 0; for (int v : lv) sum += v;
            return Math.max(1, com.xenowarriors.stats.Stats.fromStats(sum));
        }).orElse(1);
    }

    /** A bot's own level of one stat (Speed / Attack / Defense): its owner's saved stats for that character, as levelFor. */
    public static int statLevel(PartyBotEntity b, Stat stat) {
        ServerPlayer o = b.owner();
        return o == null ? 0 : statLevel(o, b.charKey(), stat);
    }

    public static int statLevel(ServerPlayer o, CharacterType t, Stat stat) { return statLevel(o, t.getId(), stat); }

    /** That character's level of one stat, from this owner's saves (on the team or not). */
    public static int statLevel(ServerPlayer o, String key, Stat stat) {
        return o.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> {
            int[] lv = d.levelsOf(key);
            int i = stat.ordinal();
            return i < lv.length ? Math.max(0, lv[i]) : 0;
        }).orElse(0);
    }

    /** XP the bot earns goes to the owner's saved stats for that character (so switching to it keeps the level). */
    public static void addXp(PartyBotEntity b, Stat stat, float gained) {
        ServerPlayer o = b.owner();
        if (o == null || gained <= 0) return;
        final float amount = gained * com.xenowarriors.story.StoryAwards.diffXp(o);          // (a story mission on a harder difficulty: more)
        String key = b.charKey();
        o.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> {
            if (d.playing(key)) return;                                              // you're playing it yourself
            CompoundTag c = d.charStats.getCompound(key);
            int[] lv = c.getIntArray("lv"); if (lv.length != 3) lv = new int[3];
            int i = stat.ordinal();
            float xp = c.getFloat("x" + i) + amount;
            boolean up = false;
            while (lv[i] < Stat.MAX_LEVEL && xp >= stat.needed(lv[i])) { xp -= stat.needed(lv[i]); lv[i]++; up = true; }
            c.putIntArray("lv", lv); c.putFloat("x" + i, xp);
            d.charStats.put(key, c);
            if (up) {
                com.xenowarriors.statboost.StatBoosts.botLeveledUp(b, o, com.xenowarriors.statboost.BoostStat.of(stat));
                int before = b.botLevel();
                b.applyLevel(levelFor(o, key));
                if (b.botLevel() > before) o.displayClientMessage(Component.literal("").append(b.label()).append(" reached level " + b.botLevel() + "!").withStyle(ChatFormatting.GOLD), true);
            }
        });
    }

    /** XP for a character that isn't out as a bot (back from a bonus mission): into its saved stats - or yours, if you're playing it. */
    public static void addXpKey(ServerPlayer o, String key, Stat stat, float amount) {
        if (amount <= 0 || key.startsWith("you") && slotGone(o, key)) return;
        if (myKey(o).equals(key)) { com.xenowarriors.stats.Stats.addXp(o, stat, amount); return; }
        for (PartyBotEntity b : bots(o)) if (b.charKey().equals(key)) { addXp(b, stat, amount); return; }
        o.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> {
            CompoundTag c = d.charStats.getCompound(key);
            int[] lv = c.getIntArray("lv"); if (lv.length != 3) lv = new int[3];
            int i = stat.ordinal();
            float xp = c.getFloat("x" + i) + amount;
            while (lv[i] < Stat.MAX_LEVEL && xp >= stat.needed(lv[i])) { xp -= stat.needed(lv[i]); lv[i]++; }
            c.putIntArray("lv", lv); c.putFloat("x" + i, xp);
            d.charStats.put(key, c);
        });
    }

    private static boolean slotGone(ServerPlayer o, String key) { return com.xenowarriors.character.PlayerCharacter.slotOfKey(key) >= 0 && !ownExists(o, key); }

    /** Beaten a moment ago: it can't join (or be sent anywhere) till it has recovered. */
    public static boolean recovering(ServerPlayer p, String key) { return p.getPersistentData().getLong(REJOIN + key) > p.level().getGameTime(); }

    /** Beaten away from you (a bonus mission): it has to recover, like one that bled out. */
    public static void recover(ServerPlayer p, String key) { p.getPersistentData().putLong(REJOIN + key, p.level().getGameTime() + REJOIN_COOLDOWN); }

    /** Still on the team, but not out as a bot: waiting outside the Hekublade, or fused with you. */
    public static boolean elsewhere(ServerPlayer p, String key) {
        for (var e : LEFT_BEHIND) if (e.getKey().equals(p.getUUID()) && key.equals(e.getValue().getString("char"))) return true;
        return key.equals(com.xenowarriors.compat.DmzFusion.fusedChar(p));
    }

    /** Whether a bot of this character may come along to a dimension (only Kaeru follows Mikiko into the Hekublade). */
    public static boolean canFollowTo(CharacterType t, net.minecraft.world.level.Level level) {
        return level.dimension() != com.xenowarriors.mikiko.HekubladeRealm.KEY || t == CharacterType.KAERU;
    }

    /** A character's things back into its save when a bot leaves. */
    public static void checkIn(PartyBotEntity b, ServerPlayer o) {
        if (b.journey()) return;
        BotCrafting.forget(b.getUUID());
        if (o == null) {                                                          // owner offline (the void, a /kill while they're away): kept for when they're back
            if (b.ownerId() != null) PENDING_HOME.computeIfAbsent(b.ownerId(), k -> new ArrayList<>()).add(b.record());
        } else {
            ItemStack held = BotGear.stowHand(b);                                // (what's in its hand goes home too)
            CompoundTag kept = b.getPersistentData().getCompound("xw_inv_kept").copy();
            if (!held.isEmpty() && !intoEnder(kept, held) && !o.getInventory().add(held)) o.drop(held, false);   // (bag full: its ender chest, then you)
            BotBags.store(o, b.charKey(), b.inventory.extraTag());   // (its extra tabs wait in your save - never in the character's own inventory)
            ListTag bag = b.inventory.bagTag();
            com.xenowarriors.character.CharacterInventories.checkIn(o, b.charKey(), bag, b.armour(),
                    b.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND), kept);
        }
        // everything went home: nothing left on it to drop or count twice
        b.inventory.clearContent();
        for (net.minecraft.world.entity.EquipmentSlot es : net.minecraft.world.entity.EquipmentSlot.values()) b.setItemSlot(es, ItemStack.EMPTY);
        b.getPersistentData().remove("xw_inv_kept");
    }

    /** Things of bots whose owner was offline when they went home (handed to the save when the owner logs in). */
    static final Map<UUID, List<CompoundTag>> PENDING_HOME = new HashMap<>();

    /** A saved bot record's things into that character's save (see record()). */
    static void homeFromRecord(ServerPlayer o, CompoundTag rec) {
        ListTag inv = rec.getList("inv", 10).copy();
        ListTag arm = rec.getList("armour", 10);
        ItemStack[] armour = new ItemStack[4];
        for (int i = 0; i < 4; i++) armour[i] = i < arm.size() ? ItemStack.of(arm.getCompound(i)) : ItemStack.EMPTY;
        ItemStack off = arm.size() > 4 ? ItemStack.of(arm.getCompound(4)) : ItemStack.EMPTY;
        ItemStack hand = arm.size() > 5 ? ItemStack.of(arm.getCompound(5)) : ItemStack.EMPTY;
        CompoundTag kept = rec.getCompound("kept").copy();
        BotBags.store(o, rec.getString("char"), rec.getList("xbag", 10));        // (its extra tabs wait in your save)
        if (!hand.isEmpty()) {
            if (inv.size() < 36) inv.add(hand.save(new CompoundTag()));
            else if (!intoEnder(kept, hand) && !o.getInventory().add(hand)) o.drop(hand, false);
        }
        com.xenowarriors.character.CharacterInventories.checkIn(o, rec.getString("char"), inv, armour, off, kept);
    }

    /** Into the ender chest part of a character's save, if there's a free slot. */
    private static boolean intoEnder(CompoundTag kept, ItemStack s) {
        ListTag ender = kept.getList("ender", 10);
        Set<Integer> used = new HashSet<>();
        for (int i = 0; i < ender.size(); i++) used.add(ender.getCompound(i).getByte("Slot") & 255);
        for (int slot = 0; slot < 27; slot++) if (!used.contains(slot)) {
            CompoundTag t = s.save(new CompoundTag());
            t.putByte("Slot", (byte) slot);
            ender.add(t);
            kept.put("ender", ender);
            return true;
        }
        return false;
    }

    /** In the air and not on anything: the owner is flying (wings, creative, elytra) or falling a long way. */
    public static boolean airborne(ServerPlayer o) {
        if (o.getAbilities().flying || o.isFallFlying()) return true;
        if (o.onGround() || o.isInWater() || o.isPassenger()) return false;
        return com.xenowarriors.character.RhalixFlight.heightAboveGround(o) > 3.5;
    }

    /** Flying along with the owner (bots that can fly): straight towards them, hovering a few blocks off. */
    static void flyToward(PartyBotEntity b, ServerPlayer o) {
        b.getNavigation().stop();
        b.setNoGravity(true);
        Vec3 goal = o.position().add(-o.getLookAngle().x * 2.5, 0.5, -o.getLookAngle().z * 2.5);
        Vec3 d = goal.subtract(b.position());
        double dist = d.length();
        if (dist > 48) { teleportNear(b, o); b.setNoGravity(true); return; }
        double speed = dist > 10 ? 0.9 : dist > 4 ? 0.55 : 0.25;
        Vec3 v = dist < 1.5 ? Vec3.ZERO : d.normalize().scale(speed);
        b.setDeltaMovement(b.getDeltaMovement().scale(0.5).add(v.scale(0.5)));
        b.fallDistance = 0;
        b.getLookControl().setLookAt(o);
        double yaw = Math.toDegrees(Math.atan2(-d.x, d.z));
        if (dist > 1.5) BotMoves.face(b, (float) yaw);
    }

    /** The owner's in a vehicle (a mod vehicle or a boat) with a free seat: climb in. */
    static boolean boardWith(PartyBotEntity b, ServerPlayer o) {
        Entity v = o.getVehicle();
        if (v == null || b.isPassenger() || b.distanceToSqr(v) > 24 * 24) return false;
        if (b.downed() || b.reviving != null || com.xenowarriors.gov.HealingPods.inPod(b)) return false;   // (down, in someone's revive circle or resting in a pod: it stays put)
        boolean full = v instanceof com.xenowarriors.vehicle.VehicleEntity ve && ve.getPassengers().size() >= ve.kind.seats
                || v instanceof net.minecraft.world.entity.vehicle.Boat bt && bt.getPassengers().size() >= BotBoats.seats(bt);
        if (full) return BotRides.overflow(b, o) || BotBoats.overflow(b, o);    // (no room: another ride, following you - another boat on the water)
        double reach = 5 + (v instanceof com.xenowarriors.vehicle.VehicleEntity ve2 ? ve2.kind.width / 2 : 0);   // (a ship's a big thing to climb aboard)
        if (b.distanceToSqr(v) > reach * reach) return false;
        if (v instanceof com.xenowarriors.vehicle.VehicleEntity || v instanceof net.minecraft.world.entity.vehicle.Boat) return b.startRiding(v, false);
        return false;
    }

    /** Bots get out when their owner does. */
    static void unboard(PartyBotEntity b, ServerPlayer o) {
        if (BotBoats.ownBoat(b)) return;                                         // (crossing water in its own boat: it gets out at the far side)
        if (b.isPassenger() && b.getVehicle() != o && o.getVehicle() == null) b.stopRiding();
    }

    /** A party member who's down (the owner, a party player, or another bot) within 40 blocks, nearest first. */
    static LivingEntity someoneDown(PartyBotEntity b) {
        ServerPlayer o = b.owner();
        if (o == null) return null;
        LivingEntity best = null; double bd = 40 * 40;
        for (ServerPlayer m : Parties.members(o)) if (m.level() == b.level() && com.xenowarriors.party.Duels.isDowned(m) && m.distanceToSqr(b) < bd && reviver(b, m)) { best = m; bd = m.distanceToSqr(b); }
        if (!Parties.inParty(o) && o.level() == b.level() && com.xenowarriors.party.Duels.isDowned(o) && o.distanceToSqr(b) < bd && reviver(b, o)) { best = o; bd = o.distanceToSqr(b); }
        for (ServerPlayer m : Parties.members(o)) for (PartyBotEntity ob : bots(m)) if (ob != b && ob.downed() && ob.level() == b.level() && ob.distanceToSqr(b) < bd && reviver(b, ob)) { best = ob; bd = ob.distanceToSqr(b); }
        return best;
    }

    /** The bots of this one's party that could help (on their feet, here, nearby). */
    static List<PartyBotEntity> teamBots(PartyBotEntity b, double range) {
        List<PartyBotEntity> out = new ArrayList<>();
        ServerPlayer o = b.owner();
        if (o == null) return out;
        for (ServerPlayer m : Parties.members(o)) for (PartyBotEntity ob : bots(m))
            if (!ob.downed() && !ob.journey() && ob.level() == b.level() && ob.distanceToSqr(b) < range * range) out.add(ob);
        if (!out.contains(b)) out.add(b);
        return out;
    }

    /** How many of a team go to revive someone (the rest keep fighting and cover them): 1 for up to 3 bots, 2 for more. */
    public static int reviversFor(int bots) { return bots <= 3 ? 1 : 2; }

    /** Is this bot one of the few who revive them - the closest (one already on the way stays on it)? */
    static boolean reviver(PartyBotEntity b, LivingEntity down) {
        List<PartyBotEntity> team = teamBots(b, 48);
        team.removeIf(x -> x == down);
        int cap = reviversFor(team.size());
        if (b.reviving == down) return true;
        int going = 0;
        for (PartyBotEntity x : team) if (x != b && x.reviving == down) going++;
        if (going >= cap) return false;
        double d = b.distanceToSqr(down);
        int closer = 0;                                                          // (the closest of those not on it yet)
        for (PartyBotEntity x : team) if (x != b && x.reviving == null && x.distanceToSqr(down) < d) closer++;
        return closer < cap - going;
    }

    /**
     * Who goes after something you hit (or that hit you): about half your bots - at least one - the closest to it, plus
     * any already on it. The rest keep to their own fights or find another enemy (not everyone piles onto one).
     */
    static void relay(ServerPlayer owner, LivingEntity t) {
        if (t.getTags().contains(com.xenowarriors.you.YouDevil.SHADOW_TAG)) return;   // (a demon's shadow: their trial alone)
        List<PartyBotEntity> near = new ArrayList<>(botsNear(owner));
        near.removeIf(b -> friendly(b, t) || b.downed() || b.reviving != null);
        if (near.isEmpty()) return;
        int want = Math.max(1, (near.size() + 1) / 2);
        long until = owner.level().getGameTime() + 200;
        List<PartyBotEntity> on = new ArrayList<>();
        for (PartyBotEntity b : near) if (b.relayTarget == t && owner.level().getGameTime() < b.relayUntil) on.add(b);
        near.removeAll(on);
        near.sort(java.util.Comparator.comparingDouble((PartyBotEntity b) -> b.getTarget() != null && b.getTarget() != t && b.getTarget().isAlive() ? 1 : 0)   // (ones busy with something else last)
                .thenComparingDouble(b -> b.distanceToSqr(t)));
        for (PartyBotEntity b : near) { if (on.size() >= want) break; on.add(b); }
        for (PartyBotEntity b : on) { b.relayTarget = t; b.relayUntil = until; }
        relays++;
    }

    /** (Tests) times you set your bots on something. */
    public static int relays;
    public static LivingEntity relayForTest(PartyBotEntity b) { return b.relayTarget != null && b.level().getGameTime() < b.relayUntil ? b.relayTarget : null; }
    public static void clearRelayForTest(PartyBotEntity b) { b.relayTarget = null; }
    public static LivingEntity revivingForTest(PartyBotEntity b) { return b.reviving; }

    /** How many of this bot's team are after this one now (not counting it). */
    public static int onIt(PartyBotEntity b, LivingEntity t) {
        int n = 0;
        for (PartyBotEntity x : teamBots(b, 64)) if (x != b && x.getTarget() == t) n++;
        return n;
    }

    /** What the other bots of the team are digging or chopping now. */
    static List<BlockPos> othersDigging(PartyBotEntity b) {
        List<BlockPos> out = new ArrayList<>();
        for (PartyBotEntity x : teamBots(b, 64)) if (x != b && x.mineTarget != null) out.add(x.mineTarget);
        return out;
    }

    /**
     * Spreading out: 0 for a spot nobody's on, more the closer it is to where another bot is digging (in the way of
     * a block away from a spot), and "taken" (-1) for the very block someone's on.
     */
    static double crowd(BlockPos p, List<BlockPos> others, double spread) {
        double pen = 0;
        for (BlockPos q : others) {
            if (q.equals(p)) return -1;
            double d2 = q.distSqr(p);
            if (d2 < spread * spread) pen += (spread * spread - d2) * 4;
        }
        return pen;
    }

    public static boolean isDown(LivingEntity e) {
        return e instanceof PartyBotEntity b ? b.downed() : e instanceof ServerPlayer p && com.xenowarriors.party.Duels.isDowned(p);
    }

    /** A bot's things: armour, offhand, hand and its bag. */
    public static void openBag(ServerPlayer p, PartyBotEntity b) {
        b.holdFor(p);
        net.minecraftforge.network.NetworkHooks.openScreen(p, new SimpleMenuProvider((id, inv, pl) -> new BotMenu(id, inv, b.inventory, new BotMenu.GearContainer(b), b), b.label()),
                buf -> buf.writeVarInt(b.getId()));
    }

    /** Puts on the best armour in its bag (so you can just hand it armour). */
    static void wearBestArmour(PartyBotEntity b) {
        if (b.downed()) return;
        for (int i = 0; i < b.inventory.getContainerSize(); i++) {
            ItemStack s = b.inventory.getItem(i);
            if (!(s.getItem() instanceof net.minecraft.world.item.ArmorItem ai)) continue;
            ItemStack worn = b.getItemBySlot(ai.getEquipmentSlot());
            float have = worn.getItem() instanceof net.minecraft.world.item.ArmorItem wa ? wa.getDefense() * 10 + wa.getToughness() : -1F;
            if (ai.getDefense() * 10 + ai.getToughness() > have) {
                b.setItemSlot(ai.getEquipmentSlot(), s.copyWithCount(1));
                s.shrink(1);
                if (s.isEmpty()) b.inventory.setItem(i, ItemStack.EMPTY);
                if (!worn.isEmpty()) b.inventory.addItem(worn);
                b.level().playSound(null, b.blockPosition(), SoundEvents.ARMOR_EQUIP_GENERIC, SoundSource.NEUTRAL, 0.8F, 1F);
            }
        }
    }

    // ---------------------------------------------------------------- bots on a Journey: put away and brought back

    private static final String STASH = "xw_bots_stash";

    /** A Journey is just you and your partner: bots are put away (with their things) and come back afterwards. */
    public static void stashAll(ServerPlayer p) {
        ListTag list = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getList(STASH, 10);
        for (PartyBotEntity b : bots(p)) {
            if (b.journey()) continue;
            if (!b.downed()) list.add(b.record());
            else checkIn(b, p);
            forgetFake(b.getUUID()); b.discard();
        }
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(STASH, list);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    /** One bot's record added to the ones waiting at home (back with the rest after a Journey). */
    public static void stashRecord(ServerPlayer p, CompoundTag record) {
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        ListTag list = persisted.getList(STASH, 10);
        list.add(record);
        persisted.put(STASH, list);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    /** One bot put away under this key (with its things), to come back with unstash(p, key). */
    public static void stashOne(ServerPlayer p, PartyBotEntity b, String key) {
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        ListTag list = persisted.getList(key, 10);
        if (!b.downed()) list.add(b.record());
        else checkIn(b, p);
        forgetFake(b.getUUID()); b.discard();
        persisted.put(key, list);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    /** Brings back the bots put away under this key. */
    public static void unstash(ServerPlayer p, String key, String msg) {
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        ListTag list = persisted.getList(key, 10);
        if (list.isEmpty()) return;
        persisted.remove(key);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        for (int i = 0; i < list.size(); i++) spawn(p, com.xenowarriors.character.PlayerCharacter.typeOfKey(list.getCompound(i).getString("char")), list.getCompound(i));
        if (msg != null) p.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.AQUA), true);
    }

    public static void unstash(ServerPlayer p) {
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        ListTag list = persisted.getList(STASH, 10);
        if (list.isEmpty()) return;
        persisted.remove(STASH);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        for (int i = 0; i < list.size(); i++) spawn(p, com.xenowarriors.character.PlayerCharacter.typeOfKey(list.getCompound(i).getString("char")), list.getCompound(i));
        p.displayClientMessage(Component.literal("Your bot teammates are back.").withStyle(ChatFormatting.AQUA), true);
    }

    /** Moves the bot next to its owner (another world: a fresh copy there, things and all). False when there was nowhere to put it. */
    public static boolean teleportNear(PartyBotEntity b, ServerPlayer o) {
        if (b.level() != o.level()) {
            if (b.journey()) { b.discard(); return true; }
            if (b.downed()) {                                                     // (left lying there: it goes home to recover, as when left behind in this world - never back up for free)
                testLog(b, "left behind while down (owner changed world) - goes home");
                bleedOut(b);
                return true;
            }
            if (!canFollowTo(b.character(), o.level())) return false;                 // (waits outside the Hekublade)
            CompoundTag rec = b.record();
            CharacterType t = b.character();
            forgetFake(b.getUUID());
            b.discard();
            spawn(o, t, rec);
            return true;
        }
        Vec3 at = placeNear(o, b.canFly());
        if (at == null) return false;
        if (b.isPassenger() && b.getVehicle() != o.getVehicle()) b.stopRiding();
        b.moveTo(at.x, at.y, at.z, b.getYRot(), 0);
        b.getNavigation().stop();
        b.fallDistance = 0;
        b.setDeltaMovement(Vec3.ZERO);
        return true;
    }

    /**
     * Somewhere a bot can be put by its owner: a free spot to stand 2-3 blocks off (never into a block, lava or thin
     * air); flying, the ground under them (up to 64 blocks down); a flier can also just be put in the air beside them.
     * Null: nowhere yet (high over the void or open ocean, for a walker).
     */
    static Vec3 placeNear(ServerPlayer o, boolean flier) {
        net.minecraft.world.level.Level l = o.level();
        double a = o.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < 8; i++) {
            double ang = a + i * Math.PI / 4, r = 2 + (i % 2);
            BlockPos at = BlockPos.containing(o.getX() + Math.cos(ang) * r, o.getY(), o.getZ() + Math.sin(ang) * r);
            for (int dy = 0; dy >= -3; dy--) { BlockPos q = at.offset(0, dy, 0); if (standable(l, q)) return Vec3.atBottomCenterOf(q); }
        }
        if (o.onGround()) return o.position();
        BlockPos below = o.blockPosition();                                      // (in the air, on elytra or in a flying vehicle: the ground under them)
        for (int dy = 1; dy <= 64 && below.getY() - dy > l.getMinBuildHeight(); dy++) {
            BlockPos q = below.below(dy);
            if (standable(l, q)) return Vec3.atBottomCenterOf(q);
            if (!l.getBlockState(q).isAir() && !l.getFluidState(q).isEmpty()) { if (l.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER) && l.getBlockState(q.above()).isAir()) return Vec3.atBottomCenterOf(q.above()); break; }
            if (!l.getBlockState(q).getCollisionShape(l, q).isEmpty()) break;
        }
        if (flier) {
            Vec3 side = o.position().add(o.getLookAngle().multiply(-2.5, 0, -2.5));
            if (l.noCollision(new net.minecraft.world.phys.AABB(side, side.add(0.6, 1.8, 0.6)).move(-0.3, 0, -0.3))) return side;
        }
        return null;
    }

    private static boolean standable(net.minecraft.world.level.Level l, BlockPos q) {
        BlockState under = l.getBlockState(q.below());
        return l.getBlockState(q).isAir() && l.getBlockState(q.above()).isAir() && under.isSolid()
                && !under.is(net.minecraft.world.level.block.Blocks.LAVA) && !under.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK);
    }

    /**
     * Twice a second, from the owner's tick: a bot that's fallen far behind (fast travel, elytra, a vehicle, a respawn,
     * an ender pearl) or whose chunk has stopped ticking - where it would stand frozen until the chunk unloads - is
     * brought over. With nowhere to put it yet it goes on the waiting list (things and all) until there is.
     */
    /** How far from you a bot keeps after an enemy: 200 blocks out on the surface, 40 anywhere else (caves, other worlds). */
    public static double chaseRange(PartyBotEntity b) {
        return onSurface(b) ? CHASE_SURFACE : 40;
    }

    public static final double CHASE_SURFACE = 200;

    /** Out under the open sky in a world with one (not in a cave, the Nether, a Hekublade...). */
    public static boolean onSurface(net.minecraft.world.entity.Entity e) {
        var l = e.level();
        if (!l.dimensionType().hasSkyLight() || l.dimensionType().hasCeiling()) return false;
        BlockPos p = e.blockPosition();
        return l.canSeeSky(p.above()) || e.getY() >= l.getSeaLevel() - 2 && l.getBrightness(net.minecraft.world.level.LightLayer.SKY, p.above()) > 8;
    }

    /** A chase that takes it far from you: keeps the chunks around it running so it can finish the fight. */
    private static final net.minecraft.server.level.TicketType<Integer> CHASE_TICKET = net.minecraft.server.level.TicketType.create("xenowarriors_bot_chase", Integer::compareTo, 60);

    static void keepChaseLoaded(PartyBotEntity b) {
        ServerPlayer o = b.owner();
        LivingEntity t = b.getTarget();
        if (o == null || t == null || !t.isAlive() || b.journey() || b.level() != o.level() || b.distanceToSqr(o) < 40 * 40 || !onSurface(b)) return;
        ((ServerLevel) b.level()).getChunkSource().addRegionTicket(CHASE_TICKET, new net.minecraft.world.level.ChunkPos(b.blockPosition()), 2, b.getId());
    }

    /** It's off chasing something out on the surface (not lost): catching up waits. */
    private static boolean chasing(PartyBotEntity b, ServerPlayer o) {
        LivingEntity t = b.getTarget();
        return t != null && t.isAlive() && !b.downed() && onSurface(b) && b.distanceToSqr(o) < CHASE_SURFACE * CHASE_SURFACE;
    }

    static void catchUp(ServerPlayer o) {
        for (PartyBotEntity b : bots(o)) {
            if (b.journey() || b.isRemoved() || b.stranded) continue;
            if (b.level() == o.level() && chasing(b, o)) continue;
            if (b.level() != o.level()) {                                        // (its own tick does this - unless it isn't ticking)
                if (o.isAlive() && canFollowTo(b.character(), o.level())) teleportNear(b, o);
                continue;
            }
            boolean ticking = ((ServerLevel) b.level()).isPositionEntityTicking(b.blockPosition());
            double far = b.canFly() ? 64 : 48, d2 = b.distanceToSqr(o);
            if ((ticking || d2 < 16 * 16) && d2 < far * far) continue;           // (right by them: their own chunks may just not be ticking yet, after a teleport)
            if (b.isPassenger() && (b.getVehicle() == o.getVehicle() || b.getVehicle() instanceof com.xenowarriors.vehicle.VehicleEntity)) continue;   // (riding along with them, or following in its own ride: BotRides)
            if (b.downed()) { if (!ticking) { testLog(b, "left behind while down - goes home"); bleedOut(b); } continue; }
            if (!o.isAlive()) continue;
            if (teleportNear(b, o)) { b.catchUps++; testLog(b, "caught up (" + (ticking ? "far" : "chunk not ticking") + ", " + (int) Math.sqrt(d2) + " blocks)"); continue; }
            if (!ticking) {                                                      // nowhere to put it, and it can't wait where it is: it waits on the list
                b.stranded = true;
                LEFT_BEHIND.add(Map.entry(o.getUUID(), b.record()));
                forgetFake(b.getUUID()); b.discard();
                testLog(b, "nowhere to stand by the owner yet - waiting list");
            }
        }
    }

    // ---------------------------------------------------------------- skills (through a stand-in player)

    /** A bot is gone for good: its stand-in FakePlayer goes with it. */
    public static void forgetFake(UUID bot) {
        FakePlayer f = FAKES.remove(bot);
        if (f != null) FAKE_TO_BOT.remove(f.getUUID());
        com.xenowarriors.compat.DmzBotKi.forget(bot);
        BotCrafting.forget(bot);                                                  // (an offer to a bot that's gone: logout, owner away)
        BotSupport.forget(bot);
        BotForms.forget(bot);
        BotPassives.forget(bot);
        BotTeamUlt.forget(bot);
        com.xenowarriors.party.ReviveCircle.forget(bot);
        ANIM_SENT.remove(bot);
    }

    private static final Map<UUID, Boolean> ANIM_SENT = new HashMap<>();

    /** Its stand-in's skill sent a body animation (relayed to those who see the bot, see ModNetwork). */
    public static void animSent(PartyBotEntity b) { ANIM_SENT.put(b.getUUID(), true); }

    /** The bot's stand-in player (for the tests). */
    public static FakePlayer standIn(PartyBotEntity b) { return fake(b); }

    /**
     * The UUID a bot's skill states are kept under: its stand-in player's (the stand-in is the one that used the skill).
     * Anything else: its own UUID. Lets a skill's timed state (Kyrie's boxing, Lexy's Persephone...) find a bot.
     */
    public static UUID skillKey(Entity e) {
        if (e instanceof PartyBotEntity b && b.ownerId() != null) return standInId(b);
        return e.getUUID();
    }

    private static UUID standInId(PartyBotEntity b) { return UUID.nameUUIDFromBytes(("xwbot" + b.ownerId() + b.charKey()).getBytes()); }

    /**
     * The owner of a bot whose stand-in player has this UUID, or null. A skill entity a bot made (a Kishi dome...) only
     * remembers the stand-in's UUID - this puts it on the owner's side (see Allies.sameSide).
     */
    public static UUID ownerOfStandIn(UUID fakeId) {
        UUID bot = fakeId == null ? null : FAKE_TO_BOT.get(fakeId);
        if (bot == null) return null;
        for (var e : LIVE.entrySet()) for (PartyBotEntity b : e.getValue()) if (b.getUUID().equals(bot)) return e.getKey();
        return null;
    }

    /** Every live party bot on this server (for skill states that tick per user). */
    public static List<PartyBotEntity> allLive() {
        List<PartyBotEntity> out = new ArrayList<>();
        for (Set<PartyBotEntity> s : LIVE.values()) for (PartyBotEntity b : s) if (b.isAlive() && !b.isRemoved()) out.add(b);
        return out;
    }

    /**
     * Whether a bot may use this pool skill: its story season is unlocked in the world and the bot is strong enough
     * (a pick its owner made in creative, or before the season was locked again, doesn't count - as for the ultimate).
     */
    private static final Skill DEVIL_UNLEASHED = new com.xenowarriors.skill.ffr.SrSkills.DevilUnleashed();

    /** A Demon of yours: half the time it reaches for its ultimate, it unleashes the devil instead (as you would with sneak + the transform key). */
    private static boolean devilUnleashed(PartyBotEntity b) {
        if (!b.ownCharacter() || b.getRandom().nextBoolean()) return false;
        var s = b.you();
        return s != null && s.demon() && !com.xenowarriors.skill.ffr.SrSkills.devilActive(fake(b));
    }

    public static boolean botMay(PartyBotEntity b, int poolIndex) {
        SkillPool.Entry e = b.ownCharacter() ? SkillPool.entry(fake(b), poolIndex) : SkillPool.entry(b.character(), poolIndex);
        if (e != null && e.skill().getId().equals("dance_kick") && b.character() == CharacterType.MIKIKO && com.xenowarriors.skill.ffr.DiscoTraining.learned(b.owner()))
            return com.xenowarriors.character.Seasons.highest(b.getServer()) >= e.season();   // (learned at the Disco Dojo: your Mikiko bot has it too)
        return e != null && SkillPool.available(e, b.botLevel(), false, com.xenowarriors.character.Seasons.highest(b.getServer()));
    }

    /** The skill a bot uses from this slot of its owner's loadout: a pick it may not use falls back to the default skill there (or none). */
    public static Skill botSkill(PartyBotEntity b, int[] loadout, int slot) {
        if (slot < com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT && loadout != null && slot < loadout.length && !botMay(b, loadout[slot])) {
            int def = (b.ownCharacter() ? SkillPool.defaultLoadout() : SkillPool.defaultLoadout(b.character()))[slot];
            if (!botMay(b, def)) return null;
            int[] l = loadout.clone();
            l[slot] = def;
            return b.ownCharacter() ? SkillPool.inSlot(fake(b), l, slot) : SkillPool.inSlot(b.character(), l, slot);
        }
        return b.ownCharacter() ? SkillPool.inSlot(fake(b), loadout, slot) : SkillPool.inSlot(b.character(), loadout, slot);
    }

    static FakePlayer fake(PartyBotEntity b) {
        ServerLevel s = (ServerLevel) b.level();
        FakePlayer f = FAKES.get(b.getUUID());
        if (f == null || f.level() != s) {
            String name = ("xwbot_" + b.charKey() + "_" + b.getUUID().toString().substring(0, 4));
            f = FakePlayerFactory.get(s, new GameProfile(standInId(b), name.substring(0, Math.min(16, name.length()))));   // (one per owner + character: the factory's cache stays small)
            FAKES.put(b.getUUID(), f);
            FAKE_TO_BOT.put(f.getUUID(), b.getUUID());
        }
        final FakePlayer ff = f;
        ServerPlayer o = b.owner();
        f.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> {
            d.setType(b.character());
            if (o != null) o.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(od -> {
                int[] lv = od.levelsOf(b.charKey());
                for (int i = 0; i < 3; i++) d.statLevel[i] = i < lv.length ? lv[i] : 0;
                d.loadouts = od.loadouts.copy();
                d.youSlot = b.ownCharacter() ? b.youSlot() : od.youSlot;              // (one of your own: its slot; else a You owner's, so its bots can use their skills)
                for (int i = 0; i < d.youSlots.length; i++) d.youSlots[i] = b.ownCharacter() && i == b.youSlot() ? od.youSlots[i] : od.youSlots[i].copy();   // (its own slot is the real one: what it earns - mastery, hunger - is saved)
            });
            d.setKarma(100F);
        });
        return ff;
    }

    /** Worth a skill: bosses, players and anything as tough as the bot (weak mobs just get hit). */
    static boolean strong(PartyBotEntity b, LivingEntity t) {
        if (t instanceof Player || t instanceof PartyBotEntity) return true;
        if (t.getPersistentData().getBoolean("xw_boss") || t.getPersistentData().getBoolean("xw_miniboss") || t.getTags().contains("xw_miniboss")
                || t instanceof com.xenowarriors.corrupted.CSoulBossEntity || t.getType().getCategory() == net.minecraft.world.entity.MobCategory.MISC && t.getMaxHealth() > 100) return true;
        if (t.getMaxHealth() >= b.getMaxHealth() * 0.6F) return true;
        return com.xenowarriors.karma.KarmaLevel.of(t) >= com.xenowarriors.karma.KarmaLevel.of(b) * 0.6;
    }

    /** About how many of its plain hits the target has left in it. */
    public static int hitsToKill(PartyBotEntity b, LivingEntity t) {
        double dmg = Math.max(1.0, b.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
        double dmz = com.xenowarriors.compat.DmzBotPower.restMeleeOf(b);                 // (with DragonMineZ its hits follow its melee damage)
        if (dmz > dmg) dmg = dmz;
        double armor = Math.min(20, t.getArmorValue());
        dmg *= 1 - armor / 25.0;
        return (int) Math.ceil(t.getHealth() / Math.max(0.5, dmg));
    }

    static void trySkill(PartyBotEntity b, LivingEntity target) {
        if (b.sparring() && b.getRandom().nextInt(3) != 0) return;
        if (BotTeamUlt.tick(b, target)) return;                                  // a team ultimate with its partner (or asking its player for one)
        if (!b.sparring() && b.getHealth() < b.getMaxHealth() * 0.3F && strong(b, target) && com.xenowarriors.skill.XenoBlast.botLastResort(b, target)) return;   // (low: its last resort)
        if (!b.sparring() && !strong(b, target)) return;                         // save the Karma for enemies that matter
        if (!b.sparring() && hitsToKill(b, target) <= 5) return;                  // (a few plain hits would do it: no skill, not even a ki technique)
        if (!b.sparring()) {                                                      // (the more bots in the party, the less each one reaches for skills)
            ServerPlayer ow = b.owner();
            int n = ow == null ? 1 : bots(ow).size();
            if (n > 1 && b.getRandom().nextFloat() > 1F / (1F + 0.45F * (n - 1))) return;
        }
        if (b.journey() && com.xenowarriors.journey.Journey.noSkills(b.owner())) return;   // ("No skills" battle: teammates fight with basic attacks too)
        if (!com.xenowarriors.character.Seasons.unlocked(b.getServer(), b.character().season())) return;   // (its season locked again: no skills, like a player of it)
        double dist = b.distanceTo(target);
        if (dist > 20) return;
        if (com.xenowarriors.compat.DmzBotKi.tryFire(b, target, () -> fake(b), false)) return;   // (with DragonMineZ: sometimes one of its equipped ki techniques instead)
        if (dist > 3.5 && BotPassives.tryRl(b, target, false)) return;            // (its right+left click move, from a distance; up close it follows a hit)
        long now = b.level().getGameTime();
        ServerPlayer o = b.owner();
        int[] loadout = b.ownCharacter() ? fake(b).getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.loadoutWithUlt(CharacterType.YOU)).orElse(SkillPool.defaultLoadout())   // (one of your own: its own loadout)
                : o == null ? SkillPool.defaultLoadout(b.character()) : o.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.loadoutWithUlt(b.character())).orElse(SkillPool.defaultLoadout(b.character()));   // (with the ultimate picked for that character)
        if (loadout.length > com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT && loadout[com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT] > 0) {    // (the picked one only once the bot itself is strong enough - a pick made in creative doesn't count)
            var ults = b.ownCharacter() ? SkillPool.ultimates(fake(b)) : SkillPool.ultimates(b.character());
            int c = loadout[com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT];
            if (c >= ults.size() || !SkillPool.available(ults.get(c), b.botLevel(), false, com.xenowarriors.character.Seasons.highest(b.getServer()))) loadout[com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT] = 0;
        }
        int slot = b.getRandom().nextInt(5);
        if (slot == 4 && (b.getHealth() > b.getMaxHealth() * 0.6F || b.karma < 60)) slot = b.getRandom().nextInt(4);    // ultimates when it matters
        if (slot == 4 && BotTeamUlt.saveUltimate(b, target)) slot = b.getRandom().nextInt(4);   // (saving it for a team ultimate with its partner)
        if (now < b.skillReady[slot]) return;
        Skill skill = slot == com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT && devilUnleashed(b) ? DEVIL_UNLEASHED : botSkill(b, loadout, slot);   // (not a skill from a locked season, or above the bot's level)
        if (skill == null || BotPassives.blockedInSlot(b, skill)) return;         // (its passives and transformations work by themselves - BotPassives)
        float cost = com.xenowarriors.skill.SkillLevels.costFor(b, skill.getId(), skill.getKarmaCost());   // (the owner's ability level for this character)
        if (com.xenowarriors.party.Synergy.has(b, com.xenowarriors.party.Synergy.OLD_FRIENDS))                // Old Friends: cheaper skills, as for a player
            cost = Math.round(cost * (1F - Math.min(0.5F, 0.25F * com.xenowarriors.party.Synergy.strength(b, com.xenowarriors.party.Synergy.OLD_FRIENDS))));
        if (b.karma < cost) return;
        FakePlayer f = fake(b);
        Vec3 eye = b.getEyePosition(), to = target.getBoundingBox().getCenter();
        Vec3 d = to.subtract(eye);
        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90F), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        f.moveTo(b.getX(), b.getY(), b.getZ(), yaw, pitch);
        f.setYHeadRot(yaw);
        f.setOnGround(b.onGround());
        ANIM_SENT.remove(b.getUUID());
        boolean used = standInUse(b, f, skill);
        if (used) {
            b.karma -= cost;
            b.skillReady[slot] = now + Math.max(40, com.xenowarriors.skill.SkillLevels.cooldownFor(b, skill.getId(), skill.getCooldownTicks()));
            com.xenowarriors.skill.SkillLevels.used(b, skill);                    // (its uses level the skill up, like a player's: its character's ability levels)
            if (slot == com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT) com.xenowarriors.skill.UltShow.bot(b, skill, b.character());   // (its ultimate's effects)
            b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            Integer gen = com.xenowarriors.network.SkillAnimPacket.GENERIC.get(skill.getId());   // the same body animation a player gets for it
            if (gen != null) ModNetwork.sendToTrackingAndSelf(new com.xenowarriors.network.SkillAnimPacket(f.getId(), gen, !b.onGround()), f);
            if (ANIM_SENT.remove(b.getUUID()) == null) com.xenowarriors.anim.Poses.play(b, com.xenowarriors.anim.Poses.KA_BREAK, 10);   // (a skill without one of its own)
        } else b.skillReady[slot] = now + 60;
    }

    /** (Tests) the skills a bot would use from each slot of its loadout (0-3, then the ultimate). */
    public static String skillsForTest(PartyBotEntity b) {
        ServerPlayer o = b.owner();
        int[] loadout = b.ownCharacter() ? fake(b).getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.loadoutWithUlt(CharacterType.YOU)).orElse(SkillPool.defaultLoadout())
                : o == null ? SkillPool.defaultLoadout(b.character()) : o.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.loadoutWithUlt(b.character())).orElse(SkillPool.defaultLoadout(b.character()));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i <= com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT; i++) {
            Skill sk = botSkill(b, loadout, i);
            sb.append(i > 0 ? ", " : "").append(sk == null ? "-" : sk.getId());
        }
        return sb.toString();
    }

    /** (Tests) the bot uses the skill in this slot on the target now (Karma and cooldowns aside): true if it went off. */
    public static boolean useSlotForTest(PartyBotEntity b, LivingEntity target, int slot) {
        ServerPlayer o = b.owner();
        int[] loadout = b.ownCharacter() ? fake(b).getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.loadoutWithUlt(CharacterType.YOU)).orElse(SkillPool.defaultLoadout())
                : o == null ? SkillPool.defaultLoadout(b.character()) : o.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.loadoutWithUlt(b.character())).orElse(SkillPool.defaultLoadout(b.character()));
        Skill sk = slot < 0 ? DEVIL_UNLEASHED : botSkill(b, loadout, slot);
        return sk != null && castAt(b, sk, target);
    }

    /**
     * (Defense mode) a statue of a show character uses one of its skills on this target: its character's default skills,
     * at the levels its player raised it to (statLevels: speed, attack, defense). True if one went off.
     */
    public static boolean statueSkill(PartyBotEntity b, LivingEntity target, int[] statLevels) {
        if (b.character() == CharacterType.YOU || b.character() == CharacterType.NONE) return false;
        int slot = b.getRandom().nextInt(4);
        Skill s = botSkill(b, SkillPool.defaultLoadout(b.character()), slot);
        if (s == null || BotPassives.blockedInSlot(b, s)) return false;
        FakePlayer f = fake(b);
        f.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> { for (int i = 0; i < 3; i++) d.statLevel[i] = statLevels != null && i < statLevels.length ? statLevels[i] : 0; });
        return castAt(b, s, target);
    }

    /** A support skill (Kaeru's Fox Heal) used facing someone: true if it went off (its body animation plays, as with trySkill). */
    static boolean castAt(PartyBotEntity b, Skill skill, LivingEntity at) {
        FakePlayer f = fake(b);
        Vec3 d = at.getBoundingBox().getCenter().subtract(b.getEyePosition());
        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90F), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        f.moveTo(b.getX(), b.getY(), b.getZ(), yaw, pitch);
        f.setYHeadRot(yaw);
        f.setOnGround(b.onGround());
        ANIM_SENT.remove(b.getUUID());
        boolean used = standInUse(b, f, skill);
        if (used) {
            com.xenowarriors.skill.SkillLevels.used(b, skill);
            b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            Integer gen = com.xenowarriors.network.SkillAnimPacket.GENERIC.get(skill.getId());
            if (gen != null) ModNetwork.sendToTrackingAndSelf(new com.xenowarriors.network.SkillAnimPacket(f.getId(), gen, !b.onGround()), f);
            if (ANIM_SENT.remove(b.getUUID()) == null) com.xenowarriors.anim.Poses.play(b, com.xenowarriors.anim.Poses.KA_BREAK, 10);
        }
        return used;
    }

    /** The stand-in uses the skill. It mirrors the bot's state first, so what the skill does to its user lands on the bot (see toBot). */
    private static boolean standInUse(PartyBotEntity b, FakePlayer f, Skill skill) {
        f.removeAllEffects();
        f.setDeltaMovement(Vec3.ZERO);
        f.setHealth(Math.max(1F, f.getMaxHealth() * b.getHealth() / b.getMaxHealth()));
        float h0 = f.getHealth();
        Vec3 at0 = f.position();
        boolean used;
        try { used = com.xenowarriors.combat.SkillContext.callSkill(f, skill.getId(), () -> skill.use(f)); } catch (Throwable t) { used = false; }
        toBot(b, f, h0, at0);
        return used;
    }

    /** (tests) the bot uses this skill through its stand-in, standing where it is. */
    public static boolean useForTest(PartyBotEntity b, Skill skill) {
        FakePlayer f = fake(b);
        f.moveTo(b.getX(), b.getY(), b.getZ(), b.getYRot(), b.getXRot());   // (its own facing; 0 pitch unless a test tilts it)
        return standInUse(b, f, skill);
    }

    /**
     * A skill's effect on its own user (a self-buff or its cost, a heal, a dash or a blink) went to the stand-in, which
     * never ticks or moves: hand it to the bot. Effects move over (the stand-in keeps none - they'd never wear off on it),
     * health changes carry over as a share of max health, a push becomes the bot's, and a teleport moves the bot.
     */
    private static void toBot(PartyBotEntity b, FakePlayer f, float h0, Vec3 at0) {
        try {
            for (net.minecraft.world.effect.MobEffectInstance e : new ArrayList<>(f.getActiveEffects())) b.addEffect(new net.minecraft.world.effect.MobEffectInstance(e));
            f.removeAllEffects();
            float dh = f.getHealth() - h0;
            if (Math.abs(dh) > 0.01F && b.isAlive()) b.setHealth(Math.max(1F, Math.min(b.getMaxHealth(), b.getHealth() + dh / f.getMaxHealth() * b.getMaxHealth())));
            Vec3 v = f.getDeltaMovement();
            if (v.lengthSqr() > 1.0E-4) { b.setDeltaMovement(b.getDeltaMovement().add(v)); b.hurtMarked = true; f.setDeltaMovement(Vec3.ZERO); }
            if (f.level() == b.level() && f.position().distanceToSqr(at0) > 1.0 && f.position().distanceToSqr(at0) < 64 * 64) b.teleportTo(f.getX(), f.getY(), f.getZ());
        } catch (Throwable ignored) {}
    }

    // ---------------------------------------------------------------- mining mode

    public static boolean isOre(BlockState s) {
        return s.is(Tags.Blocks.ORES) || s.is(com.xenowarriors.sky.ModBlocks.SKY_ORE.get()) || s.is(com.xenowarriors.sky.ModBlocks.DATA_ORE.get())
                || com.xenowarriors.compat.VeinMinerOres.ore(s.getBlock());          // (Kingdom Keys' / Re:Mind's ores too - Blazing, Frost, Lucid... - and ours)
    }

    static BlockPos findOre(PartyBotEntity b, ServerPlayer o) {
        boolean ultima = b.character() == CharacterType.ULTIMA;
        BlockPos c = o.blockPosition(), best = null, taken = null;
        double bd = 1e9, td = 1e9;
        List<BlockPos> others = othersDigging(b);                              // (spread out: each to its own ore - a shared one only when it's all there is)
        List<Long> seen = new ArrayList<>(); List<Integer> kinds = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-10, -6, -10), c.offset(10, 6, 10))) {
            BlockState s = b.level().getBlockState(p);
            if (s.is(com.xenowarriors.sky.ModBlocks.CORRUPTED_ORE.get())) { if (ultima) return null; continue; }   // Data Sense can't read it
            if (!isOre(s)) continue;
            if (exposed(b, p) && !b.unreachable(p) && com.xenowarriors.stats.HandMining.botCanHarvest(b, s)) {   // (buried ore it can't get to, or can't get anything out of, isn't a target)
                double dd = p.distSqr(b.blockPosition()), pen = crowd(p, others, 4);
                if (pen < 0) { if (dd < td) { td = dd; taken = p.immutable(); } }
                else if (dd + pen < bd) { bd = dd + pen; best = p.immutable(); }
            }
            seen.add(p.asLong()); kinds.add(s.is(com.xenowarriors.sky.ModBlocks.DATA_ORE.get()) ? 4 : s.is(Tags.Blocks.ORES_DIAMOND) || s.is(Tags.Blocks.ORES_EMERALD) ? 3 : s.is(Tags.Blocks.ORES_GOLD) ? 1 : 0);
        }
        if (!seen.isEmpty() && b.tickCount % 200 < 20)                       // shows you the ore it senses
            ModNetwork.sendToPlayer(new com.xenowarriors.network.DataSensedPacket(new int[0], seen.stream().mapToLong(Long::longValue).toArray(),
                    kinds.stream().mapToInt(Integer::intValue).toArray(), 200, false), o);
        return best != null ? best : taken;
    }

    /** (For tests) the ore it would pick now, and whether a block counts as open to the air. */
    public static BlockPos findOreForTest(PartyBotEntity b, ServerPlayer o) { return findOre(b, o); }
    public static boolean exposedForTest(PartyBotEntity b, BlockPos p) { return exposed(b, p); }

    /** Open to the air on some side (in a cave, a cliff, a hillside): somewhere a bot can stand next to it. */
    static boolean exposed(PartyBotEntity b, BlockPos p) {
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values())
            if (!b.level().getBlockState(p.relative(d)).isSolidRender(b.level(), p.relative(d))) return true;
        return false;
    }

    static void mine(PartyBotEntity b, BlockPos pos) {
        ServerLevel s = (ServerLevel) b.level();
        BlockState st = s.getBlockState(pos);
        if (!isOre(st) || !com.xenowarriors.modes.ModeRules.canGrief(s) || com.xenowarriors.gov.ArenaProtect.protectedAt(s, pos) || !com.xenowarriors.home.HomeBases.botMay(b, s, pos)) return;   // (not in someone else's base)
        ItemStack tool = com.xenowarriors.stats.HandMining.botTool(b, st);   // (its own pickaxe - Fortune and all - or its bare hands at its Mining level's pickaxe-tier)
        List<ItemStack> drops = tool.isEmpty() && st.requiresCorrectToolForDrops() ? List.of() : Block.getDrops(st, s, pos, s.getBlockEntity(pos), b, tool);
        com.xenowarriors.npc.rebuild.VillageRebuild.playerDug(s, pos);       // (its owner's dig: a village won't put it back)
        s.destroyBlock(pos, false, b);
        for (ItemStack d : drops) {
            ItemStack left = b.inventory.addItem(d);
            if (!left.isEmpty()) { Block.popResource(s, pos, left); notifyFull(b); }
        }
        addXp(b, Stat.SPEED, 2F);
    }

    static void notifyFull(PartyBotEntity b) {
        ServerPlayer o = b.owner();
        if (o == null || b.tickCount - b.fullNotice < 400) return;
        b.fullNotice = b.tickCount;
        o.displayClientMessage(Component.literal("").append(b.label()).append("'s inventory is full!").withStyle(ChatFormatting.YELLOW), false);
    }

    /** Pets' bags too. */
    public static void notifyPetFull(Entity pet, ServerPlayer o) {
        long now = o.level().getGameTime();
        if (now - pet.getPersistentData().getLong("xw_full_notice") < 400) return;
        pet.getPersistentData().putLong("xw_full_notice", now);
        o.displayClientMessage(Component.literal(pet.getDisplayName().getString() + "'s bag is full!").withStyle(ChatFormatting.YELLOW), false);
    }

    // ---------------------------------------------------------------- going down

    static void downed(PartyBotEntity b) {
        OffDuty.downed(b);                                                       // (downed a lot: it rests afterwards)
        ServerPlayer o = b.owner();
        if (o != null) o.displayClientMessage(Component.literal("").append(b.label()).append(" is down! Stand in their circle for 2 seconds to revive them (30s)").withStyle(ChatFormatting.RED), false);
        b.level().playSound(null, b.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1F, 0.6F);
    }

    /** (Tests) runs out its downed timer now. */
    public static void bleedOutForTest(PartyBotEntity b) { bleedOut(b); }

    /** A downed bot whose chunk left the world (its owner went far): its things go home and it recovers, as from a bleed-out (no world changes: called as it leaves). */
    static void strandedDown(PartyBotEntity b) {
        ServerPlayer o = b.owner();
        if (o != null) {
            o.getPersistentData().putLong(REJOIN + b.charKey(), o.level().getGameTime() + REJOIN_COOLDOWN);
            o.displayClientMessage(Component.literal("").append(b.label()).append(" was left behind while down and went home to recover (5 min). They keep all their things.").withStyle(ChatFormatting.GRAY), false);
        }
        checkIn(b, o);
    }

    static void bleedOut(PartyBotEntity b) {
        if (b.storyAlly()) { forgetFake(b.getUUID()); b.discard(); return; }   // (a story mission's ally: out of this fight - your own bot of them isn't affected)
        ServerPlayer o = b.owner();
        if (o != null) {
            o.getPersistentData().putLong(REJOIN + b.charKey(), o.level().getGameTime() + REJOIN_COOLDOWN);
            o.displayClientMessage(Component.literal("").append(b.label()).append(" wasn't revived and left the party to recover (5 min). They keep all their things.").withStyle(ChatFormatting.GRAY), false);
            if (b.journey()) for (int i = 0; i < b.inventory.getContainerSize(); i++) { ItemStack it = b.inventory.removeItemNoUpdate(i); if (!it.isEmpty() && !o.getInventory().add(it)) o.drop(it, false); }   // (a Journey teammate's finds come to you)
            else checkIn(b, o);                                                   // (their things wait in their own save)
        } else checkIn(b, null);                                                  // (owner away: kept for when they're back)
        forgetFake(b.getUUID());
        b.discard();
        if (o != null && !b.journey()) com.xenowarriors.party.PartySwap.botLost(o, b.character());   // (Party Swap on: someone else comes in)
    }

    // ---------------------------------------------------------------- sparring (party PvP XP)

    static void sparOver(PartyBotEntity b, boolean botWon) {
        b.setSparring(false);
        b.setHealth(Math.max(b.getHealth(), b.getMaxHealth() * 0.5F));
        ServerPlayer o = b.owner();
        if (o == null) return;
        o.displayClientMessage(Component.literal(botWon ? "" : "You beat ").append(b.label()).append(botWon ? " wins the spar!" : " in a spar!").withStyle(ChatFormatting.GOLD), false);
        sparReward(o, b.botLevel(), !botWon);
    }

    /** Sparring a party member (bot or player): good XP, more against someone stronger - big XP only once per 30 min (not shown). */
    public static void sparReward(ServerPlayer p, int otherLevel, boolean won) {
        long now = p.level().getGameTime();
        boolean big = now - p.getPersistentData().getLong(SPAR_LAST) >= SPAR_XP_COOLDOWN;
        int my = com.xenowarriors.stats.Stats.characterLevel(p);
        float mult = (big ? 1F : 0.1F) * (won ? 1F : 0.6F) * Math.max(0.5F, Math.min(4F, 1F + (otherLevel - my) / 10F));
        if (big) p.getPersistentData().putLong(SPAR_LAST, now);
        long left = SPAR_XP_COOLDOWN - (now - p.getPersistentData().getLong(SPAR_LAST));
        p.displayClientMessage(big ? Component.literal("Spar XP boost! (one every 30 minutes)").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                : Component.literal("Next spar XP boost in " + Math.max(1, left / 1200) + " min").withStyle(ChatFormatting.GRAY), false);
        float tp = BotSpar.tp(p, won, big);                                       // (with DragonMineZ: Dragon Ball TP too)
        if (tp >= 1) com.xenowarriors.compat.DmzTpRewards.give(p, Math.round(tp), "spar");
        for (Stat s : Stat.values()) {
            int lv = com.xenowarriors.stats.Stats.level(p, s);
            com.xenowarriors.stats.Stats.addXp(p, s, s.needed(lv) * 0.8F * mult);
        }
    }

    // ---------------------------------------------------------------- right-click menu actions

    public static void interact(PartyBotEntity b, ServerPlayer p) {
        if (b.journey()) return;
        if (!p.getUUID().equals(b.ownerId()) && !(b.ownerId() != null && Parties.sameParty(p.getUUID(), b.ownerId()))) return;
        if (b.downed()) {
            p.displayClientMessage(Component.literal("Stand in the circle for 2 seconds to revive them").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!p.getUUID().equals(b.ownerId())) return;
        List<String> names = new ArrayList<>(); List<Integer> ids = new ArrayList<>();
        for (LivingEntity pet : petsFor(p, b.character())) { names.add(pet.getDisplayName().getString()); ids.add(pet.getId()); }
        b.holdFor(p);                                                           // (it stands still while you talk to it)
        ModNetwork.sendToPlayer(new com.xenowarriors.network.OpenBotMenuPacket(b.getId(), b.charKey(), b.mode(), b.botLevel(), b.canFly(),
                names.toArray(new String[0]), ids.stream().mapToInt(Integer::intValue).toArray(), hasRadar(b), OffDuty.hasPod(b),
                com.xenowarriors.race.RebringerBlood.isRebringer(p)), p);          // (a Rebringer of yours: a "Take their blood" button)
    }

    /** The owner's pets that belong to this character (Mikiko's foxes, Rhalix's winged companions). */
    static List<LivingEntity> petsFor(ServerPlayer p, CharacterType t) {
        List<LivingEntity> out = new ArrayList<>();
        p.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> {
            ListTag tags = t == CharacterType.MIKIKO ? d.pets : t == CharacterType.RHALIX ? d.wingPets : new ListTag();
            for (int i = 0; i < tags.size(); i++) {
                CompoundTag rec = tags.getCompound(i);
                if (!rec.hasUUID("uuid") || rec.getBoolean("dead")) continue;
                if (p.serverLevel().getEntity(rec.getUUID("uuid")) instanceof LivingEntity le && le.isAlive()) out.add(le);
            }
        });
        return out;
    }

    public static final int ACT_INVENTORY = 0, ACT_SUMMON_PET = 1, ACT_FLY = 2, ACT_SPAR = 3, ACT_MODE = 4, ACT_DISMISS = 5, ACT_MENU = 6, ACT_CARRY = 7, ACT_DMZ = 8, ACT_FUSE = 9, ACT_OUTFIT = 10, ACT_RADAR = 11,
            /** arg 1: its menu's open (it holds still), 0: closed (to the server); -1: you're kicked out of its menu (to you) */
            ACT_HOLD = 12,
            /** ask it for its next side mission (StorySides) */
            ACT_SIDE = 13,
            /** ask it for its character's armor and outfits (you.CharacterGear) */
            ACT_GEAR = 14,
            /** ask it for its weapon (bond 100; not Rhalix or Mikiko - BondWeapons) */
            ACT_WEAPON = 15,
            /** off to another planet in its Saiyan Space Pod (OffDuty.sendToSpace) */
            ACT_POD = 16,
            /** a Rebringer you made takes their blood (RebringerBlood.take - the menu asked "sure?" first) */
            ACT_BLOOD = 17,
            /** (Kingdom Keys) send them on an errand: materials and Munny. */
            ACT_ERRAND = 18;

    /** Carries a Dragon Radar (DragonMineZ): its menu can send it off to find the Dragon Balls. */
    public static boolean hasRadar(PartyBotEntity b) {
        for (int i = 0; i < b.inventory.getContainerSize(); i++) if (com.xenowarriors.compat.DmzBotRadar.isRadar(b.inventory.getItem(i))) return true;
        return com.xenowarriors.compat.DmzBotRadar.isRadar(b.getMainHandItem()) || com.xenowarriors.compat.DmzBotRadar.isRadar(b.getOffhandItem());
    }

    /** A bot wears the outfit you last had on that character (one outfit per character, played or as a bot). */
    public static void dress(PartyBotEntity b, ServerPlayer owner) {
        if (owner == null || b.possessed()) return;                            // (story: a possessed body keeps the story's look)
        owner.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> b.setOutfit(d.outfitOf(b.character())));
    }

    /** Changes a bot's outfit from its menu - and that character's outfit for when you play them too. */
    public static boolean setOutfit(ServerPlayer p, PartyBotEntity b, int o) {
        CharacterType t = b.character();
        o = Math.max(0, Math.min(t.outfitNames().length - 1, o));
        int season = t.outfitSeason(o);
        if (!com.xenowarriors.character.Seasons.unlocked(p.server, season)) {
            p.displayClientMessage(Component.literal("Season " + season + " outfit - locked until /xeno season unlock " + season).withStyle(ChatFormatting.RED), true);
            return false;
        }
        int fo = o;
        p.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.setOutfitOf(t, fo));
        b.setOutfit(o);
        p.displayClientMessage(Component.literal("").append(b.label()).append(" changes into: " + t.outfitNames()[o]).withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    public static void action(ServerPlayer p, int botId, int action, int arg) {
        if (!(p.serverLevel().getEntity(botId) instanceof PartyBotEntity b) || !p.getUUID().equals(b.ownerId()) || b.distanceToSqr(p) > 32 * 32) return;
        if (b.journey()) { p.displayClientMessage(Component.literal("Journey teammates just fight - no menu in battle").withStyle(ChatFormatting.GRAY), true); return; }
        switch (action) {
            case ACT_HOLD -> { if (arg > 0) b.holdFor(p); else b.releaseFrom(p); }
            case ACT_INVENTORY -> openBag(p, b);
            case ACT_CARRY -> {                                                   // Rhalix picks them up and flies them
                if (!com.xenowarriors.character.RhalixWings.out(p) || !com.xenowarriors.character.RhalixFlight.winged(p)) { p.displayClientMessage(Component.literal("You need your wings out to carry someone").withStyle(ChatFormatting.GRAY), true); return; }
                b.startRiding(p, true);
                p.displayClientMessage(Component.literal("Carrying ").append(b.label()).append(" - land to set them down").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            case ACT_SUMMON_PET -> {
                if (p.serverLevel().getEntity(arg) instanceof net.minecraft.world.entity.Mob pet && Parties.petOwner(pet) != null && Parties.petOwner(pet).equals(p.getUUID())) {
                    com.xenowarriors.wing.WingPets.teleportNear(pet, b);
                    p.displayClientMessage(Component.literal(pet.getDisplayName().getString() + " comes to ").append(b.label()).withStyle(ChatFormatting.AQUA), true);
                }
            }
            case ACT_FLY -> {
                if (!b.canFly()) { p.displayClientMessage(Component.literal("").append(b.label()).append(" can't fly").withStyle(ChatFormatting.GRAY), true); return; }
                p.startRiding(b, true);
                p.displayClientMessage(Component.literal("Holding ").append(b.label()).append("'s hand - look to steer, sneak to let go").withStyle(ChatFormatting.AQUA), true);
            }
            case ACT_SPAR -> {
                b.setSparring(true);
                b.setTarget(p);
                p.displayClientMessage(Component.literal("Spar with ").append(b.label()).append("! (nobody dies)").withStyle(ChatFormatting.GOLD), true);
            }
            case ACT_OUTFIT -> setOutfit(p, b, arg);
            case ACT_RADAR -> p.displayClientMessage(Component.literal(OffDuty.sendSearching(p, b)).withStyle(ChatFormatting.GOLD), false);
            case ACT_BLOOD -> com.xenowarriors.race.RebringerBlood.take(p, b, true);
            case ACT_POD -> p.displayClientMessage(Component.literal(OffDuty.sendToSpace(p, b)).withStyle(ChatFormatting.GOLD), false);
            case ACT_ERRAND -> p.displayClientMessage(Component.literal(OffDuty.sendOnErrand(p, b)).withStyle(ChatFormatting.GOLD), false);   // (you tell them to: they never ask any more)
            case ACT_MODE -> {
                b.setMode(arg);
                p.displayClientMessage(Component.literal("").append(b.label()).append(": " + PartyBotEntity.MODES[b.mode()] + " mode").withStyle(ChatFormatting.AQUA), true);
            }
            case ACT_DISMISS -> {
                checkIn(b, p);
                b.discard();
                p.displayClientMessage(Component.literal("").append(b.label()).append(" left the party (their things are kept for when you play them).").withStyle(ChatFormatting.GRAY), true);
            }
            case ACT_MENU -> interact(b, p);
            case ACT_DMZ -> {                                                     // (with DragonMineZ: its DMZ character's menu)
                if (com.xenowarriors.compat.DmzPerCharacter.beginView(p, b))
                    com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.BotDmzPacket(com.xenowarriors.network.BotDmzPacket.OPEN, b.label().getString()), p);
                else p.displayClientMessage(Component.literal("").append(b.label()).append("'s Dragon Ball character can't be opened right now").withStyle(ChatFormatting.GRAY), true);
            }
            case ACT_FUSE -> com.xenowarriors.compat.DmzFusion.fuse(p, b);      // (with DragonMineZ: Potara earrings in its bag, or it knows the Fusion Dance)
            case ACT_SIDE -> com.xenowarriors.story.StorySides.askBot(p, b);
            case ACT_GEAR -> com.xenowarriors.you.CharacterGear.ask(p, b);
            case ACT_WEAPON -> BondWeapons.ask(p, b);
            default -> {}
        }
    }

    // ---------------------------------------------------------------- events

    /** Bots go after what you hit, and what hits you. Their stand-in player's hits count as the bot's. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        Entity src = event.getSource().getEntity();
        PartyBotEntity bot = botOf(src);
        if (bot != null && friendly(bot, event.getEntity()) && !sparFoes(bot, event.getEntity())) { event.setCanceled(true); return; }
        if (bot == null && src instanceof ServerPlayer p && event.getEntity() instanceof PartyBotEntity b && friendly(b, p) && !sparFoes(b, p)) { event.setCanceled(true); return; }
        if (src instanceof ServerPlayer owner && !(event.getEntity() instanceof PartyBotEntity) && !(src instanceof FakePlayer)) {
            relay(owner, event.getEntity());                                     // (about half of them: see relay)
        }
        if (event.getEntity() instanceof ServerPlayer owner && src instanceof LivingEntity att && !(src instanceof FakePlayer)) {
            relay(owner, att);
        }
    }

    private static List<PartyBotEntity> botsNear(ServerPlayer p) {
        return p.level().getEntitiesOfClass(PartyBotEntity.class, p.getBoundingBox().inflate(48), b -> p.getUUID().equals(b.ownerId()));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        PartyBotEntity attacker = botOf(event.getSource().getEntity());
        if (attacker != null && attacker != event.getEntity() && !(event.getEntity() instanceof Player)) {
            ServerPlayer o = attacker.owner();
            if (o != null && o.isAlive()) event.getEntity().setLastHurtByPlayer(o);     // owner gets the XP orbs and drops
        }
        // party XP sharing: members near you get 30% of the Attack XP from your hits
        if (event.getSource().getEntity() instanceof ServerPlayer hitter && !(hitter instanceof FakePlayer) && !(event.getEntity() instanceof Player)
                && Parties.inParty(hitter) && !event.isCanceled()) {
            float xp = Math.min(event.getAmount(), event.getEntity().getHealth()) * 0.3F;
            for (ServerPlayer m : Parties.members(hitter)) {
                if (m != hitter && m.level() == hitter.level() && m.distanceToSqr(hitter) < 48 * 48) com.xenowarriors.stats.Stats.addXp(m, Stat.ATTACK, xp);
                for (PartyBotEntity mb : bots(m)) if (mb.level() == hitter.level() && mb.distanceToSqr(hitter) < 48 * 48) addXp(mb, Stat.ATTACK, xp);   // (bots share it like players)
            }
        }
        if (attacker != null && attacker != event.getEntity()) {
            float lvBonus = 1F + Stat.ATTACK.bonus(statLevel(attacker, Stat.ATTACK));   // (its character's own Attack level, the same bonus a player of it gets)
            if (event.getSource().getEntity() instanceof PartyBotEntity && !com.xenowarriors.ka.DmzKi.isKi(event.getSource().getDirectEntity())) event.setAmount(event.getAmount() * lvBonus);   // (its DMZ ki attacks hit as hard as its DMZ character, like skills)
            addXp(attacker, Stat.ATTACK, Math.min(event.getAmount(), event.getEntity().getHealth()));
        }
        if (event.getEntity() instanceof PartyBotEntity b && event.getSource().getEntity() instanceof LivingEntity src && src != b) {
            event.setAmount(event.getAmount() * (1F - Stat.DEFENSE.bonus(statLevel(b, Stat.DEFENSE))));   // its Defense level, like a player's
            addXp(b, Stat.DEFENSE, event.getAmount());
        }
        // sparring: the owner can't go below 1 HP - that's the bot's win
        if (event.getEntity() instanceof ServerPlayer p && attacker != null && BotSpar.inMatch(p) && sparFoes(attacker, p) && p.getHealth() - event.getAmount() < 2F) {
            event.setCanceled(true);                                              // (a 2v2: you're out of it - your side fights on)
            p.setHealth(Math.max(p.getHealth(), 2F));
            BotSpar.out(p);
            return;
        }
        if (event.getEntity() instanceof ServerPlayer p && attacker != null && attacker.sparringOwner() && p == attacker.owner() && p.getHealth() - event.getAmount() < 2F) {
            event.setCanceled(true);
            p.setHealth(Math.max(p.getHealth(), 2F));
            sparOver(attacker, true);
        }
    }

    /** Kills by a bot count for its owner (Collection, pet-style credit). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof FakePlayer) { event.setCanceled(true); return; }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        if (p.tickCount % 10 == 0) for (PartyBotEntity b : bots(p)) unboard(b, p);
        if (p.tickCount % 10 == 7) catchUp(p);
        // standing right by you when you get in (the follow goal only runs when they're further off): they hop in too
        if (p.tickCount % 10 == 5 && (p.getVehicle() instanceof com.xenowarriors.vehicle.VehicleEntity || p.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat))
            for (PartyBotEntity b : bots(p)) if (b.getTarget() == null && !b.isPassenger() && b.level() == p.level()) boardWith(b, p);
        // carried bots step down once Rhalix lands
        if (p.tickCount % 20 == 0 && p.onGround()) for (Entity pass : p.getPassengers()) if (pass instanceof PartyBotEntity b) {
            int t = b.getPersistentData().getInt("xw_landed") + 1;
            b.getPersistentData().putInt("xw_landed", t);
            if (t >= 2) { b.stopRiding(); b.getPersistentData().remove("xw_landed"); }
        }
    }

    /** Sneak + right-click a party member as Rhalix (wings out): pick them up and fly them. */
    @SubscribeEvent
    public static void onInteractPlayer(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(event.getTarget() instanceof ServerPlayer other) || !p.isShiftKeyDown()) return;
        if (ModCapabilities.getType(p) != CharacterType.RHALIX || !com.xenowarriors.character.RhalixWings.out(p) || !Parties.sameParty(p, other)) return;
        if (other.isPassenger()) return;
        other.startRiding(p, true);
        p.displayClientMessage(Component.literal("Carrying " + other.getName().getString()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        other.displayClientMessage(Component.literal(p.getName().getString() + " is carrying you - sneak to let go").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        ListTag list = new ListTag();
        for (PartyBotEntity b : bots(p)) {
            if (b.storyAlly()) { /* a copy of their gear for the mission: it goes with them */ }
            else if (b.journey()) for (int i = 0; i < b.inventory.getContainerSize(); i++) { ItemStack it = b.inventory.removeItemNoUpdate(i); p.getInventory().add(it); if (!it.isEmpty()) p.drop(it, false); }
            else if (!b.downed()) list.add(b.record());
            else checkIn(b, p);
            forgetFake(b.getUUID()); b.discard();
        }
        for (var it = LEFT_BEHIND.iterator(); it.hasNext(); ) { var e = it.next(); if (e.getKey().equals(p.getUUID())) { list.add(e.getValue()); it.remove(); } }   // (waiting ones too)
        p.getPersistentData().put(RECORDS, list);
        READY.remove(p.getUUID());                                               // (they're all in the logout records now: no snapshot beside them)
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.remove(LIVE_SNAPSHOT);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    /** What was waiting for offline owners when this world was last saved (BotLimbo) comes back. */
    @SubscribeEvent
    public static void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent event) { BotLimbo.restore(event.getServer()); }

    /** Bots still standing about for an owner who's gone (the 2 s before they'd step out) join the waiting list before the final save. */
    @SubscribeEvent
    public static void onServerStopping(net.minecraftforge.event.server.ServerStoppingEvent event) {
        for (var e : new ArrayList<>(LIVE.entrySet())) {
            if (event.getServer().getPlayerList().getPlayer(e.getKey()) != null) continue;   // (online owners: their logout keeps them)
            for (PartyBotEntity b : new ArrayList<>(e.getValue())) {
                if (b.isRemoved() || b.journey() || b.ownerId() == null) continue;
                LEFT_BEHIND.add(Map.entry(b.ownerId(), b.record()));
                forgetFake(b.getUUID()); b.discard();
            }
        }
    }

    /** Bots waiting for an offline owner belong to this world (saved with it, see BotLimbo): none turn up (doubled) in the next save opened (singleplayer). */
    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        LEFT_BEHIND.clear(); PENDING_HOME.clear(); ANIM_SENT.clear(); STRANDED.clear(); BotErrands.clear(); READY.clear();
    }

    /** The things of bots that went home while this owner was away, into their saves (taken off the list first: handed over once). */
    static int deliverPending(ServerPlayer p) {
        List<CompoundTag> home = PENDING_HOME.remove(p.getUUID());
        if (home == null) return 0;
        for (CompoundTag rec : home) homeFromRecord(p, rec);
        return home.size();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        deliverPending(p);                                                        // (bots that went home while you were away)
        ListTag list = p.getPersistentData().getList(RECORDS, 10);
        p.getPersistentData().remove(RECORDS);
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        ListTag crash = persisted.getList(LIVE_SNAPSHOT, 10);
        persisted.remove(LIVE_SNAPSHOT);                                          // (taken off before anything comes back: handed over once)
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        boolean already = !READY.add(p.getUUID());                                // (a second login event this run: its bots are still out)
        if (list.isEmpty() && !crash.isEmpty() && !already) {                    // no clean logout last time: the server went down with them out
            list = crash;
            XenoWarriors.LOGGER.info("XW bots: {}'s {} bot teammate(s) back from their save (the server stopped without a logout)", p.getGameProfile().getName(), crash.size());
        }
        // The logout list is newer than the world's waiting list (a player is saved as they log out, the world a little
        // later): a stopped server can leave an older copy of the same bot waiting there. One copy only - this one.
        Set<String> back = new HashSet<>();
        for (int i = 0; i < list.size(); i++) if (!list.getCompound(i).getBoolean("journey")) back.add(list.getCompound(i).getString("char"));
        int stale = 0;
        for (var it = LEFT_BEHIND.iterator(); it.hasNext(); ) { var e = it.next(); if (e.getKey().equals(p.getUUID()) && back.contains(e.getValue().getString("char"))) { it.remove(); stale++; } }
        if (stale > 0) XenoWarriors.LOGGER.info("XW bots: dropped {} older waiting copy(ies) of {}'s bots", stale, p.getGameProfile().getName());
        for (int i = 0; i < list.size(); i++) restore(p, list.getCompound(i));
        snapshot(p);
        if (!com.xenowarriors.journey.Journey.inLobbyOrRun(p)) unstash(p);      // (a Journey that ended while they were away)
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !com.xenowarriors.journey.Journey.inLobbyOrRun(p))
            com.xenowarriors.skill.ServerScheduler.later(20, () -> { if (p.isAlive() && !com.xenowarriors.journey.Journey.inLobbyOrRun(p)) unstash(p); });
    }

    @SubscribeEvent
    public static void onChangeDim(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        for (PartyBotEntity b : bots(p)) { if (b.journey()) b.discard(); else if (canFollowTo(b.character(), p.level())) teleportNear(b, p); }   // (Journey teammates stay; only Kaeru goes into the Hekublade)
        if (p.level().dimension() != com.xenowarriors.mikiko.HekubladeRealm.KEY) {   // back from the blade: the ones who waited come over
            List<Map.Entry<UUID, CompoundTag>> waiting = new ArrayList<>();
            for (var e : LEFT_BEHIND) if (e.getKey().equals(p.getUUID())) waiting.add(e);
            LEFT_BEHIND.removeAll(waiting);
            for (var e : waiting) {
                if (bots(p).stream().noneMatch(b -> b.charKey().equals(e.getValue().getString("char")))) spawn(p, com.xenowarriors.character.PlayerCharacter.typeOfKey(e.getValue().getString("char")), e.getValue());
                else homeFromRecord(p, e.getValue());                               // (already back another way: its things go home)
            }
        }
    }

    /** Boss drops are split between the party members who were there. */
    @SubscribeEvent
    public static void onDrops(net.minecraftforge.event.entity.living.LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        boolean boss = dead instanceof com.xenowarriors.corrupted.CSoulBossEntity || dead.getPersistentData().getBoolean("xw_boss");
        if (!boss || dead.level().isClientSide) return;
        ServerPlayer killer = event.getSource().getEntity() instanceof ServerPlayer sp && !(sp instanceof FakePlayer) ? sp : null;
        PartyBotEntity bk = botOf(event.getSource().getEntity());
        if (killer == null && bk != null) killer = bk.owner();
        if (killer == null) return;
        List<ServerPlayer> share = new ArrayList<>();
        for (ServerPlayer m : Parties.members(killer)) if (m.level() == dead.level() && m.distanceToSqr(dead) < 64 * 64) share.add(m);
        if (share.size() < 2) return;
        int i = 0;
        for (var it : event.getDrops()) {
            ServerPlayer to = share.get(i++ % share.size());
            ItemStack st = it.getItem().copy();
            if (!to.getInventory().add(st)) to.drop(st, false);
            to.displayClientMessage(Component.literal("Boss loot: ").append(it.getItem().getHoverName()).withStyle(ChatFormatting.GOLD), false);
        }
        event.getDrops().clear();
    }
}
