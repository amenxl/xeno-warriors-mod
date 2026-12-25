package com.xenowarriors.skill.ffr;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Komatsu Norio's Disco Dojo (Pine Cone City, in the Recarnet): inside it anyone can practise the Style of Life songs
 * (Season 7) - the DJ booth's jukebox opens the song list (client.rhythm.DojoPracticeScreen). A practice is the
 * fighting rhythm game on its own: nothing is hit, nobody's hurt, it just scores you.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DiscoDojo {
    private DiscoDojo() {}

    /** The Dojo's walls (world blocks; see PineConeCityFeature.dojo: its lot is cell -2,0 of the city). */
    static final int X0 = com.xenowarriors.recarnet.Recarnet.VILLAGE_X - 58, X1 = com.xenowarriors.recarnet.Recarnet.VILLAGE_X - 34,
            Z0 = com.xenowarriors.recarnet.Recarnet.VILLAGE_Z + 8, Z1 = com.xenowarriors.recarnet.Recarnet.VILLAGE_Z + 30,
            Y0 = com.xenowarriors.recarnet.Recarnet.VILLAGE_Y, Y1 = com.xenowarriors.recarnet.Recarnet.VILLAGE_Y + 8;

    private static final Set<UUID> INSIDE = new HashSet<>();
    /** (Tests) practices started, finished. */
    public static int practices, practiced;

    public static boolean inside(Player p) {
        if (!com.xenowarriors.recarnet.Recarnet.is(p.level())) return false;
        int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();
        return x > X0 && x < X1 && z > Z0 && z < Z1 && y >= Y0 && y <= Y1;
    }

    // ---- Komatsu Norio himself, in his dojo: talk to him and he teaches your own character the Style of Life

    public static final String KOMATSU_TAG = "xw_komatsu";
    /** (Tests) times he was talked to. */
    public static int talks;

    /** He's there (put back if he isn't) - while someone's inside to see him. */
    static void komatsu(ServerPlayer p) {
        var l = p.serverLevel();
        var box = new net.minecraft.world.phys.AABB(X0, Y0 - 1, Z0, X1, Y1, Z1);
        if (!l.getEntitiesOfClass(com.xenowarriors.npc.HumanNpcEntity.class, box, h -> h.getTags().contains(KOMATSU_TAG)).isEmpty()) return;
        var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(l);
        if (h == null) return;
        int x = (X0 + X1) / 2, z = (Z0 + Z1) / 2, y = Y0;
        for (int yy = Y0; yy < Y1; yy++) {                                       // (standing on the dojo's floor)
            var q = new net.minecraft.core.BlockPos(x, yy, z);
            if (l.getBlockState(q).isAir() && l.getBlockState(q.above()).isAir() && l.getBlockState(q.below()).isSolid()) { y = yy; break; }
        }
        h.setLook("komatsu");
        h.setCustomName(Component.literal("Komatsu Norio"));
        h.moveTo(x + 0.5, y, z + 0.5, 180F, 0F);
        h.setNoAi(true); h.setInvulnerable(true); h.setPersistenceRequired();
        h.addTag(KOMATSU_TAG);
        l.addFreshEntity(h);
    }

    /** Talking to him: your own character learns Kamatsu Norio Style of Life; anyone else, a word about it. */
    @SubscribeEvent
    public static void onTalk(PlayerInteractEvent.EntityInteract e) {
        if (!e.getTarget().getTags().contains(KOMATSU_TAG) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (!(e.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        talks++;
        Component who = Component.literal("Komatsu Norio: ").withStyle(ChatFormatting.LIGHT_PURPLE);
        var s = com.xenowarriors.you.You.slot(p);
        if (s != null && !s.knows(com.xenowarriors.you.YouLearn.STYLE_OF_LIFE)) {
            p.sendSystemMessage(who.copy().append(Component.literal("\"We fight with our words! Feel the beat - every step a strike. Here... let me show you.\"").withStyle(ChatFormatting.WHITE)));
            com.xenowarriors.you.YouLearn.teach(p, com.xenowarriors.you.YouLearn.STYLE_OF_LIFE, "Kamatsu Norio Style of Life", "Komatsu Norio");
        } else if (DiscoTraining.open(p)) return;                          // (Season 3: his lessons - the Dance Kick)
        else if (s != null) p.sendSystemMessage(who.copy().append(Component.literal("\"Keep that rhythm sharp! The jukebox is yours any time.\"").withStyle(ChatFormatting.WHITE)));
        else p.sendSystemMessage(who.copy().append(Component.literal("\"Garry and Stevie are my students. Want to practise? Use the jukebox in the DJ booth.\"").withStyle(ChatFormatting.WHITE)));
    }

    /** Walking in: how to practise (once each time you come in). */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 20 != 13) return;
        boolean in = inside(p);
        if (in) komatsu(p);
        if (in && INSIDE.add(p.getUUID()))
            p.sendSystemMessage(Component.literal("Disco Dojo: use the DJ booth's jukebox to practise Style of Life songs" + (DiscoTraining.seasonOpen(p) && !DiscoTraining.learned(p) ? ", or talk to Komatsu Norio for his lessons" : "")).withStyle(ChatFormatting.LIGHT_PURPLE));
        else if (!in) INSIDE.remove(p.getUUID());
    }

    /** The DJ booth's jukebox: the practice song list (client side opens it; both sides keep the jukebox shut). */
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        if (p instanceof FakePlayer || !e.getLevel().getBlockState(e.getPos()).is(Blocks.JUKEBOX) || !inside(p)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getLevel().isClientSide && e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND)
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> com.xenowarriors.client.rhythm.DojoPracticeScreen.open());
    }

    /** From the song list: "<song id>|<level 1-5>". */
    public static void practice(ServerPlayer p, String arg) {
        String[] a = arg.split("\\|");
        if (a.length != 2 || !KamatsuNorio.SONGS.contains(a[0])) return;
        int lv;
        try { lv = Math.max(1, Math.min(5, Integer.parseInt(a[1]))); } catch (NumberFormatException x) { return; }
        if (!inside(p)) { p.displayClientMessage(Component.literal("Practice is at the Disco Dojo").withStyle(ChatFormatting.RED), true); return; }
        if (KamatsuNorio.dancing(p) || com.xenowarriors.game.Rhythm.busy(p)) return;
        String song = a[0];
        boolean ok = com.xenowarriors.game.Rhythm.startPractice(p, lv, p.getRandom().nextLong(), song, r -> {
            practiced++;
            if (r.quit() || !p.isAlive()) return;
            int acc = Math.round(r.accuracy() / 10F);
            String grade = acc >= 95 ? "S" : acc >= 85 ? "A" : acc >= 70 ? "B" : acc >= 50 ? "C" : "D";
            p.sendSystemMessage(Component.literal("Practice - " + KamatsuNorio.songName(song) + " (level " + lv + "): " + acc + "% accuracy, grade " + grade + ", score " + r.score())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        });
        if (ok) practices++;
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) { INSIDE.remove(e.getEntity().getUUID()); }

    public static void serverReset() { INSIDE.clear(); practices = 0; practiced = 0; }
}
