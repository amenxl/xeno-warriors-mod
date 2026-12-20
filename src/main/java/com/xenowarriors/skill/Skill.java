package com.xenowarriors.skill;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** One character skill. Each character has 5 slots; slot 5 is the ultimate. */
public interface Skill {
    /** Used for the name in the lang file: skill.xenowarriors.<id> */
    String getId();

    int getCooldownTicks();

    /** Karma it takes to use the skill. Cooldowns still apply on top of this. */
    default int getKarmaCost() {
        return 20;
    }

    /** The cost for this player right now (some skills change it - KA Release costs what the enemy's KA took). */
    default int getKarmaCost(ServerPlayer player) {
        return getKarmaCost();
    }

    /**
     * Called every time the key is pressed, even during cooldown, before {@link #use}.
     * Return true if the press was used up here (for example, powering up a skill that's already active).
     */
    default boolean tryRecast(ServerPlayer player) {
        return false;
    }

    /** Blasts that can clash with an enemy's element (or another player's blast): their color, or -1 if this skill doesn't clash. */
    default int clashColor() {
        return -1;
    }

    /** False for a skill whose first press only gets ready (its blast goes out on a later press - that press clashes instead). */
    default boolean clashesOnUse() {
        return true;
    }

    /** Its cooldown for this player right now (asked after it's used - Karma Blast Barrage overheats). */
    default int getCooldownTicks(ServerPlayer player) {
        return getCooldownTicks();
    }
    /** Cost and cooldown used exactly as given - no ability-tier scaling, no middle-click discount (Karma Blast Barrage's shots). */
    default boolean unscaled(ServerPlayer player) {
        return false;
    }
    /** Held down on the middle click, it keeps firing (Karma Blast at tier 3+). */
    default boolean holdFire(ServerPlayer player) {
        return false;
    }
    /** Its name at this ability tier (some change at a tier: Karma Blast Barrage). */
    default Component getName(int tier) {
        return getName();
    }
    /** Its picture at this ability tier (textures/gui/skill/&lt;this&gt;.png; default its id). */
    default String iconId(int tier) {
        return getId();
    }

    /** Use the skill. Return true if it was used, which starts the cooldown. */
    boolean use(ServerPlayer player);

    /**
     * The damage one use does to a single target before DragonMineZ / race / tier scaling (-1: not stated - the skills
     * menu then shows what it really did, measured from your own uses; see SkillDamage).
     */
    default float baseDamage() {
        return -1F;
    }

    default Component getName() {
        return Component.translatable("skill.xenowarriors." + getId());
    }
}
