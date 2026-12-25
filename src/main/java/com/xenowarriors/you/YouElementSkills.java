package com.xenowarriors.you;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.ka.Element;
import com.xenowarriors.ka.Elements;
import com.xenowarriors.skill.ServerScheduler;
import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.SkillTargeting;
import com.xenowarriors.skill.sp.SpUtil;
import com.xenowarriors.network.ElementFxPacket;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Three more skills for every element (a made character's own element; they come after the rest of the pool so saved
 * loadouts keep their skills):
 * <ul>
 * <li>Nova (Lv 20): a ring of your element bursts out from you - damage, and the element's touch on everyone caught.</li>
 * <li>Eruption (Lv 30): where you aim, the ground glows for a moment, then a column of your element bursts up.</li>
 * <li>Mantle (Lv 40): wrapped in your element for 15 seconds - a gift of its own, and every hit you land carries
 * the element's touch.</li>
 * </ul>
 * The touch is {@link Elements#status}: fire burns, ice freezes, lightning stuns, plant roots, void pulls them in...
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class YouElementSkills {
    private YouElementSkills() {}

    public static final int NOVA_LEVEL = 20, ERUPTION_LEVEL = 30, MANTLE_LEVEL = 40;

    static DustParticleOptions dust(Element el, float size) { return YouSkillSet.dust(el.color, size); }

    /** The particle that goes with an element (besides its colour). */
    static ParticleOptions spark(Element el) {
        return switch (el) {
            case FIRE -> ParticleTypes.FLAME; case WATER -> ParticleTypes.SPLASH; case ICE -> ParticleTypes.SNOWFLAKE; case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case WIND, CLOUD -> ParticleTypes.CLOUD; case SOUND -> ParticleTypes.NOTE; case LIGHT -> ParticleTypes.END_ROD; case PLANT -> ParticleTypes.HAPPY_VILLAGER;
            case SMOKE -> ParticleTypes.LARGE_SMOKE; case SHADOW -> ParticleTypes.SQUID_INK; case CORRUPTION -> ParticleTypes.WITCH; case POISON -> ParticleTypes.ITEM_SLIME;
            case VOID, GRAVITY -> ParticleTypes.REVERSE_PORTAL; case CRYSTAL -> ParticleTypes.WAX_OFF; case MOON -> ParticleTypes.END_ROD; default -> ParticleTypes.CRIT;
        };
    }

    static SoundEvent sound(Element el) {
        return switch (el) {
            case FIRE -> SoundEvents.BLAZE_SHOOT; case WATER -> SoundEvents.PLAYER_SPLASH_HIGH_SPEED; case EARTH -> SoundEvents.STONE_BREAK; case ICE -> SoundEvents.GLASS_BREAK;
            case LIGHTNING -> SoundEvents.LIGHTNING_BOLT_IMPACT; case WIND, CLOUD -> SoundEvents.PHANTOM_FLAP; case SOUND -> SoundEvents.WARDEN_SONIC_BOOM; case LIGHT, CRYSTAL -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case PLANT -> SoundEvents.CAVE_VINES_PLACE; case METAL -> SoundEvents.ANVIL_LAND; case SMOKE -> SoundEvents.FIRE_EXTINGUISH; case SHADOW -> SoundEvents.SCULK_SHRIEKER_SHRIEK;
            case CORRUPTION -> SoundEvents.WITHER_SHOOT; case POISON -> SoundEvents.SPLASH_POTION_BREAK; case VOID -> SoundEvents.END_PORTAL_SPAWN;
            case GRAVITY -> SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(); case MOON -> SoundEvents.AMETHYST_BLOCK_RESONATE;
        };
    }

    /** Something of this element landing hard here: the ground shakes for whoever's near (Lodestone), and the other mods' own burst of it (AAA Particles). */
    static void impact(ServerLevel l, Element el, Vec3 at, float size) {
        com.xenowarriors.XwFx.send(l, com.xenowarriors.network.FxPacket.SHOCK, at.x, at.y, at.z, el.color, size);
        com.xenowarriors.compat.Effeks.play(l, com.xenowarriors.compat.Effeks.of(el), at.add(0, 0.6, 0), Math.min(2.4F, 0.35F * size), 0F);
    }

    // ------------------------------------------------------------------ Nova

    /** Nova: a ring of your element bursts out from you (7 blocks). */
    public static final class Nova implements Skill {
        public static final double RADIUS = 7;
        private final Element el;
        public Nova(Element el) { this.el = el; }
        @Override public String getId() { return "you_nova"; }
        @Override public Component getName() { return Component.literal(el.title() + " Nova"); }
        @Override public int getCooldownTicks() { return 30 * 20; }
        @Override public int getKarmaCost() { return el.karma * 2 + 10; }
        @Override public float baseDamage() { return 6F; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            Vec3 c = p.position();
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_RAISE, 12);
            l.playSound(null, p.blockPosition(), sound(el), SoundSource.PLAYERS, 1F, 0.8F);
            ElementFxPacket.at(l, ElementFxPacket.NOVA, el, c, (float) RADIUS, 18);
            impact(l, el, c, 3F);
            java.util.Set<LivingEntity> hit = new java.util.HashSet<>();
            for (int i = 0; i < 5; i++) {                                        // the ring grows over a quarter second
                final double r = RADIUS * (i + 1) / 5.0;
                ServerScheduler.later(i * 2, () -> {
                    for (int a = 0; a < 12; a++) {
                        double ang = a * Math.PI / 6 + r;
                        l.sendParticles(spark(el), c.x + Math.cos(ang) * r, c.y + 0.6, c.z + Math.sin(ang) * r, 1, 0.05, 0.1, 0.05, 0.01);
                    }
                    for (LivingEntity t : SpUtil.around(p, c, r)) {
                        if (!hit.add(t)) continue;
                        Elements.strike(p, t, 6F);
                        Vec3 away = t.position().subtract(c).multiply(1, 0, 1);         // (thrown back by it)
                        if (away.lengthSqr() > 0.01) { away = away.normalize().scale(0.7); t.push(away.x, 0.3, away.z); t.hurtMarked = true; }
                        Elements.status(p, t, el, 1.5F);
                    }
                });
            }
            novas++;
            return true;
        }
    }

    // ------------------------------------------------------------------ Eruption

    /** Where you're aiming: what you're locked on to / looking at, else the ground 16 blocks along your look. */
    static Vec3 aimPoint(ServerPlayer p) {
        LivingEntity t = SkillTargeting.aimed(p, 24, 10);
        if (t != null) return t.position();
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(16));
        var hit = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 at = hit.getLocation();
        for (int i = 0; i < 8; i++) {                                           // (down to the ground under it)
            var below = net.minecraft.core.BlockPos.containing(at.x, at.y - 0.5, at.z);
            if (!p.level().getBlockState(below).getCollisionShape(p.level(), below).isEmpty()) break;
            at = at.add(0, -1, 0);
        }
        return at;
    }

    /** Eruption: the ground where you aim glows, then a column of your element bursts up (3 blocks around). */
    public static final class Eruption implements Skill {
        public static final double RADIUS = 3;
        private final Element el;
        public Eruption(Element el) { this.el = el; }
        @Override public String getId() { return "you_eruption"; }
        @Override public Component getName() { return Component.literal(el.title() + " Eruption"); }
        @Override public int getCooldownTicks() { return 20 * 20; }
        @Override public int getKarmaCost() { return el.karma * 2; }
        @Override public float baseDamage() { return 8F; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            Vec3 at = aimPoint(p);
            if (at.distanceTo(p.position()) > 26) return YouSkillSet.noTarget(p);
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_STOMP, 12);
            ElementFxPacket.at(l, ElementFxPacket.ERUPT, el, at, (float) RADIUS, 42);     // (a magic circle first: the warning)
            l.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 1F, 0.6F);
            ServerScheduler.later(15, () -> {
                if (!p.isAlive()) return;
                for (int h = 0; h < 4; h++) l.sendParticles(spark(el), at.x, at.y + h * 1.2, at.z, 6, 0.6, 0.4, 0.6, 0.08);
                impact(l, el, at, 3F);
                l.playSound(null, net.minecraft.core.BlockPos.containing(at), sound(el), SoundSource.PLAYERS, 1.2F, 0.7F);
                l.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.4F);
                for (LivingEntity t : SpUtil.around(p, at, RADIUS + 0.5)) {
                    Elements.strike(p, t, 8F);
                    Elements.status(p, t, el, 2F);
                    t.push(0, el == Element.EARTH || el == Element.WIND ? 0.9 : 0.5, 0); t.hurtMarked = true;
                }
                eruptions++;
            });
            return true;
        }
    }

    // ------------------------------------------------------------------ Mantle

    private static final String MANTLE = "xw_mantle_until", MANTLE_EL = "xw_mantle_el";
    public static final int MANTLE_TICKS = 15 * 20;

    /** Mantle: wrapped in your element for 15 seconds - a gift of its own, and your hits carry the element's touch. */
    public static final class Mantle implements Skill {
        private final Element el;
        public Mantle(Element el) { this.el = el; }
        @Override public String getId() { return "you_mantle"; }
        @Override public Component getName() { return Component.literal(el.title() + " Mantle"); }
        @Override public int getCooldownTicks() { return 45 * 20; }
        @Override public int getKarmaCost() { return 30; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            long until = l.getGameTime() + MANTLE_TICKS;
            p.getPersistentData().putLong(MANTLE, until);
            p.getPersistentData().putString(MANTLE_EL, el.id());
            gift(p, el);
            ElementFxPacket.on(l, ElementFxPacket.AVATAR, el, p, 0.8F, MANTLE_TICKS);
            ElementFxPacket.at(l, ElementFxPacket.BLAST, el, p.position(), 2F, 14);
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_CHARGE, 14);
            l.playSound(null, p.blockPosition(), sound(el), SoundSource.PLAYERS, 0.8F, 1.3F);
            l.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.6F);
            for (int i = 10; i < MANTLE_TICKS; i += 10) ServerScheduler.later(i, () -> {   // swirling around you while it lasts
                if (!p.isAlive() || !wearing(p)) return;
                double a = l.getGameTime() * 0.4;
                l.sendParticles(spark(el), p.getX() - Math.cos(a) * 0.8, p.getY() + 0.6, p.getZ() - Math.sin(a) * 0.8, 1, 0.05, 0.3, 0.05, 0.01);
            });
            mantles++;
            return true;
        }
    }

    /** What wearing an element gives you (for the 15 seconds). */
    static void gift(LivingEntity p, Element el) {
        int t = MANTLE_TICKS;
        switch (el) {
            case FIRE -> p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, t, 0));
            case WATER -> { p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, t, 0)); p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, t, 0)); p.clearFire(); }
            case EARTH, METAL -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t, el == Element.METAL ? 1 : 0));
            case ICE -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t, 0));
            case LIGHTNING -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t, 1));
            case WIND -> { p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t, 0)); p.addEffect(new MobEffectInstance(MobEffects.JUMP, t, 1)); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, t, 0)); }
            case SOUND -> p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, t, 1));
            case LIGHT, PLANT -> p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, t, 0));
            case CRYSTAL -> p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, t, 1));
            case CLOUD -> { p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, t, 0)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t, 0)); }
            case SMOKE -> p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 5 * 20, 0));
            case SHADOW -> { p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, t, 0)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t, 0)); }
            case CORRUPTION, VOID -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, t, 0));
            case POISON -> p.removeEffect(MobEffects.POISON);
            case GRAVITY -> { p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, t, 0)); p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t, 0)); }
            case MOON -> { p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, t, 0)); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, t, 0)); }
        }
    }

    /** Wrapped in an element for this long (the Mantle, the Avatar): its gift, and hits carry its touch. */
    static void wrap(LivingEntity p, Element el, int ticks) {
        p.getPersistentData().putLong(MANTLE, p.level().getGameTime() + ticks);
        p.getPersistentData().putString(MANTLE_EL, el.id());
        gift(p, el);
    }

    public static boolean wearing(LivingEntity e) { return e.getPersistentData().getLong(MANTLE) > e.level().getGameTime(); }
    public static Element mantleOf(LivingEntity e) { return wearing(e) ? Element.byId(e.getPersistentData().getString(MANTLE_EL)) : null; }

    private static int inTouch;

    /** A hit from someone wearing a Mantle: the element's touch rides along (not on their own side; not from the touch itself). */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (inTouch > 0 || !(e.getSource().getEntity() instanceof Player p) || p.level().isClientSide) return;
        Element el = mantleOf(p);
        LivingEntity t = e.getEntity();
        if (el == null || t == p || Elements.allyOf(p, t)) return;
        inTouch++;
        try { Elements.status(p, t, el, 1F); touches++; } finally { inTouch--; }
        if (el == Element.POISON && p.hasEffect(MobEffects.POISON)) p.removeEffect(MobEffects.POISON);
    }

    /** (Tests) */
    public static int novas, eruptions, mantles, touches;
}
