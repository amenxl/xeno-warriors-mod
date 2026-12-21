package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/**
 * Kid Goku and Kid Krillin unlock when DragonMineZ's Classic saga (the original Dragon Ball) is finished: every one of
 * its quests completed in your DragonMineZ quest data. Checked every few seconds until it's done; then it's kept in
 * your story data (Story.kids) and a message says so. All by reflection; nothing happens without DragonMineZ.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DmzClassicSaga {
    private DmzClassicSaga() {}

    public static final String SAGA = "classic_saga";
    private static boolean tried, broken;
    private static Method allSagas, getQuests, effectiveId, stringId, questData, isCompleted;

    private static boolean ready() {
        if (tried) return !broken;
        tried = true;
        try {
            allSagas = Class.forName("com.dragonminez.common.quest.QuestRegistry").getMethod("getAllSagas");
            Class<?> saga = Class.forName("com.dragonminez.common.quest.Saga");
            getQuests = saga.getMethod("getQuests");
            Class<?> quest = Class.forName("com.dragonminez.common.quest.Quest");
            effectiveId = quest.getMethod("getEffectiveId");
            stringId = quest.getMethod("getStringId");
            questData = Class.forName("com.dragonminez.common.stats.StatsData").getMethod("getPlayerQuestData");
            isCompleted = Class.forName("com.dragonminez.common.quest.PlayerQuestData").getMethod("isQuestCompleted", String.class);
        } catch (Throwable t) {
            broken = true;
            XenoWarriors.LOGGER.warn("XW: can't read DragonMineZ's sagas ({}) - Kid Goku and Kid Krillin unlock with /xeno only", t.toString());
        }
        return !broken;
    }

    /** Has this player finished the Classic saga (in the DragonMineZ character they're playing now)? */
    public static boolean finished(ServerPlayer p) {
        if (!ModList.get().isLoaded("dragonminez") || !ready()) return false;
        try {
            Object sd = DmzPerCharacter.live(p);
            if (sd == null) return false;
            Object pqd = questData.invoke(sd);
            Object saga = ((Map<?, ?>) allSagas.invoke(null)).get(SAGA);
            if (pqd == null || saga == null) return false;
            List<?> quests = (List<?>) getQuests.invoke(saga);
            if (quests == null || quests.isEmpty()) return false;
            for (Object q : quests) {
                String a = String.valueOf(effectiveId.invoke(q)), b = String.valueOf(stringId.invoke(q));
                if (!(Boolean.TRUE.equals(isCompleted.invoke(pqd, a)) || Boolean.TRUE.equals(isCompleted.invoke(pqd, b)))) return false;
            }
            return true;
        } catch (Throwable t) { return false; }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 100 != 37) return;
        if (p instanceof net.minecraftforge.common.util.FakePlayer || com.xenowarriors.story.Story.kids(p) || !ModList.get().isLoaded("dragonminez")) return;
        if (!finished(p)) return;
        com.xenowarriors.story.Story.setKids(p, true);
        com.xenowarriors.story.Story.sync(p);
        p.sendSystemMessage(Component.literal("Classic saga finished - Kid Goku and Kid Krillin can now be picked on the Character Select screen (the Dragon Ball tab)!").withStyle(ChatFormatting.GOLD));
    }
}
