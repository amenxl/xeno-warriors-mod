package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/**
 * With DragonMineZ, help with its missions:
 * <ul>
 *   <li>A mission that wants you to defeat something that never turns up by itself (a story fighter - DragonMineZ's
 *       saga characters - on an objective DragonMineZ doesn't spawn for you): a few seconds after the objective is
 *       up, the ones still needed are summoned near you (once per objective), tagged so they count for it.</li>
 *   <li>A mission that wants items: while you still need them, every hostile mob you (or your bot) kill has a 30%
 *       chance to drop one of them.</li>
 * </ul>
 * Reflection against DragonMineZ 2.1.x; nothing happens without it.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DmzQuestHelp {
    private DmzQuestHelp() {}

    public static float ITEM_CHANCE = 0.30F;
    private static final String SUMMONED = "xw_dmz_qsum";
    private static Boolean loaded;
    private static boolean broken;
    private static Class<?> sagaEntity, killObj, itemObj, deliverObj;
    private static final Map<EntityType<?>, Boolean> STORY_ONLY = new HashMap<>();

    /** (For the tests) what happened, newest last. */
    public static final List<String> LOG = Collections.synchronizedList(new ArrayList<>());
    public static int itemRolls, itemDrops;

    private static void note(String s) {
        if (LOG.size() > 60) LOG.remove(0);
        LOG.add(s);
        com.xenowarriors.util.Dev.log("XW dmz quests: {}", s);
    }

    private static boolean ready() {
        if (loaded == null) loaded = ModList.get() != null && ModList.get().isLoaded("dragonminez");
        if (!loaded || broken) return false;
        if (killObj != null) return true;
        try {
            sagaEntity = Class.forName("com.dragonminez.common.init.entities.sagas.DBSagasEntity");
            itemObj = Class.forName("com.dragonminez.common.quest.objectives.ItemObjective");
            try { deliverObj = Class.forName("com.dragonminez.common.quest.objectives.DeliverObjective"); } catch (Throwable ignored) {}   // (hand someone an item: Korin's water bucket...)
            killObj = Class.forName("com.dragonminez.common.quest.objectives.KillObjective");
            return true;
        } catch (Throwable t) {
            broken = true;
            XenoWarriors.LOGGER.warn("DragonMineZ mission help off (its API changed?)", t);
            return false;
        }
    }

    private static Object m(Object o, String name, Object... args) throws Exception {
        for (var mm : o.getClass().getMethods())
            if (mm.getName().equals(name) && mm.getParameterCount() == args.length) return mm.invoke(o, args);
        throw new NoSuchMethodException(name);
    }

    /** One objective still to do on an accepted mission. */
    record Open(String key, int index, Object quest, Object objective, int progress, int required) {}

    /** The objectives of the player's accepted missions that are up now (unlocked) and not done yet. */
    static List<Open> open(ServerPlayer p) {
        List<Open> out = new ArrayList<>();
        Object data = DmzPerCharacter.live(p);
        if (data == null || !ready() || DmzPerCharacter.viewing(p) != null) return out;
        try {
            Object pqd = m(data, "getPlayerQuestData");
            @SuppressWarnings("unchecked") Set<String> ids = new HashSet<>((Set<String>) m(pqd, "getAcceptedQuestIds"));
            Class<?> service = Class.forName("com.dragonminez.common.quest.QuestService");
            for (String key : ids) {
                if (!"ACCEPTED".equals(String.valueOf(m(pqd, "getQuestStatus", key)))) continue;
                Object rq = service.getMethod("resolveQuest", String.class).invoke(null, key);
                if (rq == null) continue;
                Object q = m(rq, "quest");
                if (q == null) continue;
                List<?> objs = (List<?>) m(q, "getObjectives");
                boolean parallel = (Boolean) m(q, "isParallelObjectives");
                boolean earlierOpen = false;
                for (int i = 0; i < objs.size(); i++) {
                    int prog = (Integer) m(pqd, "getObjectiveProgress", key, i);
                    int req = (Integer) m(q, "getObjectiveRequired", pqd, key, i);
                    boolean done = prog >= req;
                    if (!done && (parallel || !earlierOpen)) out.add(new Open(key, i, q, objs.get(i), prog, req));
                    if (!done) earlierOpen = true;
                }
            }
        } catch (Throwable t) {
            broken = true;
            XenoWarriors.LOGGER.warn("DragonMineZ mission help off (reading missions failed)", t);
        }
        return out;
    }

    /** Never spawns by itself: one of DragonMineZ's story (saga) fighters. */
    static boolean storyOnly(ServerLevel level, EntityType<?> type) {
        return STORY_ONLY.computeIfAbsent(type, t -> {
            try {
                var e = t.create(level);
                boolean s = e != null && sagaEntity.isInstance(e);
                if (e != null) e.discard();
                return s;
            } catch (Throwable ex) { return false; }
        });
    }

    // ------------------------------------------------------------------ summoning story enemies

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 40 != 17 || !ready()) return;
        if (p.isSpectator() || com.xenowarriors.modes.ModeRules.arena(p.level())) return;
        for (Open o : open(p)) {
            try {
                if (!killObj.isInstance(o.objective)) continue;
                Target t = target(p, o.objective);
                if (t == null) continue;
                EntityType<?> type = t.type();
                CompoundTag done = summoned(p);
                String id = o.key + "#" + o.index;
                long now = p.server.overworld().getGameTime();
                if (done.contains(id)) {                                        // summoned before: again only if they were all lost (despawned, killed by
                    long at = done.getLong(id);                                 // something else, never arrived) - or the objective could never be finished
                    if (now >= at && now - at < (t.biome() ? ARRIVAL_TICKS + BIOME_RESUMMON_TICKS : RESUMMON_TICKS)) continue;   // (a group takes up to ARRIVAL_TICKS to all turn up)
                    if (p.level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL || alive(p, o.key, o.index) > 0) continue;
                    note((t.biome() ? "the last ones for " : "the summons for ") + id + (t.biome() ? " are gone - more come" : " were lost - summoning again"));
                }
                done.putLong(id, now);
                int n = Math.max(1, Math.min(5, o.required - o.progress));
                double hp = ((Number) m(o.objective, "getHealth")).doubleValue();
                DmzNews.self(p, "Mission target", (t.biome() ? Component.literal("Your mission's targets don't live around here, so they came to you: ").append(type.getDescription())
                        : Component.literal("Your mission's target has sensed your ki... ").append(type.getDescription()).append(" is coming!")).withStyle(ChatFormatting.GOLD));
                note("summoning " + n + " x " + ForgeRegistries.ENTITY_TYPES.getKey(type) + " for " + id + " (" + o.progress + "/" + o.required + ") near " + p.getGameProfile().getName()
                        + (t.biome() ? " (they only live in other biomes)" : ""));
                for (int k = 0; k < n; k++) {
                    int idx = o.index; String key = o.key;
                    com.xenowarriors.skill.ServerScheduler.later(100 + k * 30, () -> summon(p, type, key, idx, hp));
                }
            } catch (Throwable t) { XenoWarriors.LOGGER.warn("DragonMineZ mission summon failed", t); }
        }
    }

    /** How long after summoning an objective's enemies before they may be summoned again (if all of them are gone). */
    public static int RESUMMON_TICKS = 20 * 90;
    /** The same for enemies that came because they don't live in your biome (the next group once the last is gone). */
    public static int BIOME_RESUMMON_TICKS = 20 * 10;
    /** The last of a group (up to 5, one every 1.5 s after 5 s) is here this long after it was called. */
    public static final int ARRIVAL_TICKS = 100 + 4 * 30 + 20;

    /** What to summon for a kill objective: {@code biome} = it lives only in other biomes (missionsIgnoreBiomes); else a story fighter. */
    record Target(EntityType<?> type, boolean biome) {}

    /**
     * A "defeat N" objective whose enemies won't turn up where you are by themselves (null: they will, or DragonMineZ
     * summons them itself): one of DragonMineZ's story fighters (they never spawn naturally), or - missionsIgnoreBiomes -
     * a kind that spawns naturally only in other biomes than the one you're in (bandits in deserts, Red Ribbon
     * robots in rocky land, Frieza's soldiers on Namek...). Ones that spawn by structures or events (blazes, iron
     * golems, pillagers, phantoms) aren't biome spawns, so they're left as they are.
     */
    static Target target(ServerPlayer p, Object objective) throws Exception {
        if (!"NATURAL".equals(String.valueOf(m(objective, "getSpawnMode")))) return null;   // (QUEST mode: DragonMineZ summons them itself)
        List<EntityType<?>> kinds = new ArrayList<>();
        if ((Boolean) m(objective, "isTag")) {
            String id = String.valueOf(m(objective, "getEntityId"));
            if (id.startsWith("#")) id = id.substring(1);
            var tags = ForgeRegistries.ENTITY_TYPES.tags();
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (tags != null && rl != null) for (EntityType<?> t : tags.getTag(tags.createTagKey(rl))) kinds.add(t);
        } else {
            EntityType<?> type = (EntityType<?>) m(objective, "resolveEntityType");
            if (type == null) return null;
            if (storyOnly(p.serverLevel(), type)) return new Target(type, false);
            kinds.add(type);
        }
        if (kinds.isEmpty() || !com.xenowarriors.XwConfig.get(com.xenowarriors.XwConfig.DMZ_MISSIONS_IGNORE_BIOMES)) return null;
        var here = p.serverLevel().getBiome(p.blockPosition()).value().getMobSettings();
        EntityType<?> elsewhere = null;
        for (EntityType<?> t : kinds) {
            if (spawnsIn(here, t)) return null;                                  // (they can turn up right here)
            if (elsewhere == null && spawnsSomewhere(p.server, t)) elsewhere = t;
        }
        return elsewhere == null ? null : new Target(elsewhere, true);
    }

    private static boolean spawnsIn(net.minecraft.world.level.biome.MobSpawnSettings s, EntityType<?> type) {
        for (net.minecraft.world.entity.MobCategory c : net.minecraft.world.entity.MobCategory.values())
            for (var d : s.getMobs(c).unwrap()) if (d.type == type) return true;
        return false;
    }

    private static final Map<EntityType<?>, Boolean> SPAWNS_SOMEWHERE = new HashMap<>();
    private static java.lang.ref.WeakReference<net.minecraft.server.MinecraftServer> spawnsFor = new java.lang.ref.WeakReference<>(null);

    /** Does this kind spawn naturally in any biome of this world (any dimension)? */
    static boolean spawnsSomewhere(net.minecraft.server.MinecraftServer server, EntityType<?> type) {
        if (spawnsFor.get() != server) { SPAWNS_SOMEWHERE.clear(); spawnsFor = new java.lang.ref.WeakReference<>(server); }
        return SPAWNS_SOMEWHERE.computeIfAbsent(type, t -> {
            for (var b : server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME)) if (spawnsIn(b.getMobSettings(), t)) return true;
            return false;
        });
    }

    /** This player's summons for this objective still about (in their world, within 160 blocks). */
    static int alive(ServerPlayer p, String key, int index) {
        String owner = p.getStringUUID();
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(160), e -> e.isAlive() && e.getPersistentData().getBoolean("xw_quest_summon")
                && key.equals(e.getPersistentData().getString("dmz_quest_key")) && e.getPersistentData().getInt("dmz_quest_objective_index") == index
                && owner.equals(e.getPersistentData().getString("dmz_quest_owner"))).size();
    }

    private static CompoundTag summoned(ServerPlayer p) {
        CompoundTag keep = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!keep.contains(SUMMONED)) keep.put(SUMMONED, new CompoundTag());
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, keep);
        return keep.getCompound(SUMMONED);
    }

    /** (For the tests) forget which objectives already had their enemies summoned. */
    public static void resetSummonedForTest(ServerPlayer p) { summoned(p).getAllKeys().clear(); p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).put(SUMMONED, new CompoundTag()); }

    /** A safe spot 6-12 blocks from the player: solid ground, room to stand. */
    public static BlockPos safeSpot(ServerPlayer p, EntityType<?> type) {
        ServerLevel l = p.serverLevel();
        var r = p.getRandom();
        for (int i = 0; i < 24; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 6 + r.nextDouble() * 6;
            int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - p.getY()) > 8) y = (int) Math.floor(p.getY());
            BlockPos at = new BlockPos(x, y, z);
            if (!l.getBlockState(at.below()).isSolid() || !l.getFluidState(at).isEmpty()) continue;
            if (l.noCollision(type.getAABB(x + 0.5, y, z + 0.5))) return at;
        }
        return null;
    }

    static LivingEntity summon(ServerPlayer p, EntityType<?> type, String key, int index, double hp) {
        if (!p.isAlive() || p.hasDisconnected()) return null;
        BlockPos at = safeSpot(p, type);
        if (at == null) at = p.blockPosition();
        var e = type.create(p.serverLevel());
        if (!(e instanceof LivingEntity le)) { if (e != null) e.discard(); return null; }
        le.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getRandom().nextFloat() * 360F, 0F);
        if (le instanceof Mob mob) {
            mob.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
            mob.setTarget(p);
            mob.setPersistenceRequired();
        }
        var tag = le.getPersistentData();                                        // (DragonMineZ counts it for this objective)
        tag.putString("dmz_quest_key", key);
        tag.putInt("dmz_quest_objective_index", index);
        tag.putString("dmz_quest_owner", p.getStringUUID());
        tag.putBoolean("xw_quest_summon", true);
        if (hp > 0 && le.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH) != null) {
            le.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(hp);
            le.setHealth((float) hp);
        }
        p.serverLevel().addFreshEntity(le);
        p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, le.getX(), le.getY() + 1, le.getZ(), 2, 0.3, 0.5, 0.3, 0);
        p.serverLevel().playSound(null, le.blockPosition(), net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER, net.minecraft.sounds.SoundSource.HOSTILE, 0.6F, 1.6F);
        note("summoned " + ForgeRegistries.ENTITY_TYPES.getKey(type) + " at " + at.toShortString() + " (" + String.format(Locale.ROOT, "%.1f", Math.sqrt(le.distanceToSqr(p))) + " blocks) hp " + le.getMaxHealth());
        return le;
    }

    // ------------------------------------------------------------------ item objectives

    /** item -> how many more the player needs, for their open item objectives. */
    public static Map<Item, Integer> needs(ServerPlayer p) {
        Map<Item, Integer> out = new LinkedHashMap<>();
        for (Open o : open(p)) {
            try {
                if (!itemObj.isInstance(o.objective) && (deliverObj == null || !deliverObj.isInstance(o.objective))) continue;   // (items to get, or to hand over)
                Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(String.valueOf(m(o.objective, "getItemId"))));
                if (it == null || it == net.minecraft.world.item.Items.AIR) continue;
                int have = 0;
                for (ItemStack s : p.getInventory().items) if (s.is(it)) have += s.getCount();
                for (ItemStack s : p.getInventory().offhand) if (s.is(it)) have += s.getCount();
                if (have < o.required) out.merge(it, o.required - have, Math::max);
            } catch (Throwable ignored) {}
        }
        return out;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onKill(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (e.isCanceled() || dead.level().isClientSide || dead instanceof Player || dead instanceof PartyBotEntity || !ready()) return;
        ServerPlayer p = e.getSource().getEntity() instanceof ServerPlayer sp && !(sp instanceof FakePlayer) ? sp : null;
        PartyBotEntity bot = null;
        if (p == null) {
            bot = DmzBots.killerBot(e.getSource().getEntity());
            if (bot != null) p = bot.owner();
        }
        if (p == null) return;
        // an enemy - or anything that was fighting you or your bot (a wolf, a sabertooth...), not a pet or a villager
        boolean foe = dead instanceof Enemy || (dead instanceof net.minecraft.world.entity.Mob m && m.getTarget() != null && (m.getTarget() == p || m.getTarget() == bot || m.getTarget() instanceof PartyBotEntity tb && tb.owner() == p));
        if (!foe || dead instanceof net.minecraft.world.entity.TamableAnimal ta && ta.isTame() || dead instanceof net.minecraft.world.entity.npc.Npc) return;
        Map<Item, Integer> need = needs(p);
        if (need.isEmpty()) return;
        itemRolls++;
        if (dead.getRandom().nextFloat() >= ITEM_CHANCE) return;
        List<Item> list = new ArrayList<>(need.keySet());
        Item it = list.get(dead.getRandom().nextInt(list.size()));
        dead.spawnAtLocation(new ItemStack(it));
        itemDrops++;
        note("mission item dropped: " + ForgeRegistries.ITEMS.getKey(it) + " from " + ForgeRegistries.ENTITY_TYPES.getKey(dead.getType()) + " (" + itemDrops + "/" + itemRolls + " kills)");
    }
}
