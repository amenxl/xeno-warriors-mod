package com.xenowarriors.client.menu;

import net.minecraft.util.Mth;

/**
 * The character's body language in Character Customization (CharacterCustomScreen): a pose for each tab that keeps
 * moving a little, a move of its own when you arrive on a tab, and their reaction to a change of clothes.
 *
 * Poses are PortraitPoses arrays: head x,y,z | body x,y | right arm x,y,z | left arm x,y,z | right leg x,z |
 * left leg x,z | elbows right,left | knees right,left (radians; elbows negative = forearm up, knees positive = shin back).
 */
final class MenuPoses {
    private MenuPoses() {}

    static final int N = 19;
    /** Tab ids (as CharacterCustomScreen's). */
    static final int STATS = 0, SKILLS = 1, OUTFITS = 2, KA = 3, PASSIVES = 4, RL = 5, ABIL = 6;

    static float[] neutral() { return new float[]{0, 0, 0, 0, 0, 0, 0, .1F, 0, 0, -.1F, 0, .04F, 0, -.04F, -.1F, -.1F, 0, 0}; }

    /** A tab's pose at time {@code t} (seconds): each one breathes and moves a little. */
    static float[] base(int tab, float t) {
        float br = Mth.sin(t * 2.2F) * 0.03F;                                   // (breathing)
        return switch (tab) {
            // Stats: proud, hands on the hips, chin up - now and then a little nod
            case STATS -> {
                float nod = Math.max(0F, Mth.sin(t * 0.9F)) > 0.97F ? (Mth.sin(t * 0.9F) - 0.97F) * 6F : 0F;
                yield new float[]{-.12F + nod, Mth.sin(t * 0.45F) * 0.12F, 0F, -.04F + br * .5F, 0F,
                        .25F + br, .6F, .75F, .25F + br, -.6F, -.75F, 0F, .13F, 0F, -.13F, -1.6F, -1.6F, 0F, 0F};
            }
            // Skills: presenting a move
            case SKILLS -> new float[]{.22F + br, .25F, 0F, 0F, .25F, -1.15F + br, .2F, 1.0F, .2F, -.6F, -.75F, -.15F, .15F, .15F, -.12F, -.3F, -1.6F, .12F, .1F};
            // Passives: calm and focused - palms together, eyes down, slow deep breaths
            case PASSIVES -> {
                float deep = Mth.sin(t * 1.1F) * 0.06F;
                yield new float[]{.3F + deep * .5F, 0F, 0F, .02F, 0F, -1.05F + deep, -.5F, 0F, -1.05F + deep, .5F, 0F, 0F, .06F, 0F, -.06F, -1.05F, -1.05F, 0F, 0F};
            }
            // Mid-click: a fighting stance - a quick jab every couple of seconds
            case RL -> {
                float ph = (t % 2.6F) / 2.6F, jab = ph < 0.12F ? Mth.sin(ph / 0.12F * Mth.PI) : 0F;
                yield new float[]{.05F, .3F, 0F, .05F, .3F + jab * .2F, -1.3F - jab * .3F + br, -.25F, 0F, -1.1F + br, .3F, -.1F,
                        -.3F, .1F, .3F, -.1F, -1.9F + jab * 1.8F, -1.9F, .3F, .35F};
            }
            // Abilities: thinking it over - hand to the chin, head tilting one way, then the other
            case ABIL -> {
                float tilt = Mth.sin(t * 0.6F);
                yield new float[]{.08F, tilt * .15F, .14F * tilt, 0F, 0F, -1.05F + br, -.55F, .1F, -.45F, .65F, -.1F, 0F, .08F, 0F, -.08F, -2.15F, -1.35F, 0F, 0F};
            }
            // Outfits: relaxed, weight shifting from foot to foot (they turn slowly so you see it all)
            case OUTFITS -> {
                float sh = Mth.sin(t * 0.8F);
                yield new float[]{0F, 0F, sh * .05F, 0F, 0F, br, 0F, .14F + sh * .04F, br, 0F, -.14F + sh * .04F, 0F, .05F + sh * .03F, 0F, -.05F + sh * .03F, -.15F, -.15F, Math.max(0F, sh) * .15F, Math.max(0F, -sh) * .15F};
            }
            // KAs / Last resort: gathering power
            case KA -> new float[]{.15F, 0F, 0F, .1F, -.4F, .35F + br, -.9F, .25F, .25F - br, -.4F, .1F, .5F, .15F, -.6F, -.12F, -1.2F, -1.4F, .2F, .7F};
            default -> neutral();
        };
    }

