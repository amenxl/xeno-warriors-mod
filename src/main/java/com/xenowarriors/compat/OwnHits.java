package com.xenowarriors.compat;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

/**
 * Hits this mod deals itself (a skill's kick, a wire, a combo's blow) as a player's attack. DragonMineZ takes every player
 * attack for a swing of what's in the hand: with anything that isn't a weapon to it (a gun, food, a block) the hit did
 * nothing, and a second one on the same target within 35 ms was dropped. Those rules are for swings, so our own hits
 * skip them (DragonMineZOwnHitsMixin).
 */
public final class OwnHits {
    private OwnHits() {}

    /** (Tests) hits let through that DragonMineZ would have dropped for the item in hand; and for coming too soon. */
    public static int hand, soon;
    /** (Tests) true = DragonMineZ's own rules, to compare. */
    public static boolean off;

    /** Whether the hurt() being handled right now was called by this mod's own code (not by a swing or another mod). */
    public static boolean ours(DamageSource src) {
        if (off || src == null || !(src.getEntity() instanceof Player) || !"player".equals(src.getMsgId())) return false;
        return StackWalker.getInstance().walk(frames -> {
            boolean[] in = new boolean[1];
            var caller = frames.limit(120).filter(f -> {
                String m = f.getMethodName();
                boolean hurt = m.equals("m_6469_") || m.equals("hurt");
                if (hurt) { in[0] = true; return false; }
                return in[0] && !(m.contains("$") && f.getClassName().startsWith("net.minecraft."));   // (past the mixins inside hurt(): who dealt it)
            }).findFirst();
            return caller.isPresent() && caller.get().getClassName().startsWith("com.xenowarriors.");
        });
    }
}
