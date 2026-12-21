package com.xenowarriors.distortion;

import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.Race;
import com.xenowarriors.you.You;
import com.xenowarriors.you.YouSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Made Distortions (Season 3, from the character creator's Distortions section): a Vessel, a Spell Caster or a
 * Corrupted Soul - the same three as the wild ones, with the same rock-paper-scissors (Vessels beat Spell Casters,
 * Spell Casters beat Souls, Souls beat Vessels: foes.TypeTriangle).
 * <ul>
 * <li>Vessel: lots of attack from the start (+4 attack damage), +6 health; its strikes can make the target dizzy; only
 *     a Vessel needs food. White Skin (a transformation, Lv {@value #WHITE_LEVEL}); Muscle Memory (a passive like True
 *     Empathy, Lv {@value #MUSCLE_LEVEL}).</li>
 * <li>Spell Caster: the only one with an element - and it hits harder (x{@value #CASTER_ELEMENT}); half again the max
 *     Karma; its elements can confuse. State of Mind (a transformation, Lv {@value #MIND_LEVEL}).</li>
 * <li>Corrupted Soul: weaker stats (-4 health, x{@value #SOUL_DAMAGE} damage) and less max Karma; starts as a floating
 *     ball - a body (the one made in the creator) at Lv {@value #BODY_LEVEL}; its attacks can drive a foe mad. Possession
 *     (people any time; bonded party members at Lv {@value #POSSESS_LEVEL}), the Dark Blade (Lv {@value #BLADE_LEVEL}),
 *     Demon Claw (a transformation, Lv {@value #CLAW_LEVEL}); eats Skylander wings like Mikiko.</li>
 * </ul>
 * Mikiko carries all three, so nothing of theirs works on him; and a Distortion is immune to its own kind's effect.
 */
public final class Distortion {
    private Distortion() {}

    public enum Kind {
        VESSEL("Vessel", 0x9A9AA8), CASTER("Spell Caster", 0x8A4AE8), SOUL("Corrupted Soul", 0xC8283A);
        public final String title; public final int color;
        Kind(String t, int c) { title = t; color = c; }
        public String info() {
            return switch (this) {
                case VESSEL -> "Hits hard from the start, and its strikes can leave a foe dizzy. The only kind that needs food. Strong against Spell Casters, weak to Souls. Later: Muscle Memory (dodges everything for a while) and White Skin.";
                case CASTER -> "The only kind with an element - and it hits harder - and more max Karma. Its elements can confuse a foe and its friends into fighting each other. Strong against Souls, weak to Vessels. Later: State of Mind.";
                case SOUL -> "Weaker, with less Karma - starts as a floating ball and grows its body at Lv 20. Its hits can drive a foe mad. Possesses people (and bonded party members at Lv 300), taking their element. Strong against Vessels, weak to Spell Casters. Later: Dark Blade and Demon Claw.";
            };
        }
    }

    public static final int BODY_LEVEL = 20, BLADE_LEVEL = 80, WHITE_LEVEL = 100, MIND_LEVEL = 100, MUSCLE_LEVEL = 120, CLAW_LEVEL = 150, POSSESS_LEVEL = 300;
    public static final float CASTER_ELEMENT = 1.35F, SOUL_DAMAGE = 0.85F, CASTER_KARMA = 1.5F, SOUL_KARMA = 0.7F;
    /** The season Distortions belong to (made ones too). */
    public static final int SEASON = 3;

    /** A slot's kind (null: not a Distortion). */
    public static Kind kind(YouSlot s) { return s == null || s.race != Race.DISTORTION ? null : Kind.values()[Math.max(0, Math.min(2, s.dkind))]; }

    /** A player's or a bot's kind, as a made Distortion (null: not one). Wild ones: foes.TypeTriangle. */
    public static Kind kind(Entity e) {
        if (e instanceof Player p) return kind(You.slot(p));
        if (e instanceof PartyBotEntity b && b.ownCharacter()) return kind(b.you());
        return null;
    }

    /** Anyone's kind - a made Distortion's, or a wild one's (Vessels, Spell Casters, C-souls, the Sleeping Dog). */
    public static Kind anyKind(Entity e) {
        Kind k = kind(e);
        if (k != null) return k;
        var t = com.xenowarriors.foes.TypeTriangle.of(e);
        if (t == null) return null;
        return switch (t) { case VESSEL -> Kind.VESSEL; case CASTER -> Kind.CASTER; case CSOUL -> Kind.SOUL; };
    }

    public static boolean is(Entity e, Kind k) { return kind(e) == k; }

    /** Mikiko - a player of him or his bot: he carries all three kinds, so none of their effects take. */
    public static boolean mikiko(Entity e) {
        if (e instanceof Player p) return (p.level().isClientSide ? You.clientType.apply(p) : ModCapabilities.getType(p)) == CharacterType.MIKIKO;
        return e instanceof PartyBotEntity b && b.character() == CharacterType.MIKIKO;
    }

    /** This one shrugs off that kind's effect: Mikiko, or a Distortion of the same kind (made or wild). */
    public static boolean immune(Entity e, Kind effectOf) { return mikiko(e) || anyKind(e) == effectOf; }

    /** May use an element: everyone but a made Vessel or Soul - a Soul only while possessing someone with one. */
    public static boolean usesElements(Player p) {
        YouSlot s = You.slot(p);
        Kind k = kind(s);
        if (k == null || k == Kind.CASTER) return true;
        return k == Kind.SOUL && s.possEl != null && !s.possessing.isEmpty();
    }

    /** Max Karma for this kind (Spell Casters more, Souls less). */
    public static float karmaMult(Player p) {
        Kind k = kind(You.slot(p));
        return k == Kind.CASTER ? CASTER_KARMA : k == Kind.SOUL ? SOUL_KARMA : 1F;
    }

    /** Extra max health for this kind. */
    public static double health(YouSlot s) {
        Kind k = kind(s);
        return k == null ? 0 : switch (k) { case VESSEL -> 6; case CASTER -> 2; case SOUL -> -4; };
    }

    /** Damage dealt, by kind (a Soul's weaker; Demon Claw makes up for it - DistortionForms). */
    public static float damageMult(Player p) {
        Kind k = kind(You.slot(p));
        return k == Kind.SOUL ? SOUL_DAMAGE : 1F;
    }

    /**
     * A Corrupted Soul shown as its floating ball: under Lv {@value #BODY_LEVEL}, or flying on its own flight (the
     * Soul's - a flight skill of another kind, like DragonMineZ's Fly, keeps its body). Not while possessing someone.
     */
    public static boolean ball(Player p, int characterLevel) {
        YouSlot s = You.slot(p);
        if (kind(s) != Kind.SOUL || !s.possessing.isEmpty()) return false;
        return characterLevel < BODY_LEVEL || p.getAbilities().flying;
    }
}