    /** The move on arriving at a tab: added on top while it plays (0 -> full -> 0). */
    static float[] accent(int tab) {
        float[] a = new float[N];
        switch (tab) {
            case STATS -> { a[5] = -2.2F; a[7] = .2F; a[15] = 1.2F; a[0] = -.25F; }                      // a fist pump
            case SKILLS -> { a[7] = 1.2F; a[10] = -1.2F; a[15] = 1.3F; a[16] = 1.3F; }                     // arms out for the spin
            case PASSIVES -> { a[7] = 1.1F; a[10] = -1.1F; a[5] = 1F; a[8] = 1F; a[0] = -.4F; a[15] = 1F; a[16] = 1F; }   // a deep breath in
            case RL -> { a[11] = -.5F; a[17] = .4F; a[3] = .15F; a[5] = -.4F; a[15] = 1.5F; }              // a step in, a punch
            case ABIL -> { a[5] = -1.5F; a[15] = -.3F; a[2] = .25F; a[0] = -.15F; }                        // scratching their head
            case OUTFITS -> { a[7] = .9F; a[10] = -.9F; a[0] = -.15F; }                                    // a twirl to show it off
            case KA -> { a[17] = .9F; a[18] = .9F; a[3] = .25F; a[5] = .6F; a[8] = .6F; a[0] = .3F; }    // crouch and rise
            default -> {}
        }
        return a;
    }

    /** Degrees they turn on arriving (a full spin for some tabs). */
    static float spin(int tab) { return SPIN; }
    /** Every tab change: a full spin (which way: the way you're going along the tabs). */
    static final float SPIN = 360F;

    /**
     * The face for a tab's pose {@code t} seconds in, {@code pk} seconds after arriving: the arrival move's face first,
     * then the pose's own - with a blink now and then.
     */
    static String face(int tab, float t, float pk) {
        if (pk < 0.75F) return switch (tab) {                                   // the arrival move
            case STATS -> "excited";                                            // (the fist pump)
            case SKILLS -> "grin";                                              // (the spin)
            case PASSIVES -> "calm";                                            // (the deep breath in)
            case RL -> "shout";                                                 // (the step in and punch)
            case ABIL -> "nervous";                                             // (scratching their head)
            case OUTFITS -> "happy";                                            // (the twirl)
            case KA -> "powerup";                                               // (crouch and rise)
            default -> null;
        };
        if (tab != PASSIVES && (t % 4.3F) < 0.14F) return "blink";               // (a blink now and then - not with eyes already shut)
        return switch (tab) {
            case STATS -> "smug";                                               // proud, hands on hips
            case SKILLS -> "determined";                                        // presenting a move
            case PASSIVES -> "meditate";                                        // calm, eyes closed
            case RL -> (t % 2.6F) / 2.6F < 0.12F ? "shout" : "fierce";          // fighting stance - a shout with each jab
            case ABIL -> "thinking";                                            // hand to the chin
            case OUTFITS -> "happy";                                            // showing it off
            case KA -> "concentrate";                                           // gathering power
            default -> null;
        };
    }

    /** How far they hop (fractions of their size; negative = dip) on arriving. */
    static float hop(int tab) { return switch (tab) { case STATS -> 0.06F; case SKILLS -> 0.08F; case KA -> -0.05F; case ABIL -> 0F; default -> 0.02F; }; }

    // ------------------------------------------------------------------ new clothes

    static final float REACT_S = 2.8F;

    /** How much the reaction shows (0..1) {@code s} seconds in. */
    static float reactWeight(float s) {
        if (s < 0 || s > REACT_S) return 0F;
        return Math.min(1F, Math.min(s / 0.25F, (REACT_S - s) / 0.45F));
    }

    /** Excited: looks down at the new clothes (one side, then the other), then a happy little cheer. */
    static float[] excited(float s, float t) {
        if (s < 1.3F) {                                                          // looking themselves over
            float look = Mth.sin(s * 5F);
            return new float[]{.55F, look * .45F, 0F, .08F, look * .15F, -.35F, .1F, .55F, -.35F, -.1F, -.55F, 0F, .05F, 0F, -.05F, -.9F, -.9F, 0F, 0F};
        }
        float c = (s - 1.3F) * 9F, bounce = Math.abs(Mth.sin(c));               // arms up, bouncing
        return new float[]{-.3F, Mth.sin(s * 3F) * .1F, 0F, -.06F, 0F, -2.75F + bounce * .25F, 0F, .35F, -2.75F + bounce * .25F, 0F, -.35F,
                0F, .1F, 0F, -.1F, -.3F - bounce * .4F, -.3F - bounce * .4F, bounce * .2F, bounce * .2F};
    }

    /** How high they bounce (fractions of their size) {@code s} seconds into being excited. */
    static float excitedHop(float s) { return s < 1.3F || s > REACT_S - 0.3F ? 0F : Math.abs(Mth.sin((s - 1.3F) * 9F)) * 0.05F; }

    /** Bored: back in the old clothes - a slump, a shrug, a sigh, looking away. */
    static float[] bored(float s, float t) {
        float shrug = s > 0.5F && s < 1.4F ? Mth.sin((s - 0.5F) / 0.9F * Mth.PI) : 0F;
        float sigh = Mth.sin(s * 1.6F) * 0.05F;
        return new float[]{.2F + sigh, -.45F, .22F, .14F + sigh, -.1F, .05F, 0F, .08F + shrug * .45F, .05F, 0F, -.08F - shrug * .45F,
                0F, .04F, -.05F, -.06F, -.05F - shrug * .9F, -.05F - shrug * .9F, 0F, .22F};
    }

    static void lerp(float[] out, float[] a, float[] b, float k) { for (int i = 0; i < N; i++) out[i] = a[i] + (b[i] - a[i]) * k; }
}
