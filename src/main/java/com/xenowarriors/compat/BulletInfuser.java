package com.xenowarriors.compat;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.ka.Element;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Bullet Element Infuser (an ability, bought with APL - apl.Apl): your element rides on your bullets. Whoever your
 * gun hits (TACZ guns, and the guns Mikiko and Rhalix summon) gets your element's effect - fire burns, ice freezes,
 * lightning stuns... (ka.Elements.status). It costs a lot: 100 APL to learn, and {@link #KARMA} Karma for every infused
 * hit (none left: plain bullets till it's back). One target takes it at most every {@link #GAP} ticks (a shotgun's
 * pellets infuse once). On the toggle wheel, so it can be switched off.
 * <p>Whose element: your own character's (its second one too, now and then), or the elements a character fights with.
 */
public final class BulletInfuser {
    private BulletInfuser() {}

    public static final float KARMA = 6F, POWER = 1F;
    public static final int GAP = 10;
    private static final String LAST = "xw_infused_at";

    /** (Tests) infused hits; hits with no Karma to pay for it. */
    public static int infused, broke;

    /** This character's elements for its bullets (none: it can't learn the ability). */
    public static Element[] elements(Player p) {
        CharacterType t = ModCapabilities.getType(p);
        if (t == CharacterType.YOU) {
            var s = com.xenowarriors.you.You.slot(p);
            if (s == null) return new Element[0];
            if (!com.xenowarriors.distortion.Distortion.usesElements(p)) return new Element[0];            // (a Vessel or a Soul: no element - a Soul in someone's body: theirs)
            if (com.xenowarriors.distortion.Distortion.kind(s) == com.xenowarriors.distortion.Distortion.Kind.SOUL) return s.possEl == null ? new Element[0] : new Element[]{s.possEl};
            return s.element2 != null && s.element2 != s.element ? new Element[]{s.element, s.element2} : new Element[]{s.element};
        }
        Element tagged = com.xenowarriors.ka.Elements.of(p);
        if (tagged != null) return new Element[]{tagged};
        return ofCharacter(t.getId());
    }

    /** A show character's elements (by its id). */
    public static Element[] ofCharacter(String id) {
        return switch (id) {
            case "mikiko" -> new Element[]{Element.FIRE, Element.WIND};
            case "rhalix", "kyrie", "technica" -> new Element[]{Element.GRAVITY};
            case "kaeru" -> new Element[]{Element.SOUND};
            case "max" -> new Element[]{Element.WIND, Element.MOON};
            case "zane" -> new Element[]{Element.FIRE, Element.ICE, Element.LIGHTNING};
            case "logan" -> new Element[]{Element.LIGHTNING};
            case "zack", "persephone" -> new Element[]{Element.SHADOW};
            case "senju" -> new Element[]{Element.WIND};
            case "ava" -> new Element[]{Element.FIRE};
            default -> new Element[0];
        };
    }

    public static boolean hasElement(Player p) { return elements(p).length > 0; }

    /** A gun hit of this player's: their element on it, if they have the ability on and the Karma for it. */
    public static void hit(ServerPlayer p, LivingEntity t) {
        if (t == null || t == p || !t.isAlive() || p instanceof net.minecraftforge.common.util.FakePlayer) return;
        if (com.xenowarriors.apl.Apl.rank(p, com.xenowarriors.apl.Apl.Ability.BULLET_INFUSER) <= 0) return;
        if (!com.xenowarriors.toggle.Toggles.enabled(p, com.xenowarriors.toggle.Toggles.Entry.BULLET_INFUSER)) return;
        if (com.xenowarriors.ka.Elements.allyOf(p, t)) return;
        Element[] els = elements(p);
        if (els.length == 0) return;
        long now = t.level().getGameTime();
        if (now - t.getPersistentData().getLong(LAST) < GAP && t.getPersistentData().contains(LAST)) return;   // (just infused: one at a time)
        if (!p.isCreative()) {
            if (!com.xenowarriors.karma.Karma.has(p, KARMA)) {
                broke++;
                if (p.tickCount % 40 < 2) p.displayClientMessage(Component.literal("Not enough Karma to infuse your bullets").withStyle(ChatFormatting.RED), true);
                return;
            }
            com.xenowarriors.karma.Karma.add(p, -KARMA);
        }
        t.getPersistentData().putLong(LAST, now);
        Element el = els.length == 1 ? els[0] : els[p.getRandom().nextInt(els.length)];
        com.xenowarriors.ka.Elements.status(p, t, el, POWER);
        infused++;
        if (t.level() instanceof ServerLevel l) {
            var c = new org.joml.Vector3f((el.color >> 16 & 255) / 255F, (el.color >> 8 & 255) / 255F, (el.color & 255) / 255F);
            l.sendParticles(new DustParticleOptions(c, 1.2F), t.getX(), t.getY() + t.getBbHeight() * 0.6, t.getZ(), 10, 0.3, 0.4, 0.3, 0.02);
        }
    }
}
