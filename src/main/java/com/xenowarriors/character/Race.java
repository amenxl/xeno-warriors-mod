package com.xenowarriors.character;

/**
 * The races of Xeno Warriors Recarnet (from the user): who a character is, separate from whether they can fly.
 * Rebringers were reincarnated by Kid as copies of Xeno; Xeno has traits of every race, but a Rebringer only takes a
 * race's traits when someone of that race passes their blood on (Kaeru took Fox Girl's: she's a Fox Kin with a tail).
 */
public enum Race {
    HUMAN("Human", 0xC0C0A0),
    MODIFIED_HUMAN("Modified Human", 0x7AD0C0),          // Government modifications: Ultima, Kyle, high-rank soldiers
    SKYLANDER("Skylander", 0x80C8FF),                    // angel descendants
    ARTIFICIAL_SKYLANDER("Artificial Skylander", 0xF080C0),   // a human made into one (Technica)
    DEMON_SKYLANDER("Demon Skylander", 0xC06080),        // a Skylander fused with a demon (Lexy, Kill)
    DEMON("Demon", 0xD04040),
    DEVIL("Devil", 0xA01020),                            // stronger than demons (Ai-oni, Duo)
    FOX_KIN("Fox Kin", 0xFF9A40),
    SEEDLING("Seedling", 0x70D050),
    REBRINGER("Rebringer", 0xFFB060),
    ANGEL("Angel", 0xFFF2B0),                            // what Skylanders descend from; creative-only for You characters for now
    YOU("You", 0xC8A0FF),                                // made by the Government to capture and control distortions
    ARTIFICIAL_DEMON("Artificial Demon", 0xB83A5A),      // a human the Government made into a demon (the prototype demons: Zack, Kaitlyn)
    DISTORTION("Distortion", 0x7828AA);                  // a made Distortion (Season 3): a Vessel, a Spell Caster or a Corrupted Soul (distortion.Distortion)

    /** The races a You character can be made as, in creator order. ANGEL needs creative mode. */
    public static final Race[] CREATABLE = {HUMAN, FOX_KIN, SEEDLING, SKYLANDER, DEMON, YOU, REBRINGER, ANGEL};

    /** Creator blurb: what this race is and what you get. */
    public String info() {
        return switch (this) {
            case HUMAN -> "The everyday people of Recarnet. No special traits, but humans grow into their element the fastest - and only humans can take a Government path later (Modified Human, Artificial Demon or Artificial Skylander).";
            case FOX_KIN -> "Fox people, like Fox Girl. Nimble healers: Fox Heal from the start, and the Kitsune attack grows through three tiers as you level.";
            case SEEDLING -> "Plant people. You heal while in water and live on sunlight instead of food - at night, carry Sunlight. If you fall, you become a seed: 30 seconds in water and you sprout back with half your health, but an enemy can break the seed. On Namek, under its three suns, a Seedling is enormously powerful.";
            case SKYLANDER -> "Angel descendants with wings. You can fly (H puts the wings away), and you choose a Lunar or Solar form that empowers you at night or by day.";
            case YOU -> "Made by the Government to capture and control distortions. Hardy and balanced; weaken a creature and Capture it to fight for you.";
            case REBRINGER -> "Copies of Xeno, brought back by Kid. A little better at everything (+5%), and once every 10 minutes a killing blow leaves you at 1 heart. Take the blood of a character of another race you're bonded with (75) to gain that race's passives - one race at a time. From Character Level 75: True Empathy (a passive, like Mikiko and Kaeru). They can use Wind; the other Skylander elements (Light, Crystal, Cloud) need Skylander or Angel blood.";
            case DEMON -> "Horned, with a human form to blend in (the transform key switches) - and only 1 in 5 are born with wings (wish for them on the Dragon Balls with DragonMineZ). Demons hit hard - and from Level 50, a demon's hunger can awaken them as a Devil.";
            case ANGEL -> "The first winged ones. Far stronger than anyone else from level 1, with seraph wings. Creative mode only - in survival, a Skylander can ascend to become one.";
            case DISTORTION -> "Born of a Distortion: a Vessel, a Spell Caster or a Corrupted Soul, each with its own strengths and weaknesses (Vessels beat Spell Casters, Spell Casters beat Souls, Souls beat Vessels).";
            default -> title;
        };
    }

