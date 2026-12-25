package com.xenowarriors.you;

import com.xenowarriors.ka.Element;
import com.xenowarriors.skill.ServerScheduler;
import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.SkillEvents;
import com.xenowarriors.skill.TempTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;

import java.util.*;

/**
 * Element Domains: a made character's own ultimate (their default one) - every element takes over an area its own way
 * for a while, where you aim (or round you). The cast: arms raised, the element spiralling up round you, then the
 * domain opens with a ring rolling out. A pulse every second hurts and does the element's thing to the enemies inside:
 * <ul>
 * <li>Fire - Inferno: the ground burns; everyone inside catches fire.</li>
 * <li>Water - Tidal Prison: a whirlpool on the ground - they're swept round and round it and in to the middle, slowed and half-drowned.</li>
 * <li>Earth - Quake Field: the ground heaves - every other pulse the whole field shakes and throws them up hard.</li>
 * <li>Ice - Permafrost: the floor turns to solid ice (they slide); frostbite - slowed, frozen and hurt - and now and
 * then one is frozen solid for a moment.</li>
 * <li>Lightning - Storm Cell: lightning strikes one or two of them each second; the rest are shocked.</li>
 * <li>Wind - Cyclone: a funnel of wind - they're caught in it, spun round and round it and lifted off their feet, then
 * flung out when it dies down.</li>
 * <li>Sound - Bass Drop: every beat a shockwave rolls out from the middle - it knocks them back and leaves them dizzy.</li>
 * <li>Light - Sanctum: blinding light on them, healing for you and your side.</li>
 * <li>Crystal - Crystal Garden: crystals grow from the ground; they're weakened and cut.</li>
 * <li>Cloud - Fogbank: thick fog - blinded, slowed, losing track of who they were after.</li>
 * <li>Plant - Overgrowth: roots hold them, thorns poison them; your side regrows.</li>
 * <li>Metal - Iron Maiden: crushing weight - heavy hits, barely moving.</li>
 * <li>Smoke - Choking Smoke: a big smoke cloud that lasts; blinded, hurt over time, and now and then one doubles over
 * coughing - stunned.</li>
 * <li>Shadow - Umbral Void: darkness that drains them into you.</li>
 * <li>Corruption - Corruption Zone: they wither and their Karma bleeds away.</li>
 * <li>Poison - Toxic Swamp: strong poison, nausea.</li>
 * <li>Void - Event Horizon: a black hole in the middle never stops pulling - it hurts more the closer they get.</li>
 * <li>Gravity - Crush Zone: gravity slams them down - they can't jump and can hardly move.</li>
 * <li>Moon - Lunar Eclipse: the light dies, then moonlight pulses - drained, marked, and your side mends.</li>
 * </ul>
 * Fire's Inferno sends pillars of flame up under them; Gravity's Crush Zone rains down. The motion ones (Cyclone, the
 * whirlpool, the black hole) move them every other tick, not once a second - they used to just hop.
 * Blocks it changes (the ice floor, the crystals) are put back afterwards (TempTerrain); nothing breaks them meanwhile.
 */
public final class YouDomains {
    private YouDomains() {}

    public static final double RADIUS = 8;
    public static final int SECONDS = 10, SMOKE_SECONDS = 14, CAST = 20;
    /** A pulse's damage (before the element's own extras). */
    public static final float PULSE = 5F;
    /** (Tests) domains opened, pulses that hit someone, coughing fits, ice tiles laid; motion ticks that moved someone (spun, swept, pulled). */
    public static int opened, pulsesHit, coughs, iceTiles, moved;

    public static String title(Element el) {
        return switch (el) {
            case FIRE -> "Inferno"; case WATER -> "Tidal Prison"; case EARTH -> "Quake Field"; case ICE -> "Permafrost"; case LIGHTNING -> "Storm Cell";
            case WIND -> "Cyclone"; case SOUND -> "Bass Drop"; case LIGHT -> "Sanctum"; case CRYSTAL -> "Crystal Garden"; case CLOUD -> "Fogbank";
            case PLANT -> "Overgrowth"; case METAL -> "Iron Maiden"; case SMOKE -> "Choking Smoke"; case SHADOW -> "Umbral Void"; case CORRUPTION -> "Corruption Zone";
            case POISON -> "Toxic Swamp"; case VOID -> "Event Horizon"; case GRAVITY -> "Crush Zone"; case MOON -> "Lunar Eclipse";
        };
    }

    static int seconds(Element el) { return el == Element.SMOKE ? SMOKE_SECONDS : SECONDS; }

