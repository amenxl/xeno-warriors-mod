package com.xenowarriors.race;

import com.xenowarriors.character.Race;

import java.util.ArrayList;
import java.util.List;

/** The race passives, in words (the Race row's tooltip in Character Customization, the guide). */
public final class RacePassiveText {
    private RacePassiveText() {}

    public static List<String> lines(Race r) {
        return switch (r) {
            case HUMAN -> List.of("Adaptable: +10% EXP", "Grit: under 30% health, 15% less damage", "Quick learner: skills level 20% faster");
            case MODIFIED_HUMAN -> List.of("Reinforced: +4 armor toughness, half knockback", "Combat stims: dropping under 40% health gives Speed + Regeneration (once a minute)",
                    "Government ID: Government agents leave you alone unless you attack them");
            case SKYLANDER -> List.of("Featherfall: no fall damage", "Sky born: +15% damage in the air", "Lunar / Solar (Lv 80): +10% damage and speed at night (Lunar) or by day (Solar)");
            case ARTIFICIAL_SKYLANDER -> List.of("Featherfall: no fall damage", "Self-repair: 8 seconds out of a fight, a heart back every 2 seconds");
            case DEMON_SKYLANDER -> List.of("Featherfall: no fall damage", "Bloodthirst: each kill heals 2 hearts", "Dark half: +15% damage at night, -5% by day");
            case DEMON -> List.of("Hellborn: half damage from fire and lava", "Bloodthirst: each kill heals 2 hearts", "Fearsome (Lv 300): weak mobs sometimes run from you",
                    "Wings: 1 in 5 are born with them (Featherfall)");
            case ARTIFICIAL_DEMON -> List.of("Fire-resistant: half damage from fire", "Unstable: 10% of hits set the target on fire", "Wings: 1 in 10 are made with them (Featherfall)");
            case DEVIL -> List.of("Featherfall: no fall damage", "Hellborn: half damage from fire and lava", "Devourer: each kill heals 3 hearts and gives 10 Karma",
                    "Dread aura: enemies within 4 blocks are weakened");
            case FOX_KIN -> List.of("Nimble: +10% speed, sometimes dodges a melee hit", "Keen nose: sneak to see creatures and players near you glow", "Fox Heal");
            case REBRINGER -> List.of("Xeno's echo: +5% to everything", "Rebirth: once every 10 minutes, a killing blow leaves you at 1 heart",
                    "Borrowed blood: the passives of a race whose blood you took");
            case SEEDLING -> List.of("Photosynthesis: heal slowly in direct sunlight", "Rooted: stand still on grass or dirt for 2 seconds - Resistance I");
            case YOU -> List.of("Distortion-proof: 25% less damage from magic, Karma and skills", "Capture expert: creatures are easier to Capture");
            case ANGEL -> List.of("Featherfall: no fall damage", "Holy light: +25% damage to undead");
            case DISTORTION -> List.of("Distortion: a Vessel, Spell Caster or Corrupted Soul (see its kind)", "Immune to its own kind's effect (dizzy, confusion or madness)",
                    "Eats corrupted shards for XP");
        };
    }

    /** The tooltip: their race's passives, and a borrowed blood's. */
    public static List<String> tooltip(Race race, Race blood) {
        List<String> l = new ArrayList<>();
        l.add(race.title + " passives:");
        for (String s : lines(race)) l.add("  " + s);
        if (blood != null && blood != race) {
            l.add(blood.title + " blood:");
            for (String s : lines(blood)) l.add("  " + s);
        }
        return l;
    }
}
