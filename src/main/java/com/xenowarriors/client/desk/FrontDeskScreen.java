package com.xenowarriors.client.desk;

import com.xenowarriors.network.DeskActionPacket;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.story.FrontDesk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The front desk shift (story.FrontDesk): six tables on the left, the kitchen's pass on the right, everyone's hands
 * and tips along the bottom. Click a table to take an order, serve it (carrying the right dish) or clear it; click a
 * dish on the pass to pick it up.
 */
public class FrontDeskScreen extends Screen {
    private CompoundTag state = new CompoundTag();
    private static final int W = 320, H = 210, TW = 70, TH = 52;

    public FrontDeskScreen() { super(Component.literal("Front Desk")); }

    @Override public boolean isPauseScreen() { return false; }

    /** From the server. */
    public static void received(CompoundTag t) {
        Minecraft mc = Minecraft.getInstance();
        if (t.isEmpty()) { if (mc.screen instanceof FrontDeskScreen) mc.setScreen(null); return; }
        if (mc.screen instanceof FrontDeskScreen s) { s.state = t; return; }
        if (t.getBoolean("over")) return;
        FrontDeskScreen s = new FrontDeskScreen();
        s.state = t;
        mc.setScreen(s);
    }

    public CompoundTag stateForTest() { return state; }
    public void clickTableForTest(int i) { ModNetwork.sendToServer(new DeskActionPacket(0, i)); }
    public void clickPassForTest(int i) { ModNetwork.sendToServer(new DeskActionPacket(1, i)); }

    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - H) / 2; }
    private int tx(int i) { return x0() + 8 + (i % 3) * (TW + 6); }
    private int ty(int i) { return y0() + 30 + (i / 3) * (TH + 6); }
    private int px(int i) { return x0() + W - 78; }
    private int py(int i) { return y0() + 42 + i * 26; }

    static ItemStack dish(int d) {
        return switch (d) {
            case 0 -> new ItemStack(com.xenowarriors.item.ModItems.HAMBURGER.get());
            case 1 -> new ItemStack(Items.MUSHROOM_STEW);
            case 2 -> new ItemStack(Items.EGG);
            case 3 -> new ItemStack(Items.MILK_BUCKET);
            case 4 -> new ItemStack(Items.PUMPKIN_PIE);
            default -> ItemStack.EMPTY;
        };
    }

    private int myHand() {
        var me = minecraft == null || minecraft.player == null ? null : minecraft.player.getUUID();
        for (Tag t : state.getList("players", Tag.TAG_COMPOUND)) { CompoundTag c = (CompoundTag) t; if (me != null && c.hasUUID("u") && c.getUUID("u").equals(me)) return c.getInt("hand"); }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (state.getBoolean("over")) { onClose(); return true; }
        int qx = x0() + W - 44, qy = y0() + H - 18;
        if (mx >= qx && mx < qx + 38 && my >= qy && my < qy + 13) { ModNetwork.sendToServer(new DeskActionPacket(-1, 0)); return true; }
        for (int i = 0; i < FrontDesk.TABLES; i++) if (mx >= tx(i) && mx < tx(i) + TW && my >= ty(i) && my < ty(i) + TH) { ModNetwork.sendToServer(new DeskActionPacket(0, i)); click(); return true; }
        for (int i = 0; i < FrontDesk.PASS; i++) if (mx >= px(i) && mx < px(i) + 70 && my >= py(i) && my < py(i) + 22) { ModNetwork.sendToServer(new DeskActionPacket(1, i)); click(); return true; }
        int dx = x0() + W - 78, dy = y0() + 150;
        if (mx >= dx && mx < dx + 70 && my >= dy && my < dy + 14) { ModNetwork.sendToServer(new DeskActionPacket(2, 0)); return true; }
        return super.mouseClicked(mx, my, button);
    }

    private void click() { minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.3F, 0.3F)); }

    @Override
    public void onClose() {
        if (!state.getBoolean("over")) ModNetwork.sendToServer(new DeskActionPacket(-1, 0));
        super.onClose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0xE0141018, 0xF00A080C);
        int x = x0(), y = y0();
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, 0xFF6A4A2A);
        g.fill(x, y, x + W, y + H, 0xFF2A1E14);
        for (int yy = y + 22; yy < y + H; yy += 10) g.fill(x, yy, x + W, yy + 1, 0x18000000);   // (the floorboards)
        g.fill(x, y, x + W, y + 20, 0xFFE8801A);
        g.drawString(font, "KUSINI'S FARM - FRONT DESK", x + 6, y + 6, 0xFF2A1000, false);
        if (state.getBoolean("over")) {
            g.drawCenteredString(font, "Shift over!", width / 2, y + 60, 0xFFFFE080);
            g.drawCenteredString(font, state.getInt("served") + " served, " + state.getInt("lost") + " walked out", width / 2, y + 80, 0xFFFFFFFF);
            g.drawCenteredString(font, "Your tips: " + state.getInt("tips") + "  (team: " + state.getInt("total") + ")", width / 2, y + 96, 0xFF88DD88);
            g.drawCenteredString(font, "Click to close", width / 2, y + 130, 0xFF9098A8);
            return;
        }
        String clock = state.getInt("countIn") > 0 ? "Opening in " + state.getInt("countIn") + "..." : state.getInt("left") / 60 + ":" + String.format("%02d", state.getInt("left") % 60);
        g.drawString(font, clock, x + W - 6 - font.width(clock), y + 6, 0xFF2A1000, false);
        var tables = state.getList("tables", Tag.TAG_COMPOUND);
        int hand = myHand();
        for (int i = 0; i < FrontDesk.TABLES && i < tables.size(); i++) {
            CompoundTag t = tables.getCompound(i);
            int s = t.getInt("s"), d = t.getInt("d"), tx = tx(i), ty = ty(i);
            boolean hov = mx >= tx && mx < tx + TW && my >= ty && my < ty + TH;
            boolean ready = s == FrontDesk.WAITING && hand == d;
            g.fill(tx - 1, ty - 1, tx + TW + 1, ty + TH + 1, ready ? 0xFF7CFF7C : hov ? 0xFFFFE0A0 : 0xFF4A3420);
            g.fill(tx, ty, tx + TW, ty + TH, 0xFF8A6238);                        // (the table)
            g.fill(tx + 4, ty + TH - 14, tx + TW - 4, ty + TH - 4, 0xFF6A4A2A);
            if (s == FrontDesk.EMPTY) { g.drawCenteredString(font, "Table " + (i + 1), tx + TW / 2, ty + TH / 2 - 4, 0x80FFFFFF); continue; }
            if (s == FrontDesk.DIRTY) {
                g.renderItem(new ItemStack(Items.BOWL), tx + TW / 2 - 16, ty + 14); g.renderItem(new ItemStack(Items.BOWL), tx + TW / 2, ty + 18);
                g.drawCenteredString(font, "Clear it", tx + TW / 2, ty + 3, 0xFFFFD0A0);
                continue;
            }
            String guest = FrontDesk.GUESTS[Math.floorMod(t.getInt("g"), FrontDesk.GUESTS.length)];
            var face = com.xenowarriors.XenoWarriors.id("textures/gui/story/portrait_" + guest + ".png");
            g.blit(face, tx + 4, ty + 4, 0, 0, 22, 22, 22, 22);
            if (s == FrontDesk.ORDER) {
                g.fill(tx + 30, ty + 6, tx + TW - 4, ty + 22, 0xFFFFFFFF);
                g.drawCenteredString(font, "! Order", tx + 30 + (TW - 34) / 2, ty + 10, 0xFFD04010);
            } else if (s == FrontDesk.WAITING) {
                g.fill(tx + 30, ty + 4, tx + TW - 4, ty + 24, 0xFFFFFFFF);
                g.renderItem(dish(d), tx + 32 + (TW - 38) / 2 - 8, ty + 6);
            } else if (s == FrontDesk.EATING) {
                g.renderItem(dish(d), tx + 30, ty + 8);
                g.drawString(font, "nom!", tx + 48, ty + 12, 0xFF88DD88, false);
            }
            if (s == FrontDesk.ORDER || s == FrontDesk.WAITING) {                // (patience)
                float p = t.getFloat("p");
                int bw = TW - 8, col = p > 0.5F ? 0xFF60D060 : p > 0.25F ? 0xFFE0C040 : 0xFFE04040;
                g.fill(tx + 4, ty + TH - 10, tx + 4 + bw, ty + TH - 7, 0xFF2A1A10);
                g.fill(tx + 4, ty + TH - 10, tx + 4 + Math.round(bw * p), ty + TH - 7, col);
                if (s == FrontDesk.WAITING) small(g, FrontDesk.DISHES[Math.floorMod(d, FrontDesk.DISHES.length)], tx + 4, ty + 30, 0xFFFFF0D0, TW - 8);
            }
        }
        // the kitchen's pass
        int kx = x + W - 82;
        g.fill(kx, y + 26, x + W - 4, y + 168, 0xFF3A3A44);
        g.drawString(font, "Kitchen", kx + 4, y + 30, 0xFFFFE080, false);
        int[] pass = state.getIntArray("pass");
        for (int i = 0; i < FrontDesk.PASS; i++) {
            int d = i < pass.length ? pass[i] : -1, px = px(i), py = py(i);
            boolean hov = d >= 0 && mx >= px && mx < px + 70 && my >= py && my < py + 22;
            g.fill(px, py, px + 70, py + 22, hov ? 0xFF6A6A80 : 0xFF4A4A58);
            if (d >= 0) { g.renderItem(dish(d), px + 3, py + 3); small(g, FrontDesk.DISHES[d], px + 22, py + 8, 0xFFFFFFFF, 46); }
            else small(g, "-", px + 32, py + 8, 0xFF8080A0, 10);
        }
        if (state.getInt("cooking") > 0) small(g, "Cooking: " + state.getInt("cooking"), kx + 4, y + 148, 0xFFFFB070, 70);
        int dx = x + W - 78, dy = y + 150;
        if (hand >= 0) { g.fill(dx, dy + 4, dx + 70, dy + 16, 0xFF5A2A2A); small(g, "Drop what I carry", dx + 4, dy + 8, 0xFFFFC0C0, 64); }
        // everyone: what they carry, their tips
        var ps = state.getList("players", Tag.TAG_COMPOUND);
        int bx = x + 8, by = y + H - 32;
        for (int i = 0; i < ps.size(); i++) {
            CompoundTag c = ps.getCompound(i);
            int cx = bx + i * 58;
            g.fill(cx, by, cx + 54, by + 26, 0xFF1A1410);
            small(g, c.getString("n"), cx + 3, by + 3, 0xFFFFE080, 50);
            int h = c.getInt("hand");
            if (h >= 0) g.renderItem(dish(h), cx + 2, by + 10);
            small(g, "$" + c.getInt("tips"), cx + 22, by + 15, 0xFF88DD88, 30);
        }
        g.drawString(font, "Served " + state.getInt("served") + "  Lost " + state.getInt("lost"), x + 8, y + H - 44, 0xFFE0D0C0, false);
        int qx = x + W - 44, qy = y + H - 18;
        g.fill(qx, qy, qx + 38, qy + 13, 0xFF5A3A3A);
        g.drawCenteredString(font, "Quit", qx + 19, qy + 3, 0xFFFFFFFF);
        super.render(g, mx, my, pt);
    }

    private void small(GuiGraphics g, String s, int x, int y, int col, int w) {
        float k = Math.min(0.75F, w / (float) Math.max(1, font.width(s)));
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(k, k, 1F);
        g.drawString(font, s, 0, 0, col, false); g.pose().popPose();
    }
}
