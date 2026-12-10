package com.xenowarriors.client;

import com.xenowarriors.anim.Poses;
import net.minecraft.world.entity.player.Player;

/**
 * Faces while dancing and rapping: each Kamatsu Norio Style of Life dance (and a dance-off) has its own pair - nodding
 * along to the Head dance, a wink to the Chika one, a grin pumping, smug shuffling, humming over to them - swapped on
 * the beat with the odd blink; rapping, a shout into the mic, a smug point, laughing on the hype; their turn, a smirk
 * that goes unimpressed.
 */
public final class StyleFace {
    private StyleFace() {}

    /** (Tests) faces given. */
    public static int given;

    public static String face(Player p) {
        int pose = EntityPoses.action(p);
        String[] two = switch (pose) {
            case Poses.DANCE_ARMS -> new String[]{"happy", "sing"};
            case Poses.DANCE_HEAD -> new String[]{"headbang", "rhythm"};
            case Poses.DANCE_CHIKA -> new String[]{"wink", "sparkle"};
            case Poses.DANCE_PUMP -> new String[]{"grin", "excited"};
            case Poses.DANCE_SHUFFLE -> new String[]{"smug", "whistle"};
            case Poses.DANCE_WALK -> new String[]{"smirk", "hum"};
            case Poses.RAP_SPIT -> new String[]{"shout", "sing"};
            case Poses.RAP_POINT -> new String[]{"smug", "shout"};
            case Poses.RAP_HYPE -> new String[]{"laugh", "excited"};
            case Poses.RAP_LISTEN -> new String[]{"smirk", "irritated"};
            default -> null;
        };
        if (two == null) return null;
        int t = p.tickCount + p.getId() * 7;
        given++;
        if (t % 60 < 3) return "blink";                                          // (the odd blink)
        return two[(t / 16) % 2];
    }
}
