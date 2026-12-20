package com.xenowarriors.you;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.ka.Element;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Skills your own character can be taught (kept on its slot - YouSlot.learned - and added to its skills, YouSkills):
 * <ul>
 * <li><b>Kamatsu Norio Style of Life</b> - finish both Garry's and Stevie's rap practice (side missions), or talk to
 * Komatsu Norio himself at his Disco Dojo (Pine Cone City) - or a close bond with Mikiko (75), with Season 3 unlocked:
 * he teaches it.</li>
 * <li><b>Blazing Wind</b> (an ultimate) - with Wind and Fire (its element and second element, either way round) and a
 * close bond with Mikiko: he teaches it.</li>
 * <li><b>Endless Style of Life</b> (an ultimate) - max bond with Mikiko, Stevie and Garry, Season 3 unlocked: the three of
 * them teach it.</li>
 * <li><b>Moon Fall</b> - a Skylander on the Lunar path with Gravity and Moon: the moon itself answers.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class YouLearn {
    private YouLearn() {}

    public static final String STYLE_OF_LIFE = "kamatsu_norio", BLAZING_WIND = "blazing_wind", MOONFALL = "moon_fall", ENDLESS_STYLE = "endless_style";
    /** The bond with Mikiko it takes for him to teach Blazing Wind. */
    public static final int MIKIKO_BOND = 50;
    /** The bond with Mikiko it takes for him to teach Kamatsu Norio Style of Life (Season 3 must be unlocked). */
    public static final int STYLE_BOND = 75;
    /** (Tests) skills taught. */
    public static int taught;

    /** This player's own character learns it (from {@code who}). False if it isn't one of yours, or knows it already. */
    public static boolean teach(ServerPlayer p, String id, String what, String who) {
        YouSlot s = You.slot(p);
        if (s == null || s.knows(id)) return false;
        s.learned = s.learned.isEmpty() ? id : s.learned + "," + id;
        YouPaths.changed(p);
        taught++;
        p.sendSystemMessage(Component.literal(s.name + " learned " + what + " from " + who + "! It's in your skills now (Character Customization > Skills).").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        p.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.8, 0.5, 0.3);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1F, 1.1F);
        return true;
    }

    /** Both of these, either way round (its element and its second element). */
    static boolean hasBoth(YouSlot s, Element a, Element b) {
        return s.element == a && s.element2 == b || s.element == b && s.element2 == a;
    }

    /** Ready for Blazing Wind: Wind and Fire, and close to Mikiko. */
    public static boolean blazingReady(ServerPlayer p, YouSlot s) {
        return hasBoth(s, Element.WIND, Element.FIRE) && com.xenowarriors.party.Bonds.level(p, "mikiko") >= MIKIKO_BOND;
    }

    /** Ready for Style of Life from Mikiko: Season 3 unlocked (it's the Freedom Fighters'), and a close bond with him. */
    public static boolean styleReady(ServerPlayer p) {
        return com.xenowarriors.character.Seasons.unlocked(p.server, 3) && com.xenowarriors.party.Bonds.level(p, "mikiko") >= STYLE_BOND;
    }

    /** Ready for Endless Style of Life: Season 3, and max bond with Mikiko, Stevie and Garry. */
    public static boolean endlessReady(ServerPlayer p) {
        if (!com.xenowarriors.character.Seasons.unlocked(p.server, 3)) return false;
        for (String c : new String[]{"mikiko", "stevie", "garry"}) if (com.xenowarriors.party.Bonds.level(p, c) < com.xenowarriors.party.Bonds.MAX) return false;
        return true;
    }

    /** Ready for Moon Fall: a Skylander on the Lunar path, with Gravity and Moon. */
    public static boolean moonReady(YouSlot s) {
        return s.skylander() && s.form == YouSlot.FORM_LUNAR && hasBoth(s, Element.GRAVITY, Element.MOON);
    }

    /** Now and then: what your character's ready to be taught by now, it learns. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 100 != 41) return;
        check(p);
    }

    public static void check(ServerPlayer p) {
        YouSlot s = You.slot(p);
        if (s == null) return;
        if (!s.knows(BLAZING_WIND) && blazingReady(p, s)) teach(p, BLAZING_WIND, "Blazing Wind (an ultimate)", "Mikiko");
        if (!s.knows(MOONFALL) && moonReady(s)) teach(p, MOONFALL, "Moon Fall", "the moon");
        if (!s.knows(STYLE_OF_LIFE) && styleReady(p)) teach(p, STYLE_OF_LIFE, "Kamatsu Norio Style of Life", "Mikiko");
        if (!s.knows(ENDLESS_STYLE) && endlessReady(p)) teach(p, ENDLESS_STYLE, "Endless Style of Life (an ultimate)", "Mikiko, Stevie and Garry");
    }
}
