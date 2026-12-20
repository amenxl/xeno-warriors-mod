package com.xenowarriors.skill;

import java.util.Map;
import java.util.Set;

/**
 * What a skill's damage grows with: <b>Strike</b> skills (punches, kicks, dashes, slashes, throws, grabs) with the
 * Attack stat; everything else - blasts, beams, elements, magic - with Karma Damage (stats/KarmaPower). A strike's hits
 * level Attack, never Karma Damage; and every strike ends with a Karma finisher (StrikeFinish): 10% of what it did,
 * as Karma Damage. Strikes that carry an element say so ({@link #element}).
 */
public final class SkillTypes {
    private SkillTypes() {}

    /** The Karma finisher's own id (its damage scales with Karma Damage, but it doesn't level it). */
    public static final String FINISHER = "strike_karma";

    public static final Set<String> STRIKES = Set.of(
            "you_strike", "kitsune", "kitsune_attack", "kitsune_tier3", "kitsune4", "kitsune_throw", "dance_kick", "fox_palm", "fox_step",
            "assassins_takedown", "batter_up", "body_slam", "broom_smack", "dagger_flurry", "dagger_throw", "demon_claw", "devil_dash", "disco_kick",
            "dream_kick", "fathers_blade", "freak_punch", "ground_pound", "haymaker", "hellclaw_rend", "horn_charge", "impale", "iron_embrace",
            "iron_grip", "knife_throw", "knight_charge", "lazy_slash", "mass_cut", "maynaya_crash", "parasol_thrust", "petal_waltz", "quake_slam",
            "rapid_vampire_slice", "rapier_thrust", "red_slash", "royal_haymaker", "shadow_pounce", "shadow_slash", "sword_draw", "table_breaker",
            "twin_blade", "twin_flurry", "wing_rush", "kamatsu_norio", "curtsy_step");

    /** Strikes with an element in them too (shown in the skill's details). */
    private static final Map<String, String> ELEMENT = Map.ofEntries(
            Map.entry("kitsune", "Fire"), Map.entry("kitsune_attack", "Fire"), Map.entry("kitsune_tier3", "Fire"), Map.entry("kitsune4", "Fire"),
            Map.entry("kitsune_throw", "Fire"), Map.entry("devil_dash", "Devil flame"), Map.entry("hellclaw_rend", "Devil flame"),
            Map.entry("wing_rush", "Wind"), Map.entry("maynaya_crash", "Wind"), Map.entry("demon_claw", "Shadow"), Map.entry("shadow_slash", "Shadow"),
            Map.entry("shadow_pounce", "Shadow"), Map.entry("rapid_vampire_slice", "Blood"));

    /** A strike (Attack) - or not (Karma Damage). Custom strikes can be added (StrikeSkills marks its own). */
    public static boolean strike(String id) { return id != null && (STRIKES.contains(id) || EXTRA.contains(id)); }

    /** More strike ids registered by the strike skills themselves. */
    static final java.util.Set<String> EXTRA = new java.util.HashSet<>();
    public static void addStrike(String id) { EXTRA.add(id); }

    /** The stat its damage grows with. */
    public static String stat(String id) { return strike(id) ? "Attack" : "Karma Damage"; }

    /** The element a strike carries, or null. */
    public static String element(String id) { return ELEMENT.get(id); }
}
