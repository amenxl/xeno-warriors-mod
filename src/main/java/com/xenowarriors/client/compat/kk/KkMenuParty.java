package com.xenowarriors.client.compat.kk;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.PartySyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Kingdom Keys' main menu shows your Xeno Warriors party beside you, as Kingdom Hearts' pause menu does (the user:
 * "when you enter the Kingdom Hearts menu, it shows the people in your party as it would in the regular KH menu"):
 * up to three teammates - players in your party and the bots out with you - standing to your right, each with a
 * card under them: name, Kingdom Hearts level, HP and Karma (its MP). One too far away to see shows just the card.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class KkMenuParty {
    private KkMenuParty() {}

    /** Big, Kingdom Hearts style (a model and a card each) up to this many; more (a party up to /xeno partylimit, 30) in a compact grid. */
    public static final int BIG = 3;
    /** (Tests) teammates drawn on the last frame, and of them with their model. */
    public static int drawn, modelled;

    /** Who's shown: your teammates (not you), players first, then bots - at most three. */
    static List<PartySyncPacket.Member> shown() {
        Minecraft mc = Minecraft.getInstance();
        List<PartySyncPacket.Member> out = new ArrayList<>();
        if (mc.player == null) return out;
        UUID me = mc.player.getUUID();
        for (boolean bots : new boolean[]{false, true})
            for (PartySyncPacket.Member m : com.xenowarriors.client.party.PartyClient.members())
                if (m.bot() == bots && !m.id().equals(me)) out.add(m);
        return out;
    }

    private static LivingEntity entity(UUID id) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        var pl = mc.level.getPlayerByUUID(id);
        if (pl != null) return pl;
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof LivingEntity le && id.equals(e.getUUID())) return le;
        return null;
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post e) {
        if (!KkMenus.available() || !e.getScreen().getClass().getName().equals("online.kingdomkeys.kingdomkeys.client.gui.menu.MenuScreen")) return;
        List<PartySyncPacket.Member> list = shown();
        drawn = 0; modelled = 0;
        if (list.isEmpty()) return;
        GuiGraphics g = e.getGuiGraphics();
        var font = Minecraft.getInstance().font;
        int w = e.getScreen().width, h = e.getScreen().height;
        float x0 = w * 0.5229F, feet = h * 0.7F;                                     // (where Kingdom Keys stands you)
        if (list.size() > BIG) { compact(g, font, list, w, h, x0); return; }
        int size = (int) (h * 0.45F / 2F * 0.62F);                                // (a bit smaller than you, as in Kingdom Hearts)
        final int cw = 92;
        float step = Math.min(Math.max(w * 0.13F, cw + 6), (w - x0 - cw / 2F - 4) / list.size());
        for (int k = 0; k < list.size(); k++) {
            PartySyncPacket.Member m = list.get(k);
            int cx = (int) (x0 + step * (k + 1));
            if (cx + cw / 2 > w) break;
            LivingEntity le = entity(m.id());
            if (le != null) {
                try {
                    net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, (int) feet, size, cx - 12F, feet - size * 1.7F, le);   // (turned a little toward you)
                    modelled++;
                } catch (Throwable ignored) {}
            }
            // the card: name, level, HP, Karma (as Kingdom Keys' own under you)
            int x = cx - cw / 2, y = (int) feet + 6;
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, y, x + cw, y + 40, 0xC0101830);
            g.fill(x, y, x + cw, y + 1, 0xFF6EA8FF); g.fill(x, y + 39, x + cw, y + 40, 0xFF6EA8FF);
            String name = m.name();
            if (m.bot() && name.endsWith(")") && name.lastIndexOf(" (") > 0) name = name.substring(0, name.lastIndexOf(" ("));   // (a bot: just its name, not "(owner)")
            name = font.plainSubstrByWidth(name, cw - 8);
            g.drawString(font, name, x + 4, y + 3, m.knockedOut() ? 0xFF7070 : 0xFFFFFF);
            g.drawString(font, m.khLevel() > 0 ? "KH Lv " + m.khLevel() : "Lv " + m.level(), x + 4, y + 13, 0xFFD700);
            g.drawString(font, "HP " + Math.round(m.health()) + "/" + Math.round(m.maxHealth()), x + 4, y + 22, 0x00FF00);
            g.drawString(font, "MP " + Math.round(m.karma()) + "/" + Math.round(m.maxKarma()), x + 4, y + 31, 0x7A9CFF);
            if (le == null) g.drawString(font, "(away)", x + cw - 4 - font.width("(away)"), y + 13, 0x8890A0);
            g.pose().popPose();
            drawn++;
        }
    }

    private static String shortName(PartySyncPacket.Member m) {
        String name = m.name();
        if (m.bot() && name.endsWith(")") && name.lastIndexOf(" (") > 0) name = name.substring(0, name.lastIndexOf(" ("));
        return name;
    }

    /**
     * More than three teammates (the party can be up to 30): a grid to your right. Room enough, each gets a small model
     * over a two-line card (name; KH level and an HP bar); a very big party, a list of those cards alone.
     */
    static void compact(GuiGraphics g, net.minecraft.client.gui.Font font, List<PartySyncPacket.Member> list, int w, int h, float x0) {
        int ax0 = (int) (x0 + w * 0.07F), ax1 = w - 4, ay0 = (int) (h * 0.10F), ay1 = h - 6;
        int aw = Math.max(60, ax1 - ax0), ah = Math.max(40, ay1 - ay0), n = list.size();
        int cols = 1, rows = n;
        boolean models = false;
        for (int c = 1; c <= n; c++) {                                            // (fewest columns whose cells can still hold a model)
            int r = (n + c - 1) / c;
            if (aw / c >= 58 && ah / r >= 58) { cols = c; rows = r; models = true; break; }
        }
        if (!models) {                                                            // (cards only: as many columns as it takes)
            cols = Math.max(1, Math.min(n, aw / 70));
            rows = (n + cols - 1) / cols;
            while (rows * 22 > ah && cols < n) { cols++; rows = (n + cols - 1) / cols; }
        }
        int cwid = aw / cols, chei = Math.min(models ? 90 : 22, ah / rows);
        for (int k = 0; k < n; k++) {
            PartySyncPacket.Member m = list.get(k);
            int cx0 = ax0 + (k % cols) * cwid, cy0 = ay0 + (k / cols) * chei;
            LivingEntity le = entity(m.id());
            int cardY = cy0 + chei - 21;
            if (models && le != null) {
                int size = Math.max(10, (int) ((chei - 24) / 1.9F));
                try {
                    net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx0 + cwid / 2, cardY - 1, size, cx0 + cwid / 2F - 10F, cardY - size * 1.7F, le);
                    modelled++;
                } catch (Throwable ignored) {}
            }
            int x = cx0 + 1, x1 = cx0 + cwid - 2;
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, cardY, x1, cardY + 20, 0xC0101830);
            g.fill(x, cardY, x1, cardY + 1, 0xFF6EA8FF);
            String lv = m.khLevel() > 0 ? "KH " + m.khLevel() : "Lv " + m.level();
            int lvw = font.width(lv);
            g.drawString(font, font.plainSubstrByWidth(shortName(m), Math.max(10, x1 - x - lvw - 8)), x + 3, cardY + 2, m.knockedOut() ? 0xFF7070 : le == null ? 0xA0A8B8 : 0xFFFFFF);
            g.drawString(font, lv, x1 - 3 - lvw, cardY + 2, 0xFFD700);
            float hp = m.maxHealth() <= 0 ? 0 : Math.max(0F, Math.min(1F, m.health() / m.maxHealth()));
            float mp = m.maxKarma() <= 0 ? 0 : Math.max(0F, Math.min(1F, m.karma() / m.maxKarma()));
            int bw = x1 - x - 6;
            g.fill(x + 3, cardY + 12, x + 3 + bw, cardY + 15, 0xFF202830);
            g.fill(x + 3, cardY + 12, x + 3 + Math.round(bw * hp), cardY + 15, 0xFF30D040);
            g.fill(x + 3, cardY + 16, x + 3 + bw, cardY + 18, 0xFF202830);
            g.fill(x + 3, cardY + 16, x + 3 + Math.round(bw * mp), cardY + 18, 0xFF6A8CFF);
            g.pose().popPose();
            drawn++;
        }
    }
}
