package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Bots get Kingdom Hearts EXP (the plan: "bots get KH XP"): each kill a bot makes gives its character EXP (half the
 * victim's max health, at least 1), levelling on Kingdom Keys' own curve up to 100. It's the same per-character level
 * as {@link KkPerCharacter}: Sam out as your bot and Sam played by you share one Kingdom Hearts level. The level shows
 * in Kingdom Keys' menu with the party.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KkBotLevels {
    private KkBotLevels() {}

    /** (Tests) EXP given to bots, levels gained. */
    public static int given, levelsUp;

    /** The EXP needed in all to reach the next level from this one (Kingdom Keys' curve). */
    public static int totalFor(int level) { return level >= 100 ? Integer.MAX_VALUE : (int) ((level + 300 * Math.pow(2, level / 7.0)) * level * 0.25); }

    /** This character's Kingdom Hearts level (the live one if they're playing it; 1 if never). */
    public static int level(ServerPlayer owner, String key) {
        if (!Kk.loaded() || owner == null) return 0;
        if (key.equals(KkPerCharacter.live(owner))) return Kk.level(owner);     // (being played: theirs right now, not the one last put away)
        CompoundTag t = tag(owner, key);
        if (t == null) return 1;
        return Math.max(1, t.getInt("level"));
    }

    static CompoundTag tag(ServerPlayer owner, String key) {
        CompoundTag all = KkPerCharacter.root(owner);
        return all.contains(key) ? all.getCompound(key) : null;
    }

    /** Gives a bot's character Kingdom Hearts EXP. */
    public static void give(PartyBotEntity b, int exp) {
        ServerPlayer o = b.owner();
        if (o == null || exp <= 0 || !Kk.loaded()) return;
        String key = b.charKey();
        if (key.equals(KkPerCharacter.live(o))) return;                      // (you're playing them yourself right now)
        CompoundTag all = KkPerCharacter.root(o);
        CompoundTag t = all.contains(key) ? all.getCompound(key) : KkPerCharacter.starting();
        int lv = Math.max(1, t.getInt("level")), xp = t.getInt("exp") + exp, before = lv;
        if (!t.contains(KkPerCharacter.STATS_TO)) t.putInt(KkPerCharacter.STATS_TO, KkPerCharacter.statsReach(t));   // (levels gained as a bot: the stats come when they're next played)
        while (lv < 100 && xp >= totalFor(lv)) lv++;
        t.putInt("level", lv); t.putInt("exp", xp);
        all.put(key, t);
        KkPerCharacter.saveRoot(o, all);
        given += exp;
        if (lv > before) {
            levelsUp += lv - before;
            o.displayClientMessage(Component.literal(b.getName().getString() + " reached Kingdom Hearts level " + lv + "!").withStyle(ChatFormatting.AQUA), true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity().level().isClientSide || e.getEntity() instanceof Player) return;
        if (e.getSource().getEntity() instanceof PartyBotEntity b && !b.statue()) give(b, Math.max(1, Math.round(e.getEntity().getMaxHealth() / 2F)));
    }
}