    public static final class Domain implements Skill {
        private final Element el;
        public Domain(Element el) { this.el = el; }
        @Override public String getId() { return "you_domain"; }
        @Override public Component getName() { return Component.literal(title(el)); }
        @Override public int getCooldownTicks() { return 90 * 20; }
        @Override public int getKarmaCost() { return 60; }
        @Override public float baseDamage() { return PULSE * SECONDS; }
        @Override public boolean use(ServerPlayer p) { return open(p, el); }
    }

    /** Opens it: the cast, then the domain where they aim (close enough) - or round them. */
    public static boolean open(ServerPlayer p, Element el) {
        ServerLevel l = p.serverLevel();
        Vec3 aim = YouElementSkills.aimPoint(p);
        Vec3 c = aim.distanceTo(p.position()) <= 24 ? aim : p.position();
        p.getPersistentData().putLong(SkillEvents.ULT_UNTIL, l.getGameTime() + CAST + 10);   // (untouchable while casting)
        com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_RAISE, CAST + 6);
        p.displayClientMessage(Component.literal(title(el).toUpperCase(Locale.ROOT) + "!").withStyle(s -> s.withColor(el.color).withBold(true)), true);
        l.playSound(null, p.blockPosition(), YouElementSkills.sound(el), SoundSource.PLAYERS, 1.2F, 0.7F);
        com.xenowarriors.network.ElementFxPacket.on(l, com.xenowarriors.network.ElementFxPacket.GATHER, el, p, 1.4F, CAST);
        for (int t = 0; t < CAST; t += 2) {                                         // the cast: the element spiralling up round them
            int tt = t;
            ServerScheduler.later(t, () -> {
                if (!p.isAlive()) return;
                for (int k = 0; k < 3; k++) {
                    double a = tt * 0.45 + k * Math.PI * 2 / 3, r = 1.4 - tt * 0.03;
                    l.sendParticles(YouElementSkills.dust(el, 1.6F), p.getX() + Math.cos(a) * r, p.getY() + tt * 0.1, p.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
                l.sendParticles(YouElementSkills.spark(el), p.getX(), p.getY() + 1, p.getZ(), 2, 0.4, 0.6, 0.4, 0.02);
            });
        }
        ServerScheduler.later(CAST, () -> {
            if (!p.isAlive()) return;
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_STOMP, 12);
            opened++;
            begin(p, l, el, c);
        });
        return true;
    }

