package com.xenowarriors.distortion;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.ka.Element;
import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.SkillPool;
import com.xenowarriors.skill.SkillTargeting;
import com.xenowarriors.you.YouSkillSet;
import com.xenowarriors.you.YouSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A made Vessel's and Corrupted Soul's skills (a Spell Caster has the usual element kit): no elements - strikes for a
 * Vessel, shadow and possession for a Soul. A Soul possessing someone gets their powers too: a person's or one of your
 * own characters' element (its Bolt and Wave, and that element's Domain as an ultimate), or a show character's own skills.
 */
public final class DistortionSkills {
    private DistortionSkills() {}

    private static SkillPool.Entry e(Skill s, int lv) { return new SkillPool.Entry(s, lv, 1); }

    public static List<SkillPool.Entry> pool(YouSlot s, Distortion.Kind k) {
        int col = s.color();
        List<SkillPool.Entry> l = new ArrayList<>();
        l.add(e(new YouSkillSet.KarmaStrike(), 0));
        l.add(e(new com.xenowarriors.skill.sp.DojoSkills.KarmaBlast(col), 0));
        if (k == Distortion.Kind.VESSEL) {
            l.add(e(new com.xenowarriors.skill.nc.NcSkills.Haymaker(), 0));
            l.add(e(new YouSkillSet.Focus(), 0));
            l.add(e(new YouSkillSet.BurstStep(), 5));
            l.add(e(new com.xenowarriors.skill.sp.LexySkills.FreakPunch(), 10));
            l.add(e(new com.xenowarriors.skill.nc.NcSkills.GroundPound(), 20));
            l.add(e(new com.xenowarriors.skill.sp.LexySkills.TableBreaker(), 35));
            l.add(e(new com.xenowarriors.skill.nc.RoyalSkills.HornCharge(), 50));
            l.add(e(new com.xenowarriors.skill.nc.RoyalSkills.IronEmbrace(), 70));
            l.add(e(new com.xenowarriors.skill.ffr.SrSkills.Impale(), 90));
            l.add(e(new com.xenowarriors.skill.nc.NcSkills.RedSlash(), 120));
        } else {
            l.add(e(new Possess(), 0));
            l.add(e(new YouSkillSet.Focus(), 0));
            l.add(e(new YouSkillSet.BurstStep(), 5));
            l.add(e(new com.xenowarriors.skill.nc.NcSkills.ShadowSlash(), 10));
            l.add(e(new com.xenowarriors.skill.nc.RoyalSkills.ShadowPounce(), 25));
            l.add(e(new com.xenowarriors.skill.nc.NcSkills.DreamKick(), 40));
            l.add(e(new YouSkillSet.SecondWind(), 60));
            l.add(e(new DarkBlade(), Distortion.BLADE_LEVEL));
            if (!s.possessing.isEmpty()) {                                     // possessing someone: their powers
                if (s.possEl != null) { l.add(e(new YouSkillSet.Bolt(s.possEl, true), 0)); l.add(e(new YouSkillSet.Wave(s.possEl, true), 0)); }
                if (s.possLook.startsWith("char:")) {
                    CharacterType t = CharacterType.byId(s.possLook.substring(5));
                    for (SkillPool.Entry en : SkillPool.of(t)) l.add(new SkillPool.Entry(en.skill(), 0, en.season(), en.hideAt()));
                }
            }
        }
        if (s.knows(com.xenowarriors.you.YouLearn.STYLE_OF_LIFE)) l.add(new SkillPool.Entry(new com.xenowarriors.skill.ffr.KamatsuNorio(), 0, 3));
        if (s.knows(com.xenowarriors.you.YouLearn.MOONFALL)) l.add(e(new com.xenowarriors.lunar.MoonFallSkill(), 0));
        return List.copyOf(SkillPool.withoutDuplicates(l));
    }

    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.75F, 0.05F, 0.12F), 1.5F),
            BLACK = new DustParticleOptions(new Vector3f(0.05F, 0.02F, 0.08F), 2F);

    /** Possess (Corrupted Soul): into the person you look at - or, from Lv 300, a bonded party member. Used again: out. */
    public static class Possess implements Skill {
        public static final String ID = "soul_possess";
        @Override public String getId() { return ID; }
        @Override public Component getName() { return Component.literal("Possess"); }
        @Override public int getCooldownTicks() { return 20 * 20; }
        @Override public int getKarmaCost() { return 25; }
        @Override public float baseDamage() { return 0F; }
        @Override public boolean use(ServerPlayer p) {
            if (Possession.active(p)) { Possession.end(p, "You leave their body."); return true; }
            LivingEntity t = SkillTargeting.aimed(p, 8, 14);
            String why = Possession.why(p, t);
            if (why != null) { p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); return false; }
            return Possession.start(p, t);
        }
    }

    /** Dark Blade (Corrupted Soul, Lv 80): a blade made of the distortions in its soul, in its hand. Used again: put away. */
    public static class DarkBlade implements Skill {
        public static final String ID = "soul_dark_blade";
        @Override public String getId() { return ID; }
        @Override public Component getName() { return Component.literal("Dark Blade"); }
        @Override public int getCooldownTicks() { return 6 * 20; }
        @Override public int getKarmaCost() { return 15; }
        @Override public float baseDamage() { return DarkBladeItem.DAMAGE; }
        @Override public boolean use(ServerPlayer p) {
            if (DarkBladeItem.unsummon(p)) return true;
            ItemStack held = p.getMainHandItem();
            if (!held.isEmpty() && !p.getInventory().add(held.copy())) { p.displayClientMessage(Component.literal("No room to put away what you're holding").withStyle(ChatFormatting.RED), true); return false; }
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, DarkBladeItem.make(p));
            ServerLevel l = p.serverLevel();
            l.sendParticles(BLACK, p.getX(), p.getY() + 1.1, p.getZ(), 40, 0.4, 0.5, 0.4, 0);
            l.sendParticles(RED, p.getX(), p.getY() + 1.1, p.getZ(), 20, 0.3, 0.4, 0.3, 0);
            l.playSound(null, p.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.6F, 1.6F);
            p.displayClientMessage(Component.literal("Dark Blade - drawn from the distortions in your soul").withStyle(ChatFormatting.DARK_RED), true);
            return true;
        }
    }

    /** Soul Rend (a Corrupted Soul's ultimate): it tears at the souls of everyone around - heavy damage, and it heals on what it takes. */
    public static class SoulRend implements Skill {
        public static final float DAMAGE = 34F;
        @Override public String getId() { return "soul_rend"; }
        @Override public Component getName() { return Component.literal("Soul Rend"); }
        @Override public int getCooldownTicks() { return 90 * 20; }
        @Override public int getKarmaCost() { return 60; }
        @Override public float baseDamage() { return DAMAGE; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            List<LivingEntity> hit = com.xenowarriors.skill.sp.SpUtil.around(p, p.position(), 10);
            l.playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1F, 0.6F);
            Element dark = Element.CORRUPTION;
            com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.NOVA, dark, p.position(), 10F, 26);
            com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.BLAST, dark, p.position(), 5F, 24);
            com.xenowarriors.network.ElementFxPacket.on(l, com.xenowarriors.network.ElementFxPacket.AVATAR, dark, p, 1.1F, 50);
            com.xenowarriors.XwFx.send(l, com.xenowarriors.network.FxPacket.SHOCK, p.getX(), p.getY(), p.getZ(), 0x8A1040, 8F);
            com.xenowarriors.compat.Effeks.play(l, com.xenowarriors.compat.Effeks.DISORDER, p.position().add(0, 1, 0), 2F, p.getYRot());
            float healed = 0;
            for (LivingEntity t : hit) {
                if (com.xenowarriors.combat.Allies.isAlly(p, t)) continue;
                t.invulnerableTime = 0;
                if (t.hurt(p.damageSources().indirectMagic(p, p), DAMAGE)) healed += 2F;
                Vec3 out = t.position().add(0, t.getBbHeight() * 0.6, 0);             // (what's torn out of them, drawn back into it)
                com.xenowarriors.network.ElementFxPacket.to(l, com.xenowarriors.network.ElementFxPacket.BEAM, dark, out, p.position().add(0, 1.1, 0).subtract(out), 0.14F, 16);
                com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.PILLAR, dark, t.position(), 0.8F, 18);
                l.sendParticles(ParticleTypes.SOUL, t.getX(), t.getY() + 1, t.getZ(), 10, 0.3, 0.5, 0.3, 0.05);
            }
            if (healed > 0) p.heal(Math.min(10F, healed));
            return true;
        }
    }
}
