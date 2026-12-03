package com.xenowarriors.race;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.Race;
import com.xenowarriors.you.You;
import com.xenowarriors.you.YouSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Race passives (approved by the user, Dec 2026): every character of a race - the show's and the ones you make - gets
 * that race's passives, on top of their own (Rhalix has the same Skylander passives as a Skylander you made). Bots of a
 * race get the ones that fit a bot. A Rebringer also has the passives of the race whose blood they took (Kaeru: Fox Kin).
 *
 * Human: +10% EXP, 15% less damage under 30% health, skills level 20% faster. Modified Human: tougher (+4 toughness,
 * half knockback), combat stims under 40% health, Government agents leave them be. Skylander: Featherfall, +15% damage
 * in the air, Lunar / Solar from level 80. Artificial Skylander: Featherfall, self-repair. Demon Skylander: Featherfall,
 * Bloodthirst, stronger at night. Demon: fire / lava resistance, Bloodthirst, from level 300 weak mobs flee. Artificial
 * Demon: fire resistance, burning hits. Devil: fire / lava resistance, Devourer, Dread aura. Fox Kin: nimble (+10% speed,
 * dodges), keen nose (client), Fox Heal. Rebringer: +5% everything, Rebirth, borrowed blood. Seedling: photosynthesis,
 * rooted. You: distortion-proof, capture expert. Angel: holy light. Everyone with wings: Featherfall.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RacePassives {
    private RacePassives() {}

    // ------------------------------------------------------------------ who's what

    /** Their race (a You character's own, a show character's, a bot's character's). */
    public static Race race(LivingEntity e) {
        if (e instanceof Player p) return Race.of(p);
        if (e instanceof PartyBotEntity b) return Race.of(b.character());
        return null;
    }

    /** Every race whose passives they have: their own, and a Rebringer's borrowed blood (Kaeru: Fox Kin). */
    public static Set<Race> races(LivingEntity e) {
        Race r = race(e);
        if (r == null) return Set.of();
        Set<Race> s = EnumSet.of(r);
        CharacterType t = type(e);
        if (t == CharacterType.KAERU) s.add(Race.FOX_KIN);
        if (e instanceof Player p && t == CharacterType.YOU) {
            YouSlot y = You.slot(p);
            if (y != null && y.race == Race.REBRINGER && y.bloodRace() != null) s.add(y.bloodRace());
        }
        return s;
    }

    public static boolean has(LivingEntity e, Race r) { return races(e).contains(r); }

    private static CharacterType type(LivingEntity e) {
        if (e instanceof Player p) return ModCapabilities.getType(p);
        if (e instanceof PartyBotEntity b) return b.character();
        return null;
    }

    /** Their Character Level (a bot's own level). */
    public static int level(LivingEntity e) {
        if (e instanceof ServerPlayer p) return com.xenowarriors.stats.Stats.characterLevel(p);
        if (e instanceof PartyBotEntity b) return b.botLevel();
        return 0;
    }

    /** Has wings (Featherfall): winged show characters and races, winged You characters; Technica's machine wings too. */
    public static boolean winged(LivingEntity e) {
        if (e instanceof Player p) {
            if (com.xenowarriors.character.RhalixFlight.winged(p)) return true;
            if (ModCapabilities.getType(p) == CharacterType.YOU) return false;     // (a wingless demon of yours: no)
        } else if (e instanceof PartyBotEntity b && b.naturalFlier()) return true;
        Race r = race(e);
        return r != null && (r.skylanderKind() || r == Race.ANGEL || r == Race.DEVIL);
    }

    /** A Rebringer of yours with Skylander or Angel blood (the Skylander elements open to them). */
    public static boolean skyBlood(YouSlot s) {
        Race b = s == null ? null : s.bloodRace();
        return b != null && (b.skylanderKind() || b == Race.ANGEL);
    }

    // ------------------------------------------------------------------ the numbers

    public static final float H_EXP = 1.10F, H_GRIT = 0.85F, H_GRIT_BELOW = 0.30F, H_LEARN = 0.20F;
    public static final float S_AIR = 1.15F, S_TIME = 1.10F; public static final int S_TIME_LEVEL = 80;
    public static final float DS_NIGHT = 1.15F, DS_DAY = 0.95F;
    public static final float FIRE_RESIST = 0.5F;
    public static final int D_FEAR_LEVEL = 300;
    public static final float AD_BURN = 0.10F;
    public static final float F_DODGE = 0.08F;
    public static final float R_ALL = 1.05F; public static final int R_REBIRTH_TICKS = 12000;
    public static final float Y_RESIST = 0.75F, A_UNDEAD = 1.25F;
    public static final int MH_STIMS_COOLDOWN = 1200;
    /** (Tests) times each passive did something. */
    public static int featherfalls, dodges, rebirths, stims, bloodthirst, feared, repairs, photosynth, burns;

    // ------------------------------------------------------------------ Featherfall

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (e.getEntity().level().isClientSide || !winged(e.getEntity())) return;
        if (e.getDistance() > 3) featherfalls++;
        e.setDistance(0);
        e.setDamageMultiplier(0);
    }

    // ------------------------------------------------------------------ hits

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity target = e.getEntity();
        if (target.level().isClientSide) return;
        DamageSource src = e.getSource();
        float amount = e.getAmount();
        Entity by = src.getEntity();
        if (by instanceof LivingEntity a && a != target) {
            Set<Race> ar = races(a);
            if (!ar.isEmpty()) {
                if (ar.contains(Race.SKYLANDER) && !a.onGround() && !a.isInWater()) amount *= S_AIR;                 // S2 Sky born
                if (ar.contains(Race.SKYLANDER) && level(a) >= S_TIME_LEVEL && inTheirTime(a)) amount *= S_TIME;      // S3 Lunar / Solar
                if (ar.contains(Race.DEMON_SKYLANDER)) amount *= night(a) ? DS_NIGHT : DS_DAY;                        // DS3 Dark half
                if (ar.contains(Race.ANGEL) && target.getMobType() == MobType.UNDEAD) amount *= A_UNDEAD;            // A2 Holy light
                if (ar.contains(Race.REBRINGER)) amount *= R_ALL;                                                     // R1 Xeno's echo
                if (ar.contains(Race.ARTIFICIAL_DEMON) && a.getRandom().nextFloat() < AD_BURN) { target.setSecondsOnFire(4); burns++; }   // AD2 Unstable
            }
        }
        Set<Race> tr = races(target);
        if (!tr.isEmpty()) {
            // F1 Nimble: a melee hit, sometimes, slips by
            if (tr.contains(Race.FOX_KIN) && by instanceof LivingEntity && src.getDirectEntity() == by && !src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                    && target.getRandom().nextFloat() < F_DODGE) {
                e.setCanceled(true);
                dodges++;
                if (target.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY() + 1, target.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
                if (target instanceof ServerPlayer sp) sp.displayClientMessage(Component.literal("Dodged!").withStyle(ChatFormatting.GOLD), true);
                return;
            }
            if (tr.contains(Race.HUMAN) && target.getHealth() <= target.getMaxHealth() * H_GRIT_BELOW) amount *= H_GRIT;     // H2 Grit
            if ((tr.contains(Race.DEMON) || tr.contains(Race.DEVIL) || tr.contains(Race.ARTIFICIAL_DEMON)) && src.is(DamageTypeTags.IS_FIRE))
                amount *= FIRE_RESIST;                                                                                // D1 / DV1 / AD1
            if (tr.contains(Race.YOU) && distortion(src)) amount *= Y_RESIST;                                         // Y1 Distortion-proof
            if (tr.contains(Race.REBRINGER)) amount /= R_ALL;                                                         // R1 (tougher too)
        }
        if (amount != e.getAmount()) e.setAmount(amount);
        LAST_HURT.put(target, target.tickCount);
    }

    /** Magic, Karma, skills: harm that isn't a plain hit (our skills' damage, potions, magic). */
    private static boolean distortion(DamageSource s) {
        if (s.is(DamageTypes.MAGIC) || s.is(DamageTypes.INDIRECT_MAGIC) || s.is(DamageTypes.WITHER) || s.is(DamageTypes.DRAGON_BREATH)) return true;
        var k = s.typeHolder().unwrapKey();
        return k.isPresent() && k.get().location().getNamespace().equals(XenoWarriors.MOD_ID);
    }

    private static boolean night(LivingEntity e) { return !e.level().isDay(); }

    /**
     * A Skylander's own time: night for Lunar, day for Solar. Yours: the form you picked. The show's: Max, Logan and
     * Ranrea are Lunar, the rest Solar.
     */
    public static boolean inTheirTime(LivingEntity e) {
        boolean lunar;
        CharacterType t = type(e);
        if (t == CharacterType.YOU && e instanceof Player p) {
            YouSlot s = You.slot(p);
            if (s == null || s.form == YouSlot.FORM_NONE) return false;
            lunar = s.form == YouSlot.FORM_LUNAR;
        } else lunar = t == CharacterType.MAX || t == CharacterType.LOGAN || t == CharacterType.RANREA;
        return lunar == night(e);
    }

    // ------------------------------------------------------------------ after the hit: Modified Humans' stims

    private static final Map<LivingEntity, Long> STIMS = new WeakHashMap<>(), REBIRTH = new WeakHashMap<>();
    private static final Map<LivingEntity, Integer> LAST_HURT = new WeakHashMap<>(), STILL = new WeakHashMap<>();
    private static final Map<LivingEntity, Vec3> STILL_AT = new WeakHashMap<>();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent e) {
        LivingEntity t = e.getEntity();
        if (t.level().isClientSide || !has(t, Race.MODIFIED_HUMAN)) return;
        float max = t.getMaxHealth(), before = t.getHealth(), after = before - e.getAmount();
        if (before > max * 0.4F && after <= max * 0.4F && after > 0) {
            long now = t.level().getGameTime();
            Long last = STIMS.get(t);
            if (last != null && now - last < MH_STIMS_COOLDOWN) return;
            STIMS.put(t, now);
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0));
            t.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
            stims++;
            if (t instanceof ServerPlayer sp) sp.displayClientMessage(Component.literal("Combat stims!").withStyle(ChatFormatting.AQUA), true);
        }
    }

    // ------------------------------------------------------------------ kills and deaths

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (dead.level().isClientSide) return;
        // R2 Rebirth: once every 10 minutes a killing blow leaves a Rebringer at 1 heart
        if (dead instanceof ServerPlayer && has(dead, Race.REBRINGER) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {   // (bots go down instead)
            long now = dead.level().getGameTime();
            Long last = REBIRTH.get(dead);
            if (last == null || now - last >= R_REBIRTH_TICKS || now < last) {
                REBIRTH.put(dead, now);
                e.setCanceled(true);
                dead.setHealth(2F);
                dead.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4));
                if (dead.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, dead.getX(), dead.getY() + 1, dead.getZ(), 40, 0.4, 0.8, 0.4, 0.3);
                dead.level().playSound(null, dead.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.3F);
                if (dead instanceof ServerPlayer sp) sp.displayClientMessage(Component.literal("Rebirth! (again in 10 minutes)").withStyle(ChatFormatting.GOLD), true);
                rebirths++;
                return;
            }
        }
        if (e.getSource().getEntity() instanceof LivingEntity k && k != dead) {
            Set<Race> kr = races(k);
            if (kr.contains(Race.DEVIL)) {                                                                    // DV2 Devourer
                k.heal(6F);
                if (k instanceof ServerPlayer sp) com.xenowarriors.karma.Karma.add(sp, 10F);
                bloodthirst++;
            } else if (kr.contains(Race.DEMON) || kr.contains(Race.DEMON_SKYLANDER)) { k.heal(4F); bloodthirst++; }   // D2 / DS2 Bloodthirst
        }
    }

    /** Rebirth ready again (tests, and a new life). */
    public static void resetRebirth(LivingEntity e) { REBIRTH.remove(e); }

    // ------------------------------------------------------------------ every second: stats, healing, auras

    private static final UUID TOUGH = UUID.fromString("4c1b7e2a-90d3-4f5e-8a61-0b2c3d4e5f01"), KNOCK = UUID.fromString("4c1b7e2a-90d3-4f5e-8a61-0b2c3d4e5f02"),
            R_HP = UUID.fromString("4c1b7e2a-90d3-4f5e-8a61-0b2c3d4e5f03"), R_SPD = UUID.fromString("4c1b7e2a-90d3-4f5e-8a61-0b2c3d4e5f04"),
            F_SPD = UUID.fromString("4c1b7e2a-90d3-4f5e-8a61-0b2c3d4e5f05"), S_SPD = UUID.fromString("4c1b7e2a-90d3-4f5e-8a61-0b2c3d4e5f06");

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 == 0) second(p);
        seedlingRoots(p);
    }

    /** Bots get the same every-second passives. */
    public static void botSecond(PartyBotEntity b) { second(b); }

    private static void second(LivingEntity e) {
        Set<Race> r = races(e);
        boolean mh = r.contains(Race.MODIFIED_HUMAN), reb = r.contains(Race.REBRINGER), fox = r.contains(Race.FOX_KIN);
        boolean sky = r.contains(Race.SKYLANDER) && level(e) >= S_TIME_LEVEL && inTheirTime(e);
        mod(e, Attributes.ARMOR_TOUGHNESS, TOUGH, "Modified Human: reinforced", mh ? 4 : 0, AttributeModifier.Operation.ADDITION);
        mod(e, Attributes.KNOCKBACK_RESISTANCE, KNOCK, "Modified Human: reinforced", mh ? 0.5 : 0, AttributeModifier.Operation.ADDITION);
        mod(e, Attributes.MAX_HEALTH, R_HP, "Rebringer: Xeno's echo", reb ? 0.05 : 0, AttributeModifier.Operation.MULTIPLY_BASE);
        mod(e, Attributes.MOVEMENT_SPEED, R_SPD, "Rebringer: Xeno's echo", reb ? 0.05 : 0, AttributeModifier.Operation.MULTIPLY_BASE);
        mod(e, Attributes.MOVEMENT_SPEED, F_SPD, "Fox Kin: nimble", fox ? 0.10 : 0, AttributeModifier.Operation.MULTIPLY_BASE);
        mod(e, Attributes.MOVEMENT_SPEED, S_SPD, "Skylander: Lunar / Solar", sky ? 0.10 : 0, AttributeModifier.Operation.MULTIPLY_BASE);
        if (e.getHealth() > e.getMaxHealth()) e.setHealth(e.getMaxHealth());
        if (e.isDeadOrDying()) return;
        // AS3 Self-repair: 8 seconds out of the fight, a heart every 2 seconds
        if (r.contains(Race.ARTIFICIAL_SKYLANDER) && e.tickCount % 40 < 20 && e.getHealth() < e.getMaxHealth()
                && e.tickCount - LAST_HURT.getOrDefault(e, -1000) > 160) { e.heal(2F); repairs++; }
        // SE1 Photosynthesis: in direct sunlight, a little health back
        if (r.contains(Race.SEEDLING) && e.tickCount % 60 < 20 && e.level().isDay() && !e.level().isRaining()
                && e.level().canSeeSky(e.blockPosition().above()) && e.getHealth() < e.getMaxHealth()) { e.heal(1F); photosynth++; }
        if (!(e.level() instanceof ServerLevel l)) return;
        // DV3 Dread aura: enemies within 4 blocks are weakened
        if (r.contains(Race.DEVIL))
            for (LivingEntity m : l.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(4), m -> m != e && foe(e, m)))
                m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, true, true));
        // D3 Fearsome (level 300): weak mobs sometimes run
        if (r.contains(Race.DEMON) && level(e) >= D_FEAR_LEVEL)
            for (PathfinderMob m : l.getEntitiesOfClass(PathfinderMob.class, e.getBoundingBox().inflate(8),
                    m -> m.getMaxHealth() < 20 && m.isAlive() && !(m instanceof PartyBotEntity) && com.xenowarriors.party.Parties.petOwner(m) == null)) {
                if (m.getRandom().nextFloat() > 0.35F) continue;
                Vec3 away = DefaultRandomPos.getPosAway(m, 16, 7, e.position());
                if (away == null) continue;
                m.setTarget(null);
                m.getNavigation().moveTo(away.x, away.y, away.z, 1.5);
                feared++;
            }
    }

    /** Someone they'd fight: a monster, or anything out to get them. */
    private static boolean foe(LivingEntity me, LivingEntity m) {
        if (m instanceof Player || m instanceof PartyBotEntity) return false;
        if (com.xenowarriors.party.Parties.petOwner(m) != null) return false;
        return m instanceof Enemy || (m instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == me);
    }

    private static void mod(LivingEntity e, Attribute a, UUID id, String name, double v, AttributeModifier.Operation op) {
        AttributeInstance inst = e.getAttribute(a);
        if (inst == null) return;
        AttributeModifier cur = inst.getModifier(id);
        if (v == 0) { if (cur != null) inst.removeModifier(id); return; }
        if (cur != null && cur.getAmount() == v) return;
        if (cur != null) inst.removeModifier(id);
        inst.addTransientModifier(new AttributeModifier(id, name, v, op));
    }

    /** SE2 Rooted: a Seedling standing still on grass or dirt for 2 seconds gets Resistance I. */
    private static void seedlingRoots(ServerPlayer p) {
        if (p.tickCount % 5 != 0 || !has(p, Race.SEEDLING)) return;
        Vec3 at = STILL_AT.get(p);
        boolean still = at != null && at.distanceToSqr(p.position()) < 0.0025 && p.onGround()
                && p.level().getBlockState(p.blockPosition().below()).is(BlockTags.DIRT);
        STILL_AT.put(p, p.position());
        int n = still ? STILL.getOrDefault(p, 0) + 5 : 0;
        STILL.put(p, n);
        if (n >= 40) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, true, true));
    }

    // ------------------------------------------------------------------ hooks other systems call

    /** H1 Adaptable: Humans get 10% more EXP. */
    public static float expMult(ServerPlayer p) { return has(p, Race.HUMAN) ? H_EXP : 1F; }

    /** H3 Quick learner: Humans' skill uses count 20% more (sometimes one use counts twice). */
    public static boolean extraUse(ServerPlayer p) { return has(p, Race.HUMAN) && p.getRandom().nextFloat() < H_LEARN; }

    /** MH3 Government ID: agents leave a Modified Human alone unless that agent was attacked by them. */
    public static boolean govIgnores(Player p, LivingEntity agent) { return has(p, Race.MODIFIED_HUMAN) && agent.getLastHurtByMob() != p; }

    /** Y2 Capture expert: how much easier (extra % health a creature can have and still be captured). */
    public static int captureBonus(ServerPlayer p) { return has(p, Race.YOU) ? 15 : 0; }
}