    private static void begin(ServerPlayer p, ServerLevel l, Element el, Vec3 c) {
        int secs = seconds(el);
        l.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1F, 0.8F);
        l.playSound(null, c.x, c.y, c.z, YouElementSkills.sound(el), SoundSource.PLAYERS, 1.5F, 0.6F);
        com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.NOVA, el, c, (float) RADIUS, 22);   // (the ring rolling out, and the circle that marks it)
        com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.PILLAR, el, c, 2F, 26);
        com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.CIRCLE, el, c, (float) RADIUS, secs * 20 + 10);
        YouElementSkills.impact(l, el, c, 8F);
        terrain(p, l, el, c, secs * 20 + 10);
        for (int s = 0; s < secs; s++) {
            int ss = s;
            ServerScheduler.later(10 + s * 20, () -> pulse(p, l, el, c, ss));
            for (int f = 0; f < 20; f += 5) ServerScheduler.later(10 + s * 20 + f, () -> look(l, el, c));
        }
        if (moves(el)) {                                                            // the motion ones: every other tick
            Set<LivingEntity> caught = new HashSet<>();
            for (int t = 0; t < secs * 20; t += 2) { int tt = t; ServerScheduler.later(10 + t, () -> motion(p, l, el, c, tt, caught)); }
            if (el == Element.WIND) ServerScheduler.later(10 + secs * 20, () -> fling(p, l, c, caught));
        }
        ServerScheduler.later(10 + secs * 20, () -> com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.BLAST, el, c, (float) RADIUS * 0.8F, 24));
    }

    private static void ring(ServerLevel l, Element el, Vec3 c, double r, float size) {
        int n = (int) (r * 8);
        for (int a = 0; a < n; a++) {
            double ang = a * Math.PI * 2 / n;
            l.sendParticles(YouElementSkills.dust(el, size), c.x + Math.cos(ang) * r, c.y + 0.2, c.z + Math.sin(ang) * r, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    /** What it looks like, a few times a second. */
    private static void look(ServerLevel l, Element el, Vec3 c) {
        var r = l.random;
        double R = RADIUS;
        switch (el) {
            case SMOKE -> l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.5, c.z, 14, R * 0.45, 0.8, R * 0.45, 0.01);   // (a thick cloud)
            case CLOUD -> l.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 1, c.z, 20, R * 0.45, 0.8, R * 0.45, 0.01);
            case FIRE -> { l.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.2, c.z, 18, R * 0.45, 0.1, R * 0.45, 0.02);
                for (int k = 0; k < 16; k++) { double a = r.nextDouble() * Math.PI * 2; l.sendParticles(ParticleTypes.FLAME, c.x + Math.cos(a) * R, c.y + 0.3 + r.nextDouble(), c.z + Math.sin(a) * R, 1, 0.05, 0.3, 0.05, 0.01); } }   // (a wall of fire round the edge)
            case ICE -> l.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + 2, c.z, 16, R * 0.45, 1, R * 0.45, 0.02);
            case WIND, WATER, VOID -> {}                                          // (drawn every other tick by motion())
            case GRAVITY -> { l.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y + 0.3, c.z, 10, R * 0.4, 0.2, R * 0.4, 0.01);
                for (int k = 0; k < 10; k++) l.sendParticles(ParticleTypes.FALLING_OBSIDIAN_TEAR, c.x + (r.nextDouble() - 0.5) * R * 1.6, c.y + 5, c.z + (r.nextDouble() - 0.5) * R * 1.6, 1, 0, 0, 0, 0); }   // (it rains down)
            case SHADOW, CORRUPTION -> l.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y + 0.5, c.z, 10, R * 0.4, 0.3, R * 0.4, 0.01);
            case POISON -> l.sendParticles(ParticleTypes.ITEM_SLIME, c.x, c.y + 0.3, c.z, 12, R * 0.45, 0.2, R * 0.45, 0.02);
            case LIGHT, MOON -> l.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 3, c.z, 10, R * 0.4, 1.5, R * 0.4, 0.01);
            case PLANT -> l.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.x, c.y + 0.3, c.z, 10, R * 0.45, 0.2, R * 0.45, 0.01);
            case SOUND -> l.sendParticles(ParticleTypes.NOTE, c.x, c.y + 1, c.z, 8, R * 0.4, 0.6, R * 0.4, 1);
            case LIGHTNING -> l.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y + 1, c.z, 14, R * 0.45, 0.8, R * 0.45, 0.1);
            default -> l.sendParticles(YouElementSkills.dust(el, 1.4F), c.x, c.y + 0.6, c.z, 14, R * 0.45, 0.4, R * 0.45, 0.01);
        }
        if (el == Element.SMOKE) l.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 1.2, c.z, 18, R * 0.45, 0.8, R * 0.45, 0.005);
    }

    /** The blocks it changes for a while: Ice's floor, Crystal's crystals. */
    private static void terrain(ServerPlayer p, ServerLevel l, Element el, Vec3 c, int ticks) {
        if (el != Element.ICE && el != Element.CRYSTAL) return;
        BlockPos mid = BlockPos.containing(c.x, c.y - 0.5, c.z);
        Map<BlockPos, BlockState> to = new LinkedHashMap<>();
        int R = (int) RADIUS;
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
            if (dx * dx + dz * dz > R * R) continue;
            for (int dy : new int[]{0, 1, -1, 2, -2}) {
                BlockPos q = mid.offset(dx, dy, dz);
                if (!TempTerrain.ground(l, q, p)) continue;
                if (el == Element.ICE) { to.put(q, Blocks.PACKED_ICE.defaultBlockState()); iceTiles++; }
                else if (l.random.nextInt(6) == 0 && l.getBlockState(q.above()).isAir()) to.put(q.above(), Blocks.AMETHYST_CLUSTER.defaultBlockState());
                break;
            }
        }
        TempTerrain.place(l, to, ticks);
    }

    /** Enemies inside: monsters, anything after you or your side, other players who can be hit. */
    static List<LivingEntity> inside(ServerPlayer p, Vec3 c) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : com.xenowarriors.skill.sp.SpUtil.around(p, c, RADIUS))
            if (e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof Player || e instanceof Mob m && m.getTarget() != null
                    && (m.getTarget() == p || com.xenowarriors.ka.Elements.allyOf(p, m.getTarget()))) out.add(e);
        return out;
    }

    /** Your side inside (you, your party, your bots): for the healing ones. */
    static List<LivingEntity> friends(ServerPlayer p, Vec3 c) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(RADIUS)))
            if (e.isAlive() && e.position().distanceTo(c) <= RADIUS && (e == p || com.xenowarriors.ka.Elements.allyOf(p, e))) out.add(e);
        return out;
    }

    private static void hurt(ServerPlayer p, LivingEntity t, float dmg) {
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().indirectMagic(p, p), dmg);
    }

    /** A second's pulse: hurt and the element's touch on everyone inside. */
    private static void pulse(ServerPlayer p, ServerLevel l, Element el, Vec3 c, int s) {
        if (!p.isAlive() || p.level() != l) return;
        var r = l.random;
        List<LivingEntity> in = inside(p, c);
        if (!in.isEmpty()) pulsesHit++;
        if (el == Element.LIGHTNING) {                                              // one or two struck hard, the rest shocked
            List<LivingEntity> sh = new ArrayList<>(in);
            Collections.shuffle(sh, new Random(r.nextLong()));
            for (int k = 0; k < Math.min(2, sh.size()); k++) {
                LivingEntity t = sh.get(k);
                var bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(l);
                if (bolt != null) { bolt.moveTo(t.getX(), t.getY(), t.getZ()); bolt.setVisualOnly(true); l.addFreshEntity(bolt); }
                hurt(p, t, PULSE * 1.8F);
            }
            for (int k = 2; k < sh.size(); k++) { hurt(p, sh.get(k), PULSE * 0.4F); sh.get(k).addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3)); }
            return;
        }
        if (el == Element.SOUND) {                                                  // the beat: a shockwave rolls out from the middle
            l.playSound(null, c.x, c.y, c.z, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 2F, 0.5F);
            for (int k = 1; k <= 4; k++) { int kk = k; ServerScheduler.later(k, () -> {
                ring(l, el, c, RADIUS * kk / 4, 2.2F);
                double rr = RADIUS * kk / 4;
                for (int a = 0; a < 10; a++) { double ang = a * Math.PI / 5; l.sendParticles(ParticleTypes.NOTE, c.x + Math.cos(ang) * rr, c.y + 0.8, c.z + Math.sin(ang) * rr, 1, 0, 0, 0, 1); }
            }); }
        }
        if (el == Element.EARTH && s % 2 == 0) {                                    // the heave: the whole field shakes
            l.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.8F, 0.4F);
            for (int k = 0; k < 24; k++) { double a = r.nextDouble() * Math.PI * 2, rr = r.nextDouble() * RADIUS;
                BlockPos g = BlockPos.containing(c.x + Math.cos(a) * rr, c.y - 0.5, c.z + Math.sin(a) * rr);
                BlockState gs = l.getBlockState(g).isAir() ? Blocks.DIRT.defaultBlockState() : l.getBlockState(g);
                l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, gs), g.getX() + 0.5, g.getY() + 1.1, g.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.2); }
        }
        for (LivingEntity t : in) {
            Vec3 toMid = c.subtract(t.position()).multiply(1, 0, 1);
            switch (el) {
                case FIRE -> { hurt(p, t, PULSE); t.setSecondsOnFire(4);            // a pillar of flame goes up under them
                    for (int k = 0; k < 8; k++) l.sendParticles(k % 3 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, t.getX(), t.getY() + k * 0.4, t.getZ(), 4, 0.25, 0.1, 0.25, 0.02); }
                case WATER -> { hurt(p, t, PULSE * 0.8F); t.clearFire(); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2)); t.setAirSupply(Math.max(0, t.getAirSupply() - 60)); }
                case EARTH -> { if (s % 2 == 0) { hurt(p, t, PULSE * 1.5F); t.push(0, 0.75, 0); t.hurtMarked = true;     // (a slab of ground heaves up under them)
                        for (int k = 0; k < 4; k++) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, groundUnder(l, t)), t.getX(), t.getY() + k * 0.4, t.getZ(), 8, 0.5, 0.2, 0.5, 0.15);
                    } else hurt(p, t, PULSE * 0.5F);
                    l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, groundUnder(l, t)), t.getX(), t.getY() + 0.2, t.getZ(), 10, 0.4, 0.1, 0.4, 0.05); }
                case ICE -> {                                                       // frostbite
                    hurt(p, t, PULSE * 0.8F);
                    t.setTicksFrozen(Math.max(t.getTicksFrozen(), t.getTicksRequiredToFreeze() + 60));
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
                    if (r.nextFloat() < 0.2F) { com.xenowarriors.bot.ReviveAftermath.stun(t, 30); l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), t.getX(), t.getY() + 1, t.getZ(), 20, 0.4, 0.6, 0.4, 0.1); }   // (frozen solid)
                }
                case WIND -> hurt(p, t, PULSE * 0.6F);                               // (the spinning: motion())
                case SOUND -> { hurt(p, t, PULSE); t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0)); Vec3 out = toMid.normalize().scale(-0.6); t.push(out.x, 0.2, out.z); t.hurtMarked = true; }
                case LIGHT -> { hurt(p, t, PULSE * 0.8F); t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0)); t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0)); }
                case CRYSTAL -> { hurt(p, t, PULSE); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1)); }
                case CLOUD -> { hurt(p, t, PULSE * 0.6F); t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0)); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                    if (t instanceof Mob m && r.nextFloat() < 0.3F) m.setTarget(null); }
                case PLANT -> { hurt(p, t, PULSE * 0.6F); Vec3 at = t.position(); for (int k = 0; k < 20; k++) ServerScheduler.later(k, () -> { if (t.isAlive()) com.xenowarriors.skill.Rooting.hold(t, at); });
                    t.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0)); }
                case METAL -> { hurt(p, t, PULSE * 1.2F); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3)); }
                case SMOKE -> {                                                     // hurt over time, blinded - now and then a coughing fit
                    hurt(p, t, PULSE * 0.6F);
                    t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                    if (r.nextFloat() < 0.3F) {
                        coughs++;
                        com.xenowarriors.bot.ReviveAftermath.stun(t, 30);
                        l.playSound(null, t.blockPosition(), SoundEvents.PLAYER_HURT_DROWN, SoundSource.HOSTILE, 0.8F, 1.5F);
                        l.sendParticles(ParticleTypes.LARGE_SMOKE, t.getX(), t.getEyeY(), t.getZ(), 10, 0.2, 0.1, 0.2, 0.03);
                        if (t instanceof ServerPlayer tp) tp.displayClientMessage(Component.literal("*cough* *cough*").withStyle(s2 -> s2.withColor(0x9A9A9A)), true);
                    }
                }
                case SHADOW -> { hurt(p, t, PULSE * 0.8F); t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0)); p.heal(1F); }
                case CORRUPTION -> { hurt(p, t, PULSE * 0.8F); com.xenowarriors.ka.Elements.status(p, t, Element.CORRUPTION, 1F); }
                case POISON -> { hurt(p, t, PULSE * 0.6F); t.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1)); if (r.nextFloat() < 0.3F) t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0)); }
                case VOID -> hurt(p, t, PULSE * (1.5F - (float) Math.min(1, toMid.length() / RADIUS)));   // (closer in, worse; the pull: motion())
                case GRAVITY -> { hurt(p, t, PULSE); t.setDeltaMovement(t.getDeltaMovement().multiply(0.3, 0, 0.3).add(0, -1.0, 0)); t.hurtMarked = true;
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4)); t.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, 250)); }
                case MOON -> { if (s >= 1) { hurt(p, t, PULSE * 1.2F); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0)); t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0)); }
                    else t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0)); }   // (the eclipse first: the light dies)
                default -> hurt(p, t, PULSE);
            }
        }
        if (el == Element.LIGHT || el == Element.PLANT || el == Element.MOON)        // your side mends inside it
            for (LivingEntity f : friends(p, c)) { f.heal(el == Element.MOON ? 1F : 2F); if (el == Element.PLANT) f.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0)); }
    }

    static boolean moves(Element el) { return el == Element.WIND || el == Element.WATER || el == Element.VOID; }

    /**
     * Every other tick: Wind's funnel spins them round it and lifts them; Water's whirlpool sweeps them round and in on
     * the ground; Void's black hole pulls them in, harder the closer they are. (Drawn here too, so it turns smoothly.)
     */
    private static void motion(ServerPlayer p, ServerLevel l, Element el, Vec3 c, int t, Set<LivingEntity> caught) {
        if (!p.isAlive() || p.level() != l) return;
        double R = RADIUS;
        if (el == Element.WIND) {                                                   // the funnel: thin at the ground, wide at the top
            for (int h = 0; h < 8; h++) for (int arm = 0; arm < 3; arm++) {
                double y = h * 0.9, rr = 0.8 + h * 0.75, a = t * 0.55 + h * 0.5 + arm * Math.PI * 2 / 3;
                l.sendParticles(ParticleTypes.CLOUD, c.x + Math.cos(a) * rr, c.y + y, c.z + Math.sin(a) * rr, 1, 0, 0, 0, 0);
                if (h % 2 == 0) l.sendParticles(YouElementSkills.dust(el, 1.5F), c.x + Math.cos(a + 0.3) * rr, c.y + y + 0.4, c.z + Math.sin(a + 0.3) * rr, 1, 0, 0, 0, 0);
            }
            if (t % 20 == 0) l.playSound(null, c.x, c.y, c.z, SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.6F, 1.4F);
        } else if (el == Element.WATER) {                                           // the whirlpool: arms spiralling in on the ground
            for (int arm = 0; arm < 4; arm++) for (int k = 0; k < 10; k++) {
                double rr = R * (1 - k / 10.0), a = -t * 0.35 + arm * Math.PI / 2 + k * 0.45;
                l.sendParticles(k % 3 == 0 ? ParticleTypes.SPLASH : ParticleTypes.BUBBLE_POP, c.x + Math.cos(a) * rr, c.y + 0.15, c.z + Math.sin(a) * rr, 1, 0, 0, 0, 0);
            }
            l.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, c.x, c.y + 0.2, c.z, 6, 0.4, 0.1, 0.4, 0.05);
        } else {                                                                    // the black hole: a dark core, everything spiralling in
            l.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y + 1.2, c.z, 6, 0.35, 0.35, 0.35, 0.005);
            l.sendParticles(YouElementSkills.dust(el, 2.5F), c.x, c.y + 1.2, c.z, 4, 0.3, 0.3, 0.3, 0);
            for (int k = 0; k < 8; k++) {
                double a = t * 0.4 + k * Math.PI / 4, rr = R * ((t / 2 + k) % 6 + 1) / 6;
                l.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x + Math.cos(a) * rr, c.y + 1.2, c.z + Math.sin(a) * rr, 1, 0, 0, 0, 0);
            }
        }
        for (LivingEntity e : inside(p, c)) {
            Vec3 rel = e.position().subtract(c).multiply(1, 0, 1);
            double d = rel.length();
            if (d < 0.05) rel = new Vec3(0.1, 0, 0);
            Vec3 out = rel.normalize(), side = new Vec3(-out.z, 0, out.x);
            Vec3 v;
            if (el == Element.WIND) {                                               // round and round, drawn in to about 2 blocks, held up 2-3 blocks
                double lift = c.y + 2.2 + Math.sin(t * 0.2 + e.getId()) * 0.6;
                v = side.scale(0.55).add(out.scale(d > 2.2 ? -0.18 : 0.08)).add(0, Mth.clamp((lift - e.getY()) * 0.25, -0.15, 0.4), 0);
                e.fallDistance = 0;
                if (!(e instanceof Player)) { e.setYRot(e.getYRot() + 35); e.setYBodyRot(e.getYRot()); e.setYHeadRot(e.getYRot()); }   // (they spin too)
                caught.add(e);
            } else if (el == Element.WATER) {                                       // swept round and in, kept on the ground
                v = side.scale(0.28).add(out.scale(-0.14)).add(0, Math.min(0, e.getDeltaMovement().y), 0);
            } else {                                                                // pulled straight in - much harder near the middle
                double k = 0.12 + 0.3 * (1 - Math.min(1, d / RADIUS));
                v = d < 1.2 ? new Vec3(0, 0.02, 0) : out.scale(-k).add(side.scale(0.06)).add(0, e.getDeltaMovement().y * 0.5, 0);
            }
            e.setDeltaMovement(v);
            e.hurtMarked = true;
            moved++;
        }
    }

    /** Cyclone dies down: everyone it held is flung out. */
    private static void fling(ServerPlayer p, ServerLevel l, Vec3 c, Set<LivingEntity> caught) {
        l.playSound(null, c.x, c.y, c.z, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.2F, 0.8F);
        l.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 2, c.z, 60, 2, 1.5, 2, 0.3);
        for (LivingEntity e : caught) {
            if (!e.isAlive() || e.level() != l) continue;
            Vec3 out = e.position().subtract(c).multiply(1, 0, 1);
            out = out.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : out.normalize();
            e.setDeltaMovement(out.x * 1.3, 0.5, out.z * 1.3);
            e.hurtMarked = true;
            e.fallDistance = 0;
        }
    }

    /** What they stand on (for the dust it throws up). */
    private static BlockState groundUnder(ServerLevel l, LivingEntity t) {
        BlockState b = l.getBlockState(t.blockPosition().below());
        return b.isAir() ? Blocks.DIRT.defaultBlockState() : b;
    }
}
