package com.xenowarriors.client.story;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.journey.JourneyScreen;
import com.xenowarriors.karma.KarmaLevel;
import com.xenowarriors.network.StoryActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** The character episodes (story.Episodes): one short story each - who they are, what opens it, what it gives. */
public class EpisodesScreen extends Screen {
    private static final int X = 12, Y = 30, LIST_W = 168, ROW = 26;
    private final Screen parent;
    private String sel;
    private int scroll;

    public EpisodesScreen(Screen parent) {
        super(Component.literal("Character Episodes"));
        this.parent = parent;
        StoryClient.act(StoryActionPacket.SYNC, "", 0);                          // (bonds and levels as they are now)
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
    public void refresh() { init(); }

    private static ListTag eps() { return StoryClient.state.getList("eps", Tag.TAG_COMPOUND); }
    private CompoundTag picked() { for (Tag t : eps()) if (((CompoundTag) t).getString("id").equals(sel)) return (CompoundTag) t; return null; }
    private int bottom() { return height - 36; }
    private int maxScroll() { return Math.max(0, eps().size() * ROW - (bottom() - Y)); }
    private boolean creative() { return minecraft.player != null && minecraft.player.isCreative(); }
    private boolean weak(CompoundTag e) { return StoryClient.state.getLong("karma") < e.getInt("karma") && !creative(); }

    @Override
    protected void init() {
        clearWidgets();
        scroll = Mth.clamp(scroll, 0, maxScroll());
        if (picked() == null && !eps().isEmpty()) {                               // (the first one you could play now)
            sel = eps().getCompound(0).getString("id");
            for (Tag t : eps()) if (((CompoundTag) t).getString("why").isEmpty() && !((CompoundTag) t).getBoolean("done")) { sel = ((CompoundTag) t).getString("id"); break; }
        }
        CompoundTag e = picked();
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Back"), b -> onClose()).bounds(X, height - 28, 60, 20).build());
        if (e == null) return;
        Button go = com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal(e.getBoolean("done") ? "Play it again" : "Play episode"), b -> {
            StoryClient.act(StoryActionPacket.EPISODE, sel, 0);
            minecraft.setScreen(null);
        }).bounds(width - 172, height - 28, 160, 20).build();
        go.active = e.getString("why").isEmpty() && !weak(e);
        addRenderableWidget(go);
    }

    /** (Tests) */
    public void selectForTest(String id) { sel = id; init(); }
    public int countForTest() { return eps().size(); }

