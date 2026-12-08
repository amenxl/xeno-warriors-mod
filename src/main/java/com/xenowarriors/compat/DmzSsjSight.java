package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

/**
 * With DragonMineZ: a Saiyan who hasn't gone Super Saiyan yet can learn it by seeing someone else in it - a player
 * seeing a bot or another player, a bot seeing you. Rare (a small chance every 5 seconds they watch); a Rebringer
 * (Mikiko, Kaeru, a Rebringer of your own) picks it up far more easily - copies of Xeno learn by watching.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DmzSsjSight {
    private DmzSsjSight() {}

    /** The chance each 5 seconds of watching (1 in this many): a Saiyan, a Rebringer Saiyan. */
    public static final int ODDS = 200, REBRINGER_ODDS = 20;
    public static final double SEE = 24;
    /** (Tests) learned by seeing it; force the next roll. */
    public static int learned;
    public static boolean forceForTest;

    /** In a Super Saiyan form (any grade of it). */
    static boolean inSsj(LivingEntity e) {
        String f = null;
        if (e instanceof ServerPlayer sp && !(sp instanceof FakePlayer)) f = DmzBotPower.playerForm(sp);
        else if (e instanceof PartyBotEntity b) { String[] g = DmzBotPower.formOf(b); f = g == null ? null : g[1]; }
        if (f == null) return false;
        f = f.toLowerCase(Locale.ROOT);
        return f.startsWith("supersaiyan") || f.startsWith("ssj");
    }

    /** Someone else close by, in sight, in Super Saiyan. */
    static LivingEntity seen(LivingEntity who) {
        for (LivingEntity e : who.level().getEntitiesOfClass(LivingEntity.class, who.getBoundingBox().inflate(SEE),
                x -> x != who && x.isAlive() && (x instanceof ServerPlayer || x instanceof PartyBotEntity)))
            if (inSsj(e) && who.hasLineOfSight(e)) return e;
        return null;
    }

    static boolean lucky(LivingEntity who) {
        if (forceForTest) { forceForTest = false; return true; }
        boolean reb = com.xenowarriors.race.RacePassives.race(who) == com.xenowarriors.character.Race.REBRINGER;
        return who.getRandom().nextInt(reb ? REBRINGER_ODDS : ODDS) == 0;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 100 != 41
                || !DmzBotForms.ready() || DmzPerCharacter.viewing(p) != null) return;
        // you, seeing someone
        LivingEntity s = seen(p);
        if (s != null && DmzBotForms.ssjCanLearn(p) && lucky(p) && DmzBotForms.ssjLearn(p)) {
            learned++;
            show(p);
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(5, 50, 12));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal("SUPER SAIYAN!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal("Seeing " + s.getName().getString() + " do it woke it in you").withStyle(ChatFormatting.YELLOW)));
            p.sendSystemMessage(Component.literal("You learned Super Saiyan by seeing " + s.getName().getString() + " transform.").withStyle(ChatFormatting.GOLD));
        }
        // your bots, seeing someone (you, each other, another player's)
        for (PartyBotEntity b : PartyBots.bots(p)) {
            if (b.journey() || !b.isAlive()) continue;
            LivingEntity w = seen(b);
            if (w == null || !DmzBotForms.ssjCanLearn(b) || !lucky(b) || !DmzBotForms.ssjLearn(b)) continue;
            learned++;
            show(b);
            DmzNews.bot(p, b, "New transformation", Component.empty().append(b.character().getDisplayName())
                    .append(" learned Super Saiyan - just from seeing " + w.getName().getString() + " do it!").withStyle(ChatFormatting.GOLD));
        }
    }

    private static void show(LivingEntity e) {
        if (!(e.level() instanceof net.minecraft.server.level.ServerLevel l)) return;
        l.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 1, e.getZ(), 40, 0.5, 1.0, 0.5, 0.12);
        l.playSound(null, e.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1F, 1.2F);
    }

    /** (Tests) a bot's roll now, as if it had watched for 5 seconds. */
    public static boolean botForTest(PartyBotEntity b) {
        LivingEntity w = seen(b);
        if (w == null || !DmzBotForms.ssjCanLearn(b) || !lucky(b) || !DmzBotForms.ssjLearn(b)) return false;
        learned++;
        return true;
    }
}
