package com.xenowarriors.compat.epicfight;

/** See mixin/compat/EpicFightComboFixMixin: a basic attack's combo counter kept in range. */
public final class EfComboFix {
    private EfComboFix() {}

    /** (Tests) counters put back in range. */
    public static int fixed;
    public static String lastFix = "-";

    public static void check(yesman.epicfight.skill.SkillContainer c, yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch patch) {
        try {
            if (c.getSlot() != yesman.epicfight.skill.SkillSlots.BASIC_ATTACK || patch == null) return;
            var key = yesman.epicfight.skill.SkillDataKeys.COMBO_COUNTER.get();
            var data = c.getDataManager();
            if (!data.hasData(key)) return;
            Integer n = data.getDataValue(key);
            if (n == null) return;
            int size = Integer.MAX_VALUE;
            var motions = patch.getHoldingItemCapability(net.minecraft.world.InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
            if (motions != null && !motions.isEmpty()) size = motions.size();
            if (n >= 0 && n < size) return;
            data.setDataSync(key, 0);
            fixed++;
            lastFix = n + " of " + (size == Integer.MAX_VALUE ? "?" : size);
        } catch (Throwable ignored) {}
    }
}