    /** Elements a You character of this race may pick. */
    public com.xenowarriors.ka.Element[] elements() {
        return switch (this) {
            case SKYLANDER, ANGEL -> com.xenowarriors.ka.Element.SKYLANDER_YOU;
            case DEMON -> new com.xenowarriors.ka.Element[]{com.xenowarriors.ka.Element.FIRE, com.xenowarriors.ka.Element.SHADOW, com.xenowarriors.ka.Element.SMOKE, com.xenowarriors.ka.Element.POISON, com.xenowarriors.ka.Element.LIGHTNING};
            case SEEDLING -> new com.xenowarriors.ka.Element[]{com.xenowarriors.ka.Element.PLANT, com.xenowarriors.ka.Element.WATER, com.xenowarriors.ka.Element.EARTH, com.xenowarriors.ka.Element.LIGHT, com.xenowarriors.ka.Element.POISON};
            case FOX_KIN -> new com.xenowarriors.ka.Element[]{com.xenowarriors.ka.Element.FIRE, com.xenowarriors.ka.Element.WIND, com.xenowarriors.ka.Element.SOUND, com.xenowarriors.ka.Element.LIGHTNING, com.xenowarriors.ka.Element.ICE};
            case REBRINGER, DISTORTION -> REBRINGER_ELEMENTS;              // (a Distortion: only a Spell Caster uses one)
            default -> com.xenowarriors.ka.Element.HUMAN;
        };
    }

    /** Elements only Skylanders (and Angels) are born to: a Rebringer needs that blood for them. */
    public static final com.xenowarriors.ka.Element[] SKY_ONLY = {com.xenowarriors.ka.Element.LIGHT,
            com.xenowarriors.ka.Element.CRYSTAL, com.xenowarriors.ka.Element.CLOUD, com.xenowarriors.ka.Element.GRAVITY, com.xenowarriors.ka.Element.MOON};      // (Wind isn't: Fox Kin have it too, so a Rebringer can take it)
    /** A Rebringer (a copy of Xeno, who has every race's traits): every element the other races have, except the Skylanders' own. */
    public static final com.xenowarriors.ka.Element[] REBRINGER_ELEMENTS = {com.xenowarriors.ka.Element.FIRE, com.xenowarriors.ka.Element.WATER,
            com.xenowarriors.ka.Element.EARTH, com.xenowarriors.ka.Element.ICE, com.xenowarriors.ka.Element.LIGHTNING, com.xenowarriors.ka.Element.SOUND,
            com.xenowarriors.ka.Element.WIND, com.xenowarriors.ka.Element.PLANT, com.xenowarriors.ka.Element.METAL, com.xenowarriors.ka.Element.SMOKE, com.xenowarriors.ka.Element.SHADOW,
            com.xenowarriors.ka.Element.POISON};

    public static boolean skyOnly(com.xenowarriors.ka.Element e) { for (var x : SKY_ONLY) if (x == e) return true; return false; }

    /** Has wings and can fly (as a You character). */
    public boolean wings() { return this == SKYLANDER || this == ANGEL || this == DEMON || this == ARTIFICIAL_DEMON || this == DEVIL || skylanderKind(); }

    public final String title;
    public final int color;

    Race(String title, int color) { this.title = title; this.color = color; }

    /** Skylanders of any kind (born, made, or fused with a demon). */
    public boolean skylanderKind() { return this == SKYLANDER || this == ARTIFICIAL_SKYLANDER || this == DEMON_SKYLANDER; }

    /** The race of whoever this player is playing - a You character's own race, or their show character's. */
    public static Race of(net.minecraft.world.entity.player.Player p) {
        CharacterType t = ModCapabilities.getType(p);
        if (t == CharacterType.YOU) {
            var d = p.getCapability(ModCapabilities.PLAYER_CHARACTER).orElse(null);
            return d == null ? HUMAN : d.you().shown();
        }
        return of(t);
    }

    public static Race of(CharacterType t) {
        return switch (t) {
            case MIKIKO, KAERU, CHASE -> REBRINGER;                   // (Chase too - from the user)
            case ULTIMA -> MODIFIED_HUMAN;
            case TECHNICA -> ARTIFICIAL_SKYLANDER;
            case LEXY, KILL -> DEMON_SKYLANDER;
            case AIONI -> DEVIL;
            case KYLE -> MODIFIED_HUMAN;
            case ZACK, KAITLYN, AVA, PERSEPHONE -> ARTIFICIAL_DEMON;   // (made by the Government, not born demons - from the user)
            case SENJU -> SKYLANDER;
            case FOX_GIRL -> HUMAN;
            case SAINEA, KOIXEA -> SKYLANDER;
            case DEMON_BARRY -> DEMON;                       // (she gave her fox blood to Kaeru in the story - from the user)
            case RHALIX, KYRIE, MAX, SAM, LOGAN, KEITA, ATHREA, RANREA -> SKYLANDER;
            default -> HUMAN;                            // Stevie, Garry, Yuri, Zane
        };
    }

    /** The race as shown on screens (with blood a Rebringer has taken on). */
    public static String label(CharacterType t) {
        return t == CharacterType.KAERU ? "Rebringer (Fox Kin blood)" : of(t).title;
    }
}
