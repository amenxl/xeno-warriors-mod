package com.xenowarriors.client.screen;

import com.xenowarriors.network.BountyClaimPacket;
import com.xenowarriors.network.BountyPacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;

/** The Bounty Board: three wanted posters pinned to a wooden board. */
public class BountyScreen extends Screen {
    private final BountyPacket m;
    private static final int W = 300, H = 170;
    private static final String[] TIER = {"", "Easy", "Medium", "Hard"};
    private static final int[] TIER_COL = {0, 0xFF3A7A2A, 0xFF9A6A12, 0xFF9A2A2A};

    public BountyScreen(BountyPacket m) { super(Component.literal("Bounty Board")); this.m = m; }

    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - H) / 2; }

    @Override
    protected void init() {
        for (int i = 0; i < m.ids().length; i++) {
            int idx = i;
            boolean done = m.have()[i] >= m.need()[i];
            Button b = com.xenowarriors.client.menu.Flat.builder(Component.literal(m.claimed()[i] ? "Claimed" : done ? "Turn in" : "In progress"), btn -> ModNetwork.sendToServer(new BountyClaimPacket(idx)))
                    .bounds(x0() + 12 + i * 96, y0() + H - 34, 84, 18).build();
            b.active = done && !m.claimed()[i];
            addRenderableWidget(b);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        com.xenowarriors.client.menu.Flat.background(this, g);
        int x = x0(), y = y0();
        g.fill(x - 4, y - 4, x + W + 4, y + H + 4, 0xFF3A2614);
        g.fill(x, y, x + W, y + H, 0xFF7A5230);
        for (int k = 0; k < H; k += 12) g.fill(x, y + k, x + W, y + k + 1, 0xFF6A4424);     // planks
        g.drawCenteredString(font, "BOUNTY BOARD", x + W / 2, y + 6, 0xFFFFE6B0);
        if (com.xenowarriors.client.NewLook.on(com.xenowarriors.client.NewLook.BOUNTY)) {
            for (int i = 0; i < m.ids().length; i++) poster(g, i, x + 10 + i * 96, y + 20, mx, my);
            g.drawCenteredString(font, "New bounties in " + m.refreshIn() / 60 + " min", x + W / 2, y + H - 12, 0xFFE8D2A8);
            super.render(g, mx, my, pt);
            return;
        }
        for (int i = 0; i < m.ids().length; i++) {
            int px = x + 10 + i * 96, py = y + 20;
            g.fill(px, py, px + 88, py + 108, m.claimed()[i] ? 0xFFB8B0A0 : 0xFFEADFC4);    // poster
            g.fill(px + 40, py - 2, px + 48, py + 4, 0xFFAA2A2A);                            // pin
            g.drawCenteredString(font, "WANTED", px + 44, py + 8, 0xFF6A1A12);
            String name = EntityType.byString(m.ids()[i]).map(t -> t.getDescription().getString()).orElse(m.ids()[i]);
            if (font.width(name) <= 82) g.drawCenteredString(font, name, px + 44, py + 26, 0xFF2A2A2A);
            else {                                    // long names ("Possessed Villager") on two smaller lines instead of cut off
                var lines = font.split(net.minecraft.network.chat.Component.literal(name), (int) (82 / 0.8F));
                for (int li = 0; li < Math.min(2, lines.size()); li++) {
                    g.pose().pushPose();
                    g.pose().translate(px + 44, py + 21 + li * 9, 0);
                    g.pose().scale(0.8F, 0.8F, 1F);
                    g.drawCenteredString(font, lines.get(li), 0, 0, 0xFF2A2A2A);
                    g.pose().popPose();
                }
            }
            g.drawCenteredString(font, "Defeat " + m.need()[i], px + 44, py + 42, 0xFF4A3A2A);
            int t = Math.max(1, Math.min(3, m.tier()[i]));
            g.drawCenteredString(font, TIER[t], px + 44, py + 56, TIER_COL[t]);
            float f = Math.min(1F, m.have()[i] / (float) Math.max(1, m.need()[i]));
            g.fill(px + 8, py + 74, px + 80, py + 80, 0xFFC8BCA0);
            g.fill(px + 8, py + 74, px + 8 + (int) (72 * f), py + 80, f >= 1 ? 0xFF4AAA3A : 0xFFC88A2A);
            g.drawCenteredString(font, Math.min(m.have()[i], m.need()[i]) + "/" + m.need()[i], px + 44, py + 86, 0xFF4A3A2A);
        }
        int mins = m.refreshIn() / 60;
        g.drawCenteredString(font, "New bounties in " + mins + " min", x + W / 2, y + H - 12, 0xFFE8D2A8);
        super.render(g, mx, my, pt);
    }

    /** The wanted, once each (null: can't be drawn - the poster shows a question mark). */
    private final java.util.Map<String, net.minecraft.world.entity.LivingEntity> wanted = new java.util.HashMap<>();

    private net.minecraft.world.entity.LivingEntity wanted(String id) {
        if (!wanted.containsKey(id)) {
            net.minecraft.world.entity.LivingEntity le = null;
            try {
                if (EntityType.byString(id).map(t -> t.create(minecraft.level)).orElse(null) instanceof net.minecraft.world.entity.LivingEntity e) le = e;
            } catch (Throwable ignored) {}
            wanted.put(id, le);
        }
        return wanted.get(id);
    }

    /** (New look) A wanted poster: WANTED, their picture, name, how many, how hard, how far along. */
    private void poster(GuiGraphics g, int i, int px, int py, int mx, int my) {
        boolean claimed = m.claimed()[i];
        int t = Math.max(1, Math.min(3, m.tier()[i])), have = Math.min(m.have()[i], m.need()[i]), need = Math.max(1, m.need()[i]);
        g.fill(px + 2, py + 2, px + 90, py + 110, 0x60000000);                                             // its shadow on the board
        g.fill(px, py, px + 88, py + 108, claimed ? 0xFFB8B0A0 : 0xFFEADFC4);
        com.xenowarriors.client.menu.Flat.box(g, px + 2, py + 2, px + 86, py + 106, 0xFFC8B58E);
        g.fill(px + 41, py - 3, px + 47, py + 3, 0xFFAA2A2A); g.fill(px + 42, py - 2, px + 44, py, 0xFFE88080);   // pin
        com.xenowarriors.client.NewLook.print(g, font, "WANTED", px + 44, py + 5, 1.35F, 0xFF7A1A12);
        int bx0 = px + 12, by0 = py + 19, bx1 = px + 76, by1 = py + 62;
        g.fillGradient(bx0, by0, bx1, by1, 0xFF8A7A60, 0xFF5E5140);
        var e = wanted(m.ids()[i]);
        boolean drawn = false;
        if (e != null) {
            g.enableScissor(bx0, by0, bx1, by1);
            try {
                // tall ones: head and shoulders, the head just under the frame; wide ones (a Spider): all of it, in the middle
                float bh = Math.max(0.5F, e.getBbHeight()), bw = Math.max(0.5F, e.getBbWidth());
                boolean tall = bh > bw * 1.4F;
                int size = Math.max(4, Math.round(tall ? Math.min(38F / (bh * 0.68F), 52F / (bw * 1.4F)) : Math.min(34F / bh, 50F / (bw * 1.35F))));
                int feet = Math.round(tall ? by0 + 6 + size * bh * 1.06F : (by0 + by1) / 2F + size * bh * 0.5F);
                e.tickCount = minecraft.player == null ? 0 : minecraft.player.tickCount;
                net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, px + 44, feet, size, 14F, tall ? -2F : -16F, e);
                drawn = true;
            } catch (Throwable ex) { wanted.put(m.ids()[i], null); }
            g.disableScissor();
        }
        if (!drawn) com.xenowarriors.client.NewLook.print(g, font, "?", px + 44, by0 + 11, 2.4F, 0xFFD8C8A8);
        com.xenowarriors.client.menu.Flat.box(g, bx0 - 1, by0 - 1, bx1 + 1, by1 + 1, 0xFF4A3A2A);
        String name = EntityType.byString(m.ids()[i]).map(ty -> ty.getDescription().getString()).orElse(m.ids()[i]);
        float k = Math.min(1F, 80F / Math.max(1, font.width(name)));
        com.xenowarriors.client.NewLook.print(g, font, name, px + 44, py + 66 + (1 - k) * 4, k, 0xFF2A2A2A);
        com.xenowarriors.client.NewLook.print(g, font, "Defeat " + need, px + 28, py + 79, 0.85F, 0xFF5A4632);
        String tier = TIER[t];
        int tw = Math.round(font.width(tier) * 0.85F);
        g.fill(px + 80 - tw - 6, py + 77, px + 80, py + 88, TIER_COL[t]);
        com.xenowarriors.client.NewLook.print(g, font, tier, px + 80 - tw / 2F - 3, py + 79, 0.85F, 0xFFFFFFFF);
        float f = have / (float) need;
        g.fill(px + 8, py + 92, px + 80, py + 102, 0xFFC8BCA0);
        g.fill(px + 8, py + 92, px + 8 + Math.round(72 * f), py + 102, f >= 1 ? 0xFF5CB84A : 0xFFE0A040);
        com.xenowarriors.client.NewLook.print(g, font, claimed ? "Claimed" : have + " / " + need, px + 44, py + 93.5F, 0.85F, 0xFF3A2A1A);
    }

    @Override public boolean isPauseScreen() { return false; }
}