    @Override
    public boolean mouseScrolled(double mx, double my, double d) { scroll = Mth.clamp(scroll - (int) (d * ROW), 0, maxScroll()); return true; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= X && mx < X + LIST_W && my >= Y && my < bottom()) {
            int i = (int) ((my - Y + scroll) / ROW);
            if (i >= 0 && i < eps().size()) {
                sel = eps().getCompound(i).getString("id");
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1F));
                init();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void fit(GuiGraphics g, String s, int x, int y, int w, int col) {
        float k = Math.min(1F, w / (float) Math.max(1, font.width(s)));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(k, k, 1F);
        g.drawString(font, s, 0, 0, col, false);
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        com.xenowarriors.client.menu.Flat.background(this, g);
        g.drawString(font, "CHARACTER EPISODES", X, 10, 0xFFE8B030, true);
        int done = 0;
        for (Tag t : eps()) if (((CompoundTag) t).getBoolean("done")) done++;
        String head = "Finished " + done + "/" + eps().size();
        g.drawString(font, head, width - X - font.width(head), 10, 0xFFB0C8FF, false);
        g.enableScissor(X, Y, X + LIST_W, bottom());
        for (int i = 0; i < eps().size(); i++) {
            CompoundTag e = eps().getCompound(i);
            int y = Y + i * ROW - scroll;
            if (y + ROW < Y || y > bottom()) continue;
            CharacterType t = CharacterType.byId(e.getString("id"));
            boolean on = e.getString("id").equals(sel), over = mx >= X && mx < X + LIST_W && my >= Math.max(Y, y) && my < Math.min(bottom(), y + ROW), ok = e.getString("why").isEmpty();
            int col = com.xenowarriors.client.ClientCharacterData.screenColor(t) & 0xFFFFFF;
            g.fill(X, y, X + LIST_W, y + ROW - 2, on ? 0xE0303848 : over ? 0xD0282834 : 0xC0181820);
            g.fill(X, y, X + 3, y + ROW - 2, ok ? 0xFF000000 | col : 0xFF555560);
            JourneyScreen.face(g, t, X + 6, y + 2, 20);
            if (!ok) g.fill(X + 6, y + 2, X + 26, y + 22, 0xA0101014);
            fit(g, t.getDisplayName().getString(), X + 31, y + 3, LIST_W - 48, ok ? 0xFFFFFFFF : 0xFF8A8A94);
            fit(g, e.getString("title"), X + 31, y + 13, LIST_W - 48, ok ? 0xFFB0C8FF : 0xFF6A6A74);
            if (e.getBoolean("done")) g.drawString(font, "✔", X + LIST_W - 13, y + 8, 0xFF8AF0A0, false);
        }
        g.disableScissor();
        if (maxScroll() > 0) {
            int bh = bottom() - Y, th = Math.max(12, bh * bh / (bh + maxScroll())), ty = Y + (bh - th) * scroll / maxScroll();
            g.fill(X + LIST_W + 2, ty, X + LIST_W + 5, ty + th, 0xFF6A7AA8);
        }
        CompoundTag e = picked();
        int x = X + LIST_W + 16, w = width - x - X;
        if (e != null && w > 60) {
            CharacterType t = CharacterType.byId(e.getString("id"));
            String n = t.getDisplayName().getString();
            int col = com.xenowarriors.client.ClientCharacterData.screenColor(t) | 0xFF000000;
            g.fill(x - 6, Y, width - 8, bottom(), 0xC0101420);
            g.fill(x - 6, Y, width - 8, Y + 2, col);
            JourneyScreen.face(g, t, x, Y + 8, 40);
            fit(g, e.getString("title"), x + 48, Y + 12, w - 48, col);
            fit(g, n + "'s episode", x + 48, Y + 26, w - 48, 0xFFDDDDDD);
            fit(g, e.getBoolean("done") ? "Finished" : e.getString("why").isEmpty() ? "Open" : "Not open yet", x + 48, Y + 38, w - 48, e.getBoolean("done") || e.getString("why").isEmpty() ? 0xFF8AF0A0 : 0xFFFF9090);
            List<Object[]> lines = new ArrayList<>();
            lines.add(new Object[]{e.getString("desc"), 0xFFFFFFFF});
            if (!e.getString("why").isEmpty()) lines.add(new Object[]{e.getString("why"), 0xFFFF9090});
            lines.add(new Object[]{"Played as " + n + " (from Hard up: as anyone). Your party comes along.", 0xFFDDDDDD});
            lines.add(new Object[]{"Karma Level needed: " + KarmaLevel.fmt(e.getInt("karma")) + (weak(e) ? "  (not yet)" : ""), weak(e) ? 0xFFFF9090 : 0xFFDDDDDD});
            if (e.getInt("foeLv") > 0) lines.add(new Object[]{"Enemies about Lv " + e.getInt("foeLv"), 0xFFDDDDDD});
            lines.add(new Object[]{"Every time: " + e.getInt("money") + " Money and bond with " + n, 0xFFDDDDDD});
            lines.add(new Object[]{(e.getBoolean("done") ? "Earned: " : "First time: ") + n + "'s ultimates do 20% more damage for good", e.getBoolean("done") ? 0xFF8AF0A0 : 0xFFFFD84A});
            int room = bottom() - (Y + 56) - 4;
            float k = 1F;
            for (; k > 0.5F; k -= 0.05F) { float h = 0; for (Object[] li : lines) h += (font.split(Component.literal((String) li[0]), (int) (w / k)).size() * 11 + 3) * k; if (h <= room) break; }
            g.pose().pushPose();
            g.pose().translate(x, Y + 56, 0);
            g.pose().scale(k, k, 1F);
            int ly = 0;
            for (Object[] li : lines) {
                for (var part : font.split(Component.literal((String) li[0]), (int) (w / k))) { g.drawString(font, part, 0, ly, (Integer) li[1], false); ly += 11; }
                ly += 3;
            }
            g.pose().popPose();
        }
        super.render(g, mx, my, pt);
    }
}
