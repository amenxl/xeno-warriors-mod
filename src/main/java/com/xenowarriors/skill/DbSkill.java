package com.xenowarriors.skill;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * A Dragon Ball technique (DragonMineZ) sitting in a Xeno Warriors skill slot - see {@link com.xenowarriors.compat.DbSkills}.
 * No Karma and no cooldown of ours: DragonMineZ's own ki cost and cooldown apply.
 */
public final class DbSkill implements Skill {
    public final String techId, title;

    public DbSkill(String techId, String title) { this.techId = techId; this.title = title; }

    @Override public String getId() { return "dmz_" + techId; }
    @Override public int getCooldownTicks() { return 0; }
    @Override public int getKarmaCost() { return 0; }
    @Override public Component getName() { return Component.literal(title); }

    /** (A bot or a test calling it straight: started with no target.) */
    @Override public boolean use(ServerPlayer player) {
        for (int i = 0; i < com.xenowarriors.compat.DbSkills.SLOTS; i++)
            if (techId.equals(com.xenowarriors.compat.DbSkills.slotId(player, i))) return com.xenowarriors.compat.DbSkills.start(player, i, -1);
        return false;
    }
}
