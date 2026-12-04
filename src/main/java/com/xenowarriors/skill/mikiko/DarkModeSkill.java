package com.xenowarriors.skill.mikiko;

import com.xenowarriors.skill.Skill;
import net.minecraft.server.level.ServerPlayer;

/** Dark Mode: Mikiko's C-soul form, on and off (mikiko/DarkMode). The Karma's paid as he goes dark, not here. */
public class DarkModeSkill implements Skill {
    @Override public String getId() { return "dark_mode"; }
    @Override public int getCooldownTicks() { return 3 * 20; }
    @Override public int getKarmaCost() { return 0; }
    @Override public boolean use(ServerPlayer p) { return com.xenowarriors.mikiko.DarkMode.toggle(p); }
}
