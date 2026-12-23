package com.xenowarriors.client;

import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.ShopActionPacket;
import com.xenowarriors.network.ShopPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A village shopkeeper's shop (shop/Shopkeepers): Buy (for Money) and Tasks (three a day, for things you can't craft). */
public class ShopScreen extends Screen {
    private static final int W = 230, H = 200, ROWS = 5, ROW = 28;
    private final ShopPacket shop;
    private boolean tasksTab;
    private int page;

    public ShopScreen(ShopPacket shop, boolean tasksTab, int page) { super(Component.literal("Shop")); this.shop = shop; this.tasksTab = tasksTab; this.page = page; }

    /** (Tests) the last shop shown. */
    public static ShopPacket last;

    public static void show(ShopPacket m) {
        last = m;
        Minecraft mc = Minecraft.getInstance();
        boolean tasks = mc.screen instanceof ShopScreen s && s.shop.shop() == m.shop() && s.tasksTab;
        int pg = mc.screen instanceof ShopScreen s2 && s2.shop.shop() == m.shop() ? s2.page : 0;
        mc.setScreen(new ShopScreen(m, tasks, pg));
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    @Override
    protected void init() {
        clearWidgets();
        int x = left(), y = top();
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xB07820, Component.literal("Buy"), b -> { tasksTab = false; page = 0; init(); }).bounds(x + 8, y + 22, 60, 16).build()).active = tasksTab;
        if (!shop.tasks().isEmpty()) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xB07820, Component.literal("Tasks"), b -> { tasksTab = true; page = 0; init(); })   // (an Aurora Trader has none)
                .tooltip(Tooltip.create(Component.literal("Three jobs a day - each pays with something you can't craft"))).bounds(x + 70, y + 22, 60, 16).build()).active = !tasksTab;
        var list = tasksTab ? shop.tasks() : shop.buy();
        int start = page * ROWS;
        for (int i = start; i < Math.min(list.size(), start + ROWS); i++) {
            var l = list.get(i);
            int yy = y + 44 + (i - start) * ROW, idx = i;
            if (tasksTab) {
                Button b = addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xB07820, Component.literal(l.done() ? "Done" : "Hand in"), btn -> ModNetwork.sendToServer(new ShopActionPacket(shop.shop(), 1, idx)))
                        .bounds(x + W - 58, yy + 5, 50, 16).build());
                b.active = !l.done() && l.have() >= l.need();
            } else {
                Button b = addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xB07820, Component.literal(l.price() == 0 ? "Open" : "Buy"), btn -> ModNetwork.sendToServer(new ShopActionPacket(shop.shop(), 0, idx)))
                        .tooltip(Tooltip.create(Component.literal(l.price() + " Money"))).bounds(x + W - 50, yy + 5, 42, 16).build());
                b.active = ClientMoney.get() >= l.price() || (minecraft != null && minecraft.player != null && minecraft.player.isCreative());
            }
        }
        if (page > 0) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xB07820, Component.literal("<"), b -> { page--; init(); }).bounds(x + 8, y + H - 22, 20, 16).build());
        if (start + ROWS < list.size()) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xB07820, Component.literal(">"), b -> { page++; init(); }).bounds(x + W - 28, y + H - 22, 20, 16).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = left(), y = top();
        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, 0xFF6A4A22);
        g.fill(x, y, x + W, y + H, 0xF0221A12);
        var who = minecraft != null && minecraft.level != null ? minecraft.level.getEntity(shop.shop()) : null;   // (a Shopkeeper, or an Aurora Trader)
        boolean aurora = who != null && who.hasCustomName() && who.getCustomName().getString().equals("Aurora Trader");
        String title = who != null && who.hasCustomName() ? who.getCustomName().getString() : "Shopkeeper";      // (a Keyblade Merchant too, by their own name)
        g.drawCenteredString(font, title, x + W / 2, y + 6, aurora ? 0xFFFF80FF : title.contains("Keyblade") ? 0xFF80E8FF : 0xFFFFD040);
        String money = "Money: " + com.xenowarriors.economy.Money.fmt(ClientMoney.get());
        g.drawString(font, money, x + W - 8 - font.width(money), y + 26, 0xFF80E080);
        var list = tasksTab ? shop.tasks() : shop.buy();
        int start = page * ROWS;
        for (int i = start; i < Math.min(list.size(), start + ROWS); i++) {
            var l = list.get(i);
            int yy = y + 44 + (i - start) * ROW;
            g.fill(x + 6, yy, x + W - 6, yy + ROW - 2, 0x60000000);
            g.renderItem(l.item(), x + 10, yy + 5);
            g.renderItemDecorations(font, l.item(), x + 10, yy + 5);
            if (tasksTab) {
                g.drawString(font, l.text(), x + 30, yy + 3, l.done() ? 0xFF808080 : 0xFFFFFFFF);
                String pr = l.done() ? "Done - thanks!" : l.have() + "/" + l.need() + "   reward: " + l.item().getHoverName().getString();
                small(g, pr, x + 30, yy + 15, l.done() ? 0xFF70E070 : l.have() >= l.need() ? 0xFF70E070 : 0xFFB0B8C8, W - 30 - 64);
            } else {
                small(g, l.item().getCount() + "x " + l.item().getHoverName().getString(), x + 30, yy + 5, 0xFFFFFFFF, W - 30 - 56);
                small(g, l.price() == 0 ? "Browse" : l.price() + " Money", x + 30, yy + 15, ClientMoney.get() >= l.price() ? 0xFFFFD040 : 0xFFE07070, W - 30 - 56);
            }
            if (mx >= x + 10 && mx < x + 26 && my >= yy + 5 && my < yy + 21) g.renderTooltip(font, l.item(), mx, my);
        }
        if (list.isEmpty()) g.drawCenteredString(font, "Nothing here", x + W / 2, y + 80, 0xFF9090A0);
        super.render(g, mx, my, pt);
    }

    private void small(GuiGraphics g, String s, int x, int y, int col, int w) {
        float k = Math.min(0.85F, w / (float) Math.max(1, font.width(s)));
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(k, k, 1F);
        g.drawString(font, s, 0, 0, col, false); g.pose().popPose();
    }

    @Override public boolean isPauseScreen() { return false; }
}
