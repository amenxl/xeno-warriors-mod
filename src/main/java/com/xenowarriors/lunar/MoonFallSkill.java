package com.xenowarriors.lunar;

import com.xenowarriors.skill.Skill;
import net.minecraft.server.level.ServerPlayer;

/** Moon Fall as a skill of its own: a Lunar Skylander of yours with Gravity and Moon learns it (YouLearn). */
public class MoonFallSkill implements Skill {
    @Override public String getId() { return "moon_fall"; }
    @Override public int getCooldownTicks() { return 40 * 20; }
    @Override public int getKarmaCost() { return MoonFall.KARMA; }
    @Override public boolean use(ServerPlayer p) { return MoonFall.cast(p); }
}
