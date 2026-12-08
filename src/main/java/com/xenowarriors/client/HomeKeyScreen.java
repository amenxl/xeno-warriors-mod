package com.xenowarriors.client;

import com.xenowarriors.client.menu.Flat;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.PhoneAppPacket;
import com.xenowarriors.network.PhoneDataPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** The Home Key's list (home.HomeKeys): every base of yours - go to one, or name it. */
public class HomeKeyScreen extends Screen {
    static final int ROWS = 6, ROW_H = 30, W = 300;
    private int page;
    /** The base being named (its key), or null. */
    private String naming;
    private EditBox box;
    private CompoundTag shown;

    public HomeKeyScreen() { super(Component.literal("Home Key")); }

    public static void open() {
        PhoneDataPacket.CLIENT.remove("homekey");                                  // (the server's fresh list is on its way)
        Minecraft.getInstance().setScreen(new HomeKeyScreen());
    }

    static ListTag bases() { return PhoneDataPacket.client("homekey").getList("bases", 10); }

    int top() { return height / 2 - (ROWS * ROW_H) / 2 - 8; }

    @Override
    protected void init() {
        shown = PhoneDataPacket.CLIENT.get("homekey");
        ListTag l = bases();
        int pages = Math.max(1, (l.size() + ROWS - 1) / ROWS);
        page = Math.min(page, pages - 1);
        int x0 = width / 2 - W / 2, y = top();
        box = null;
        for (int i = page * ROWS; i < Math.min(l.size(), page * ROWS + ROWS); i++, y += ROW_H) {
            CompoundTag b = l.getCompound(i);
            String key = b.getString("key");
            if (key.equals(naming)) {
                box = new EditBox(font, x0 + 6, y + 5, W - 120, 18, Component.literal("Name"));
                box.setMaxLength(32);
                box.setValue(b.getString("name"));
                addRenderableWidget(box);
                setInitialFocus(box);
                addRenderableWidget(Flat.builder(Component.literal("Save"), x -> save()).bounds(x0 + W - 110, y + 4, 50, 20).build());
                addRenderableWidget(Flat.builder(Component.literal("Cancel"), x -> { naming = null; refresh(); }).bounds(x0 + W - 56, y + 4, 50, 20).build());
            } else {
                addRenderableWidget(Flat.builder(Component.literal("Go"), x -> go(key)).bounds(x0 + W - 110, y + 4, 50, 20).build());
                addRenderableWidget(Flat.builder(Component.literal("Name"), x -> { naming = key; refresh(); }).bounds(x0 + W - 56, y + 4, 50, 20).build());
            }
        }
        int by = top() + ROWS * ROW_H + 6;
        if (pages > 1) {
            addRenderableWidget(Flat.builder(Component.literal("<"), x -> { page = (page + pages - 1) % pages; naming = null; refresh(); }).bounds(x0, by, 24, 20).build());
            addRenderableWidget(Flat.builder(Component.literal(">"), x -> { page = (page + 1) % pages; naming = null; refresh(); }).bounds(x0 + 28, by, 24, 20).build());
        }
        addRenderableWidget(Flat.builder(Component.literal("Close"), x -> onClose()).bounds(x0 + W - 56, by, 50, 20).build());
    }

    void refresh() { clearWidgets(); init(); }

    private void go(String key) {
        ModNetwork.sendToServer(new PhoneAppPacket(PhoneAppPacket.HOMEKEY_GO, key));
        onClose();
    }

    private void save() {
        if (naming != null && box != null) ModNetwork.sendToServer(new PhoneAppPacket(PhoneAppPacket.HOMEKEY_RENAME, naming + "|" + box.getValue().trim()));
        naming = null;
        refresh();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (naming != null && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) { save(); return true; }
        if (naming != null && key == GLFW.GLFW_KEY_ESCAPE) { naming = null; refresh(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void tick() {
        // the server's list arrived or changed (a rename): redraw - but not under someone typing a name
        if (PhoneDataPacket.CLIENT.get("homekey") != shown && naming == null) refresh();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Flat.background(this, g);
        int x0 = width / 2 - W / 2, y = top();
        g.drawCenteredString(font, "Home Key - your bases", width / 2, y - 18, 0xFFD27A);
        ListTag l = bases();
        if (shown == null) g.drawCenteredString(font, "Looking for your bases...", width / 2, y + 20, 0xAAAAAA);
        else if (l.isEmpty()) {
            g.drawCenteredString(font, "You have no bases yet.", width / 2, y + 20, 0xAAAAAA);
            g.drawCenteredString(font, "Place a Home Chest or use a Base Kit to make one.", width / 2, y + 34, 0x777777);
        }
        for (int i = page * ROWS; i < Math.min(l.size(), page * ROWS + ROWS); i++, y += ROW_H) {
            CompoundTag b = l.getCompound(i);
            g.fill(x0, y, x0 + W, y + ROW_H - 2, b.getBoolean("here") ? 0xC0203A20 : 0xC0101018);
            g.fill(x0, y, x0 + 2, y + ROW_H - 2, Flat.col() | 0xFF000000);
            if (b.getString("key").equals(naming)) continue;
            String name = b.getString("name");
            g.drawString(font, font.plainSubstrByWidth(name, W - 124), x0 + 8, y + 5, 0xFFFFFF);
            String where = b.getString("dim") + "  " + b.getInt("x") + ", " + b.getInt("y") + ", " + b.getInt("z") + (b.getBoolean("here") ? "  (you're here)" : "");
            g.drawString(font, font.plainSubstrByWidth(where, W - 124), x0 + 8, y + 16, 0x9A9AA6);
        }
        int pages = Math.max(1, (l.size() + ROWS - 1) / ROWS);
        if (pages > 1) g.drawString(font, (page + 1) + " / " + pages, x0 + 58, top() + ROWS * ROW_H + 12, 0xAAAAAA);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
