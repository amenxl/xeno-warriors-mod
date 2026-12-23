package com.xenowarriors.client;

import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.PhoneActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The phone: everyone online to call (with Simple Voice Chat you'll hear each other anywhere), a pretend call, and the
 * Teammates page - your busy off-duty characters, when they'll be done, and a call to ask them to join you then.
 */
public class PhoneScreen extends Screen {
    private static final int W = 150, H = 220;
    private int page;
    /** The Teammates page (null = Contacts). */
    private final com.xenowarriors.network.PhoneTeamPacket team;
    /** The Factions page: call one you're on good terms with for backup. */
    private boolean factions;
    /** The Requests app (null = not on it): what your bots are asking you for. */
    private com.xenowarriors.network.RequestsPacket requests;
    /** The Settings app: wallpaper, ringtone, volume, alerts, clock, accent. */
    private boolean settings;
    /** A ringtone being previewed: ticks into it (-1: none). */
    private int preview = -1;
    /** The Contacts app (who's online to call). */
    private boolean contacts;
    /** The Side Missions app (null = not on it). */
    private com.xenowarriors.network.PhoneSidesPacket sides;
    /** (client) the Side Missions app was asked for: open it when the list comes. */
    private static boolean wantSides;

    /** (Tests too) opens the Side Missions app (asks the server for the list). */
    public static void openSides() { wantSides = true; ModNetwork.sendToServer(new PhoneActionPacket(6, new UUID(0, 0))); }

    /** (Tests too) opens the Contacts app. */
    public static void openContacts() { PhoneScreen s = new PhoneScreen(); s.contacts = true; Minecraft.getInstance().setScreen(s); }

    /** The server sent the side missions: show the app if it was asked for (else it just feeds the home screen's notification). */
    public static void showSides(com.xenowarriors.network.PhoneSidesPacket m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof PhoneScreen ps && ps.sides != null) { int pg = ps.page; PhoneScreen s = new PhoneScreen(); s.sides = m; s.page = Math.max(0, Math.min(pg, (m.entries().size() - 1) / SIDE_PER_PAGE)); mc.setScreen(s); return; }
        if (!wantSides) return;
        wantSides = false;
        PhoneScreen s = new PhoneScreen();
        s.sides = m;
        mc.setScreen(s);
    }

    /** On the home screen (no app open). */
    private boolean home() { return team == null && !factions && requests == null && !settings && !contacts && sides == null && !music && !kf && !garage && !delivery; }

    /** The Garage app (your own vehicles) and the Delivery app (orders to your Home Chest). */
    private boolean garage, delivery;
    /** Garage: the vehicle being looked at (its slot; -1 the list), or the shop. */
    private int garageSel = -1;
    private boolean garageShop;

    /** (Tests too) opens the Garage app (asks the server for its state). */
    public static void openGarage() {
        ModNetwork.sendToServer(new com.xenowarriors.network.PhoneAppPacket(com.xenowarriors.network.PhoneAppPacket.GARAGE_REQUEST, ""));
        PhoneScreen s = new PhoneScreen(); s.garage = true; Minecraft.getInstance().setScreen(s);
    }

    /** (Tests too) opens the Delivery app (asks the server for its state). */
    public static void openDelivery() {
        ModNetwork.sendToServer(new com.xenowarriors.network.PhoneAppPacket(com.xenowarriors.network.PhoneAppPacket.DELIVERY_REQUEST, ""));
        PhoneScreen s = new PhoneScreen(); s.delivery = true; Minecraft.getInstance().setScreen(s);
    }

    /** The Music app; the KF (Kusini's Farm) app. */
    private boolean music, kf;

    /** (Tests too) opens the Music app. */
    public static void openMusic() { PhoneScreen s = new PhoneScreen(); s.music = true; Minecraft.getInstance().setScreen(s); }

    /** (Tests too) opens the KF app (asks the server for its state). */
    public static void openKf() {
        ModNetwork.sendToServer(new com.xenowarriors.network.PhoneAppPacket(com.xenowarriors.network.PhoneAppPacket.KF_REQUEST, ""));
        PhoneScreen s = new PhoneScreen(); s.kf = true; Minecraft.getInstance().setScreen(s);
    }

    /** The KF state came: redraw that app. */
    public void refreshApp() { if (kf || garage || delivery) init(); }

    /** (Tests too) opens the Settings app. */
    public static void openSettings() { PhoneScreen s = new PhoneScreen(); s.settings = true; Minecraft.getInstance().setScreen(s); }

    static int setting(int key) { return com.xenowarriors.item.PhoneSettings.CLIENT[key]; }
    static int accent() {
        int a = Math.floorMod(setting(com.xenowarriors.item.PhoneSettings.ACCENT), com.xenowarriors.item.PhoneSettings.ACCENT_COLORS.length);
        if (a == com.xenowarriors.item.PhoneSettings.THEME_ACCENT) return theme().ink();                // (who you play)
        return com.xenowarriors.item.PhoneSettings.ACCENT_COLORS[a];
    }

    /** The phone of who you're playing (PhoneThemes). */
    static com.xenowarriors.item.PhoneThemes.Theme theme() { return com.xenowarriors.item.PhoneThemes.of(ClientCharacterData.getLocal()); }

    /** The server sent the Requests app: show it (or refresh it). */
    public static void showRequests(com.xenowarriors.network.RequestsPacket m) {
        Minecraft mc = Minecraft.getInstance();
        int page = mc.screen instanceof PhoneScreen ps && ps.requests != null ? ps.page : 0;
        PhoneScreen s = new PhoneScreen();
        s.requests = m;
        s.page = Math.max(0, Math.min(page, (m.entries().size() - 1) / REQ_PER_PAGE));
        mc.setScreen(s);
    }

    /** (Tests too) opens the Requests app (asks the server for the list). */
    public static void openRequests() { ModNetwork.sendToServer(new com.xenowarriors.network.RequestActionPacket(0, "")); }

    /** (Tests too) opens the Factions page (asks the server for your standing first). */
    public static void openFactions() {
        com.xenowarriors.network.RepPacket.CLIENT = new int[0];
        ModNetwork.sendToServer(new com.xenowarriors.network.RepPacket(new int[0]));
        PhoneScreen s = new PhoneScreen();
        s.factions = true;
        Minecraft.getInstance().setScreen(s);
    }

    public PhoneScreen() { this(null); }

    public PhoneScreen(com.xenowarriors.network.PhoneTeamPacket team) {
        super(Component.literal("Phone"));
        this.team = team;
    }

    /** The server sent the Teammates page: show it (or refresh it). */
    public static void showTeam(com.xenowarriors.network.PhoneTeamPacket m) {
        Minecraft mc = Minecraft.getInstance();
        int page = mc.screen instanceof PhoneScreen ps && ps.team != null ? ps.page : 0;
        PhoneScreen s = new PhoneScreen(m);
        s.page = page;
        mc.setScreen(s);
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    @Override
    protected void init() {
        clearWidgets();
        if (!home())                                                              // every app: a back arrow, top left, to the home screen
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("<"), b -> minecraft.setScreen(new PhoneScreen()))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Back"))).bounds(left() + 4, top() + 10, 14, 13).build());
        if (settings) { initSettings(); return; }
        if (music) { initMusic(); return; }
        if (kf) { initKf(); return; }
        if (garage) { initGarage(); return; }
        if (delivery) { initDelivery(); return; }
        if (team != null) { initTeam(); return; }
        if (factions) { initFactions(); return; }
        if (requests != null) { initRequests(); return; }
        if (sides != null) { initSides(); return; }
        if (!contacts) { initHome(); return; }
        Minecraft mc = Minecraft.getInstance();
        List<net.minecraft.client.multiplayer.PlayerInfo> people = new ArrayList<>();
        if (mc.getConnection() != null && mc.player != null)
            for (var info : mc.getConnection().getOnlinePlayers()) if (!info.getProfile().getId().equals(mc.player.getUUID())) people.add(info);
        people.sort((a, b) -> a.getProfile().getName().compareToIgnoreCase(b.getProfile().getName()));
        int perPage = 6, x = left() + 12, y = top() + 30;
        int start = page * perPage;
        for (int i = start; i < Math.min(people.size(), start + perPage); i++) {
            var info = people.get(i);
            UUID id = info.getProfile().getId();
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("📞 " + info.getProfile().getName()), b -> {
                ModNetwork.sendToServer(new PhoneActionPacket(0, id));
                onClose();
            }).bounds(x, y, W - 24, 18).build());
            y += 21;
        }
        if (people.isEmpty()) addRenderableOnly((g, mx, my, pt) -> g.drawCenteredString(font, "Nobody else online", left() + W / 2, top() + 60, 0x9090A0));
        if (page > 0) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("<"), b -> { page--; init(); }).bounds(x, top() + 180, 20, 16).build());
        if (start + perPage < people.size()) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(">"), b -> { page++; init(); }).bounds(left() + W - 32, top() + 180, 20, 16).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Pretend call"), b -> {
            ModNetwork.sendToServer(new PhoneActionPacket(2, new UUID(0, 0)));
            onClose();
        }).bounds(x + 24, top() + 180, W - 72, 16).build());
    }

    // ---------------------------------------------------------------- the home screen: app bubbles, a notification on top

    /** An app on the home screen: its label, its round bubble's colour, its icon (a character drawn big), and what it opens. */
    private record App(String label, int color, String icon, String tip, Runnable open) {}

    private List<App> apps() {
        List<App> l = new ArrayList<>(baseApps());
        if (com.xenowarriors.network.KfStatePacket.CLIENT.getBoolean("app"))     // (Fox Girl's farm: once she's given you her phone)
            l.add(l.size() - 1, new App("KF", 0xFFE8801A, "\u2618", "Kusini's Farm: Fox Girl's deliveries - ask her for one, see where it's going", PhoneScreen::openKf));
        return l;
    }

    private List<App> baseApps() {
        return List.of(
                new App("Phone", 0xFF2FB463, "\u260E", "Call someone online (or a pretend call)", PhoneScreen::openContacts),
                new App("Team", 0xFF2E7FD8, "\u263B", "Call a busy teammate and ask them to join you when they're done",
                        () -> ModNetwork.sendToServer(new PhoneActionPacket(3, new UUID(0, 0)))),
                new App("Factions", 0xFFD8443A, "\u2691", "Call a faction you're Friendly with for backup", PhoneScreen::openFactions),
                new App("Requests", 0xFFF0912E, "\u2709", "What your bots are asking you for - bring it and give it to them for bond", PhoneScreen::openRequests),
                new App("Side Missions", 0xFF8A4AD8, "\u2694", "Every side mission, how many you've done - and start one from here", PhoneScreen::openSides),
                new App("Music", 0xFFE0408A, "\u266B", "Play the Xeno Warriors songs - on your phone, or on a Bluetooth speaker near you", PhoneScreen::openMusic),
                new App("Garage", 0xFF3A9AA8, "\u26DF", "Your own cars, bikes and helicopters: buy one, upgrade it, and call it to you", PhoneScreen::openGarage),
                new App("Delivery", 0xFFB8862E, "\u2302", "Order supplies with Money - a courier drops them in your Home Chest", PhoneScreen::openDelivery),
                new App("Settings", 0xFF6A7080, "\u2699", "Wallpaper, ringtone, alerts, clock, colour", PhoneScreen::openSettings));
    }

    /** Where app i's bubble sits (its middle): three across, two rows, under the notification. */
    private int appCols() { return apps().size() > 9 ? 4 : 3; }                     // (ten or more: four across - a fourth row sat on the names above it)
    private int appX(int i) { return left() + W / appCols() / 2 + (i % appCols()) * W / appCols(); }
    private int appY(int i) { return top() + 74 + (i / appCols()) * 52; }
    static final int BUBBLE = 15;

    private static final java.util.Map<String, java.util.Optional<net.minecraft.resources.ResourceLocation>> ICONS = new java.util.HashMap<>();

    /** An app's icon picture (textures/gui/phone/app_<name>.png), if it has one. */
    static net.minecraft.resources.ResourceLocation appIcon(String label) {
        return ICONS.computeIfAbsent(label, k -> {
            var id = com.xenowarriors.XenoWarriors.id("textures/gui/phone/app_" + k.toLowerCase(java.util.Locale.ROOT).replace(' ', '_') + ".png");
            return Minecraft.getInstance().getResourceManager().getResource(id).isPresent() ? java.util.Optional.of(id) : java.util.Optional.empty();
        }).orElse(null);
    }

    /** A round app bubble you can press. */
    private final class Bubble extends net.minecraft.client.gui.components.AbstractButton {
        final App app;
        Bubble(App app, int cx, int cy) { super(cx - BUBBLE, cy - BUBBLE, BUBBLE * 2, BUBBLE * 2 + 12, Component.literal(app.label())); this.app = app;
            setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(app.tip()))); }
        @Override public void onPress() { app.open().run(); }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            int cx = getX() + BUBBLE, cy = getY() + BUBBLE;
            boolean hot = isHoveredOrFocused();
            disc(g, cx, cy + 1, BUBBLE, 0x50000000);                               // (its shadow)
            net.minecraft.resources.ResourceLocation art = appIcon(app.label());
            if (art != null) {                                                       // (the app's own icon - the user's art)
                int r = hot ? BUBBLE + 1 : BUBBLE;
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                g.blit(art, cx - r, cy - r, r * 2, r * 2, 0, 0, 64, 64, 64, 64);
                com.mojang.blaze3d.systems.RenderSystem.disableBlend();
            } else {
                disc(g, cx, cy, BUBBLE, hot ? lighter(app.color()) : app.color());
                disc(g, cx - 4, cy - 5, 5, 0x30FFFFFF);                              // (a shine)
                g.pose().pushPose(); g.pose().translate(cx, cy - 6, 0); g.pose().scale(1.6F, 1.6F, 1F);
                g.drawCenteredString(font, app.icon(), 0, 0, 0xFFFFFFFF);
                g.pose().popPose();
            }
            float k = Math.min(0.7F, (W / (float) appCols() - 3) / Math.max(1, font.width(app.label())));
            g.pose().pushPose(); g.pose().translate(cx, cy + BUBBLE + 3, 0); g.pose().scale(k, k, 1F);
            g.drawCenteredString(font, app.label(), 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
        }
        @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput n) { defaultButtonNarrationText(n); }
    }

    /** A flip phone's tile / a brick phone's numbered line. */
    private final class Row extends net.minecraft.client.gui.components.AbstractButton {
        final App app; final int n; final boolean tile;
        Row(App app, int n, int x, int y, int w, int h, boolean tile) { super(x, y, w, h, Component.literal(app.label())); this.app = app; this.n = n; this.tile = tile;
            setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(app.tip()))); }
        @Override public void onPress() { app.open().run(); }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean hot = isHoveredOrFocused();
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            if (tile) {
                g.fill(x, y, x + w, y + h, hot ? 0xFF3A6AA8 : 0xFF1C3456);
                g.fill(x, y, x + w, y + 1, 0xFF6A9AD8);
                g.fill(x + 3, y + 3, x + 15, y + 15, app.color());
                g.drawCenteredString(font, app.icon(), x + 9, y + 5, 0xFFFFFFFF);
                small(g, app.label(), x + 18, y + 7, hot ? 0xFFFFFFFF : 0xFFC8DCF0, w - 20);
            } else {
                if (hot) g.fill(x, y, x + w, y + h, 0xFF9CC070);
                String line = (n + 1) + " " + app.label().toUpperCase(java.util.Locale.ROOT);
                g.drawString(font, line, x + 3, y + 4, hot ? 0xFF14200C : 0xFF9CC070, false);
                if (hot) g.drawString(font, ">", x + w - 8, y + 4, 0xFF14200C, false);
            }
        }
        @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput n) { defaultButtonNarrationText(n); }
    }

    // ---------------------------------------------------------------- which phone: a smartphone, a flip phone or an old brick (and cracked?)

    /** The phone you're using: the one in your hand (or the first in your bag). */
    static net.minecraft.world.item.ItemStack held() {
        var p = Minecraft.getInstance().player;
        if (p == null) return net.minecraft.world.item.ItemStack.EMPTY;
        if (p.getMainHandItem().getItem() instanceof com.xenowarriors.item.PhoneItem) return p.getMainHandItem();
        if (p.getOffhandItem().getItem() instanceof com.xenowarriors.item.PhoneItem) return p.getOffhandItem();
        for (var s : p.getInventory().items) if (s.getItem() instanceof com.xenowarriors.item.PhoneItem) return s;
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    /** 0 smartphone, 1 flip phone, 2 brick phone. */
    static int model() { var s = held(); return s.isEmpty() ? 0 : com.xenowarriors.item.PhoneItem.style(s); }
    static boolean cracked() { return com.xenowarriors.item.PhoneItem.cracked(held()); }

    static int lighter(int c) {
        int r = Math.min(255, (c >> 16 & 255) + 40), gg = Math.min(255, (c >> 8 & 255) + 40), b = Math.min(255, (c & 255) + 40);
        return 0xFF000000 | r << 16 | gg << 8 | b;
    }

    /** A filled circle. */
    static void disc(GuiGraphics g, int cx, int cy, int r, int col) {
        for (int dy = -r; dy <= r; dy++) {
            int w = (int) Math.round(Math.sqrt(r * r - dy * dy + 0.5));
            g.fill(cx - w, cy + dy, cx + w, cy + dy + 1, col);
        }
    }

    private void initHome() {
        var list = apps();
        int m = model();
        for (int i = 0; i < list.size(); i++) {
            if (m == 0) addRenderableWidget(new Bubble(list.get(i), appX(i), appY(i)));
            else if (m == 1) addRenderableWidget(new Row(list.get(i), i, left() + 6 + (i % 2) * (W / 2 - 3), top() + 46 + (i / 2) * 31, W / 2 - 9, 28, true));   // (a flip phone: a grid of tiles)
            else addRenderableWidget(new Row(list.get(i), i, left() + 6, top() + 40 + i * 17, W - 12, 15, false));                  // (a brick phone: a numbered list)
        }
        // (the notification needs the side missions - asked for quietly, for the home screen)
        if (!homeAsked) { homeAsked = true; ModNetwork.sendToServer(new PhoneActionPacket(8, new UUID(0, 0))); }
    }
    private boolean homeAsked;

    /** The notification on top of the home screen: the most useful thing to know right now. */
    private String[] notification() {
        float bat = battery();
        if (bat >= 0 && bat <= 15) return new String[]{"\u26A1", "Battery low: " + Math.round(bat) + "%", "Charge it with a Battery Pack"};
        var sp = com.xenowarriors.network.PhoneSidesPacket.CLIENT;
        if (!sp.current().isEmpty()) return new String[]{"\u2694", "Side mission", sp.current()};
        int ready = 0; String first = null;
        for (var e : sp.entries()) if (e.status() == 0) { ready++; if (first == null) first = e.name() + ": " + e.title(); }
        if (ready > 0) return new String[]{"\u2694", ready + " side mission" + (ready > 1 ? "s" : "") + " ready", first + (ready > 1 ? " and more" : "")};
        int[] pr = sideProgress(sp);
        if (pr[1] > 0) return new String[]{"\u2714", "Side missions: " + pr[0] + "/" + pr[1] + " done", "Nobody needs you right now"};
        return new String[]{"\u2709", "No new notifications", ""};
    }

    /** The faction behind a "fac:" key (null: not one). */
    static com.xenowarriors.faction.Faction facOf(String key) {
        if (!key.startsWith("fac:")) return null;
        try { return com.xenowarriors.faction.Faction.valueOf(key.substring(4)); } catch (Exception ex) { return null; }
    }

    static int[] sideProgress(com.xenowarriors.network.PhoneSidesPacket sp) {
        int d = 0;
        int all = 0;
        for (var e : sp.entries()) { if (e.ch().startsWith("fac:")) continue; all++; if (e.done()) d++; }   // (the factions' jobs don't count: they come round again)
        return new int[]{d, all};
    }

    private void renderHome(GuiGraphics g) {
        int m = model();
        if (m != 0) {                                                             // the older phones: a plain header, the news in one line
            String[] n = notification();
            int x0 = left() + 6, c = m == 1 ? 0xFFC8DCF0 : 0xFF9CC070;
            g.drawString(font, m == 1 ? "MENU" : "* MAIN MENU *", x0, top() + 14, c, false);
            g.drawString(font, clock(), left() + W - 6 - font.width(clock()), top() + 14, c, false);
            small(g, n[1].isEmpty() ? "" : (m == 2 ? n[1].toUpperCase(java.util.Locale.ROOT) : n[1]), x0, top() + 26, m == 1 ? 0xFFFFE080 : 0xFFB8E090, W - 12);
            g.fill(x0, top() + 34, left() + W - 6, top() + 35, c);
            return;
        }
        int x = left() + 6, y = top() + 14, w = W - 12;
        String[] n = notification();
        g.fill(x, y + 1, x + w, y + 31, 0x40000000);
        g.fill(x + 1, y, x + w - 1, y + 30, 0xE0F2F3F6);                              // (a light card, rounded corners)
        disc(g, x + 11, y + 11, 7, accent());
        g.drawCenteredString(font, n[0], x + 11, y + 7, 0xFFFFFFFF);
        small(g, n[1], x + 22, y + 6, 0xFF202430, w - 26);
        if (!n[2].isEmpty()) small(g, n[2], x + 22, y + 17, 0xFF5A6070, w - 26);
        // the date line under it, like a home screen clock widget
        g.pose().pushPose(); g.pose().translate(left() + W / 2F, top() + 49, 0); g.pose().scale(1.4F, 1.4F, 1F);
        g.drawCenteredString(font, clock(), 0, 0, 0xFFFFFFFF);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- Side Missions

    static final int SIDE_PER_PAGE = 5;

    private void initSides() {
        int x = left() + 8, bw = W - 16, y0 = top() + 46;
        var list = sides.entries();
        int start = page * SIDE_PER_PAGE;
        for (int i = start; i < Math.min(list.size(), start + SIDE_PER_PAGE); i++) {
            var e = list.get(i);
            int yy = y0 + (i - start) * 26, idx = i;
            boolean fac = e.ch().startsWith("fac:");
            String label = e.status() == 0 ? (fac ? "Take" : "Go") : e.status() == 1 ? Math.max(1, e.waitTicks() / 1200 + 1) + "m" : e.status() == 3 ? "On" : e.status() == 4 ? "\u2714" : "?";
            Button b = addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(label), btn -> {
                ModNetwork.sendToServer(new PhoneActionPacket(7, new UUID(0, idx)));
                onClose();
            }).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(fac && e.status() == 0 ? "Take the job - beat them out in the world (not on missions); the standing comes when it's done"
                    : fac && e.status() == 3 ? "On it: " + e.what() : e.status() == 0 ? "Start it now - you (and whoever's with you at a hub) go to its arena"
                    : e.status() == 1 ? "They'll have something for you in about " + Math.max(1, e.waitTicks() / 1200 + 1) + " min" : e.status() == 4 ? "Done - completed" : "Meet them in the story first")))
                    .bounds(x + bw - 22, yy + 4, 22, 14).build());
            b.active = e.status() == 0 && (fac || sides.current().isEmpty());
        }
        if (page > 0) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("<"), b -> { page--; init(); }).bounds(x, top() + 180, 20, 16).build());
        if (start + SIDE_PER_PAGE < list.size()) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(">"), b -> { page++; init(); }).bounds(left() + W - 28, top() + 180, 20, 16).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Home"), b -> minecraft.setScreen(new PhoneScreen())).bounds(x + 24, top() + 180, W - 64, 16).build());
    }

    private void renderSides(GuiGraphics g) {
        int x = left() + 8, bw = W - 16;
        int[] pr = sideProgress(sides);
        // the progress bar: how many you've done (at least once), of them all
        int by = top() + 27;
        small(g, "Done " + pr[0] + " of " + pr[1] + (pr[1] > 0 && pr[0] >= pr[1] ? " - all of them!" : ""), x, by, 0xFFFFFFFF, bw - 30);
        String pct = (pr[1] == 0 ? 0 : Math.round(100F * pr[0] / pr[1])) + "%";
        small(g, pct, x + bw - font.width(pct) * 0.6F > 0 ? x + bw - (int) (font.width(pct) * 0.6F) : x, by, 0xFFFFFFFF, 30);
        g.fill(x, by + 7, x + bw, by + 13, 0xFF202430);
        int fill = pr[1] == 0 ? 0 : Math.round((bw - 2) * pr[0] / (float) pr[1]);
        g.fill(x + 1, by + 8, x + 1 + fill, by + 12, pr[0] >= pr[1] && pr[1] > 0 ? 0xFFFFD040 : accent());
        if (!sides.current().isEmpty()) small(g, sides.current(), x, by + 15, 0xFFFFD040, bw);
        var list = sides.entries();
        int start = page * SIDE_PER_PAGE, y0 = top() + 46;
        for (int i = start; i < Math.min(list.size(), start + SIDE_PER_PAGE); i++) {
            var e = list.get(i);
            var t = com.xenowarriors.character.CharacterType.byId(e.ch());
            int yy = y0 + (i - start) * 26;
            g.fill(x - 2, yy, x + bw + 2, yy + 23, 0x60000000);
            var fac = facOf(e.ch());
            if (fac != null) {                                                     // a faction's job
                g.fill(x, yy + 3, x + 17, yy + 20, 0xFF000000 | fac.color);
                g.drawCenteredString(font, fac.title.substring(0, 1), x + 9, yy + 8, 0xFFFFFFFF);
                small(g, e.name() + " - " + e.title(), x + 20, yy + 3, 0xFF000000 | fac.color, bw - 20 - 24);
                small(g, e.what(), x + 20, yy + 13, e.status() == 3 ? 0xFFFFD040 : 0xFFB0B8C8, bw - 20 - 24);
                continue;
            }
            if (e.status() != 2) com.xenowarriors.client.journey.JourneyScreen.face(g, t, x, yy + 3, 17);
            else g.drawCenteredString(font, "?", x + 8, yy + 8, 0xFF8890A0);
            small(g, (e.done() ? "\u2714 " : "") + e.name() + " - " + e.title(), x + 20, yy + 3, e.status() == 2 ? 0xFF8890A0 : 0xFF000000 | (t.getColor() & 0xFFFFFF), bw - 20 - 24);
            small(g, e.what(), x + 20, yy + 13, 0xFFB0B8C8, bw - 20 - 24);
        }
    }

    /** The battery of the phone you're using (-1: none). */
    private float battery() {
        if (minecraft == null || minecraft.player == null) return -1;
        var ph = com.xenowarriors.item.PhoneBattery.phone(minecraft.player);
        return ph.isEmpty() ? -1 : com.xenowarriors.item.PhoneBattery.level(ph);
    }

    private void initFactions() {
        int x = left() + 10, y = top() + 28, bw = W - 20;
        var all = com.xenowarriors.faction.Faction.values();
        for (int i = 0; i < all.length; i++) {
            var f = all[i];
            int yy = y + i * 36;
            Button b = addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("📞 Backup"), btn -> {
                ModNetwork.sendToServer(new PhoneActionPacket(5, new UUID(0, f.ordinal())));
                onClose();
            }).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("About 10 of their people come and fight with you (Friendly or better; every 10 minutes)")))
                    .bounds(x + bw - 56, yy + 16, 56, 14).build());
            int[] v = com.xenowarriors.network.RepPacket.CLIENT;
            b.active = v.length > i && com.xenowarriors.faction.Reputation.Tier.of(v[i]).atLeast(com.xenowarriors.faction.Reputation.Tier.FRIENDLY);
        }
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Home"), b -> minecraft.setScreen(new PhoneScreen())).bounds(x + 24, top() + 180, W - 68, 16).build());
    }

    private void renderFactions(GuiGraphics g) {
        int x = left() + 10, y = top() + 28;
        var all = com.xenowarriors.faction.Faction.values();
        int[] v = com.xenowarriors.network.RepPacket.CLIENT;
        for (int i = 0; i < all.length; i++) {
            var f = all[i];
            int yy = y + i * 36;
            g.fill(x - 2, yy - 2, x + W - 18, yy + 32, 0x60000000);
            g.fill(x - 2, yy - 2, x + 1, yy + 32, 0xFF000000 | f.color);
            small(g, f.title, x + 4, yy + 2, 0xFF000000 | f.color, W - 30);
            if (v.length > i) {
                var t = com.xenowarriors.faction.Reputation.Tier.of(v[i]);
                small(g, t.title + " (" + v[i] + ")", x + 4, yy + 13, 0xFF000000 | t.color, W - 90);
            } else small(g, "...", x + 4, yy + 13, 0xFF9AA0B8, 40);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (minecraft != null && minecraft.player != null && !minecraft.player.isCreative()) {   // (the battery died while it was open)
            var ph = com.xenowarriors.item.PhoneBattery.phone(minecraft.player);
            if (!ph.isEmpty() && com.xenowarriors.item.PhoneBattery.dead(ph)) { onClose(); return; }
        }
        if (factions && com.xenowarriors.network.RepPacket.CLIENT.length > 0 && !factionsReady) { factionsReady = true; init(); }   // (your standing came in: buttons on)
        tickPreview();
    }
    private boolean factionsReady;

    private static final int TEAM_PER_PAGE = 4, REQ_PER_PAGE = 4;
    /** The element picked for Zane's crystal work. */
    private static int zanePick;
    private static final int[] TIER_COLOR = {0xFFB0B8C8, 0xFF60D0FF, 0xFFFFB040, 0xFFFF60D0};

    private void initRequests() {
        int x = left() + 10, y = top() + 28, bw = W - 20;
        var list = requests.entries();
        int start = page * REQ_PER_PAGE;
        for (int i = start; i < Math.min(list.size(), start + REQ_PER_PAGE); i++) {
            var e = list.get(i);
            if (e.minutes() >= 0) continue;                                       // (waiting: nothing to press)
            int yy = y + (i - start) * 36;
            if (e.key().startsWith(com.xenowarriors.bot.SkyRoundOrders.PREFIX)) {   // Yuri / Technica: Sky Rounds
                Button ask = addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Ask"), btn -> ModNetwork.sendToServer(new com.xenowarriors.network.RequestActionPacket(1, e.key())))
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Hands over " + e.n() + " of your rounds; they come back as Sky Rounds in " + com.xenowarriors.bot.SkyRoundOrders.MINUTES + " minutes")))
                        .bounds(x + bw - 30, yy + 2, 30, 13).build());
                ask.active = !e.item().isEmpty() && e.have() >= e.n();
                continue;
            }
            if (e.key().startsWith("zane:")) {                                    // Zane's crystal work: pick the element, ask
                boolean pick = !e.key().equals(com.xenowarriors.bot.ZaneCrystals.REMOVE);
                Button ask = addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Ask"), btn -> ModNetwork.sendToServer(new com.xenowarriors.network.RequestActionPacket(1,
                                pick ? e.key() + ":" + com.xenowarriors.bot.ZaneCrystals.CHOICES[zanePick].id() : e.key())))
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Gives Zane the materials and he does it")))
                        .bounds(x + bw - 30, yy + 2, 30, 13).build());
                ask.active = e.have() > 0;
                if (pick) {
                    addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("<"), btn -> { zanePick = (zanePick + com.xenowarriors.bot.ZaneCrystals.CHOICES.length - 1) % com.xenowarriors.bot.ZaneCrystals.CHOICES.length; })
                            .bounds(x + bw - 74, yy + 19, 11, 11).build());
                    addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(">"), btn -> { zanePick = (zanePick + 1) % com.xenowarriors.bot.ZaneCrystals.CHOICES.length; })
                            .bounds(x + bw - 11, yy + 19, 11, 11).build());
                }
                continue;
            }
            if (e.have() < 0) continue;                                             // (a bot's on it)
            if (facOf(e.key()) == null)                                             // (a bot's request: hand it to a bot you're close to)
                addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Bot"), btn -> ModNetwork.sendToServer(new com.xenowarriors.network.RequestActionPacket(3, e.key())))
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Hand it to a bot you're close to (bond " + com.xenowarriors.bot.BotItemRequests.HANDOFF_BOND
                                + "+): they get it done in a few minutes, and the bond is split - half to you, half to them")))
                        .bounds(x + bw - 74, yy + 2, 26, 13).build());
            Button give = addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Give"), btn ->
                    ModNetwork.sendToServer(new com.xenowarriors.network.RequestActionPacket(1, e.key())))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Takes " + e.n() + " from your inventory and gives them to " + e.name())))
                    .bounds(x + bw - 46, yy + 2, 34, 13).build());
            give.active = e.have() >= e.n();
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("✕"), btn ->
                    ModNetwork.sendToServer(new com.xenowarriors.network.RequestActionPacket(2, e.key())))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Say no - they'll ask for something else in a few minutes")))
                    .bounds(x + bw - 11, yy + 2, 11, 13).build());
        }
        if (list.isEmpty()) addRenderableOnly((g, mx, my, pt) -> g.drawCenteredString(font, "No requests right now", left() + W / 2, top() + 60, 0x9090A0));
        if (page > 0) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("<"), b -> { page--; init(); }).bounds(x, top() + 180, 20, 16).build());
        if (start + REQ_PER_PAGE < list.size()) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(">"), b -> { page++; init(); }).bounds(left() + W - 30, top() + 180, 20, 16).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Home"), b -> minecraft.setScreen(new PhoneScreen())).bounds(x + 24, top() + 180, W - 68, 16).build());
    }

    private void renderRequests(GuiGraphics g) {
        int x = left() + 10, y = top() + 28;
        var list = requests.entries();
        int start = page * REQ_PER_PAGE;
        for (int i = start; i < Math.min(list.size(), start + REQ_PER_PAGE); i++) {
            var e = list.get(i);
            var t = com.xenowarriors.character.CharacterType.byId(e.type());
            int yy = y + (i - start) * 36;
            g.fill(x - 2, yy - 2, x + W - 18, yy + 32, 0x60000000);
            var fac = facOf(e.key());
            if (fac != null) {                                                     // a faction's request
                g.fill(x - 2, yy - 2, x + 1, yy + 32, 0xFF000000 | fac.color);
                g.fill(x + 2, yy, x + 18, yy + 16, 0xFF000000 | fac.color);
                g.drawCenteredString(font, fac.title.substring(0, 1), x + 10, yy + 4, 0xFFFFFFFF);
                small(g, e.name(), x + 21, yy + 1, 0xFF000000 | fac.color, W - 20 - 21 - 50);
                if (e.minutes() >= 0) { small(g, "Nothing they need right now (~" + Math.max(1, e.minutes()) + " min)", x + 21, yy + 12, 0xFF9AA0B8, W - 20 - 21); continue; }
                int tr = Math.max(0, Math.min(2, e.tier()));
                small(g, "Faction request  +" + com.xenowarriors.faction.FactionRequests.REP[tr] + " standing, " + com.xenowarriors.faction.FactionRequests.MONEY[tr] + " Money", x + 21, yy + 9, TIER_COLOR[tr], W - 20 - 21 - 50);
                g.renderItem(e.item(), x + 2, yy + 16);
                small(g, e.n() + "x " + e.item().getHoverName().getString(), x + 21, yy + 18, 0xFFFFFFFF, W - 20 - 21);
                small(g, "You have " + Math.min(e.have(), 9999) + "/" + e.n(), x + 21, yy + 25, e.have() >= e.n() ? 0xFF70E070 : 0xFFE07070, W - 20 - 21);
                continue;
            }
            if (e.minutes() < 0) g.fill(x - 2, yy - 2, x + 1, yy + 32, TIER_COLOR[Math.max(0, Math.min(3, e.tier()))]);
            com.xenowarriors.client.journey.JourneyScreen.face(g, t, x + 2, yy, 16);
            small(g, e.name(), x + 21, yy + 1, 0xFF000000 | (t.getColor() & 0xFFFFFF), W - 20 - 21 - 78);   // (room for Bot, Give and no)
            if (e.key().startsWith(com.xenowarriors.bot.SkyRoundOrders.PREFIX)) {   // Yuri / Technica: Sky Rounds
                g.fill(x - 2, yy - 2, x + 1, yy + 32, 0xFF60C8FF);
                if (!e.item().isEmpty()) g.renderItem(e.item(), x + 2, yy + 16);
                if (e.minutes() >= 0) { small(g, "Working on " + e.n() + " Sky Rounds (~" + Math.max(1, e.minutes()) + " min)", x + 21, yy + 12, 0xFF9AA0B8, W - 20 - 21); continue; }
                if (e.item().isEmpty()) { small(g, "Hold a gun so they know which rounds", x + 21, yy + 12, 0xFFE07070, W - 20 - 21); continue; }
                small(g, e.n() + " rounds -> " + e.n() + " Sky Rounds (" + com.xenowarriors.bot.SkyRoundOrders.MINUTES + " min)", x + 21, yy + 11, 0xFF60C8FF, W - 20 - 21 - 34);
                small(g, "You have " + Math.min(e.have(), 9999) + "/" + e.n(), x + 21, yy + 21, e.have() >= e.n() ? 0xFF70E070 : 0xFFE07070, W - 20 - 21);
                continue;
            }
            if (e.key().startsWith("zane:")) {                                      // Zane's crystal work
                g.fill(x - 2, yy - 2, x + 1, yy + 32, 0xFFB070FF);
                if (e.minutes() >= 0) { small(g, "Resting (~" + e.minutes() + " min)", x + 21, yy + 12, 0xFF9AA0B8, W - 20 - 21); continue; }
                boolean rm = e.key().equals(com.xenowarriors.bot.ZaneCrystals.REMOVE);
                small(g, (rm ? com.xenowarriors.bot.ZaneCrystals.REMOVE_CORRUPTED : com.xenowarriors.bot.ZaneCrystals.MAKE_CORRUPTED) + " Corrupted Shards + "
                        + (rm ? com.xenowarriors.bot.ZaneCrystals.REMOVE_SKY : com.xenowarriors.bot.ZaneCrystals.MAKE_SKY) + " Sky Crystals", x + 21, yy + 10, e.have() > 0 ? 0xFF70E070 : 0xFFE07070, W - 20 - 21 - 34);
                g.renderItem(e.item(), x + 2, yy + 16);
                if (!rm) {
                    var el = com.xenowarriors.bot.ZaneCrystals.CHOICES[zanePick];
                    String nm = el.title();
                    int cx = x + (W - 20) - 37;
                    g.drawCenteredString(font, nm, cx, yy + 21, 0xFF000000 | el.color);
                } else small(g, "Then you can take another crystal", x + 21, yy + 21, 0xFF9AA0B8, W - 20 - 21);
                continue;
            }
            if (e.minutes() >= 0) { small(g, "Thinking of what to ask next (~" + e.minutes() + " min)", x + 21, yy + 12, 0xFF9AA0B8, W - 20 - 21); continue; }
            int tier = Math.max(0, Math.min(3, e.tier()));
            small(g, com.xenowarriors.bot.BotItemRequests.TIER[tier] + " request  ♥ +" + com.xenowarriors.bot.BotItemRequests.BOND_LEVELS[tier] + " bond", x + 21, yy + 9, TIER_COLOR[tier], W - 20 - 21 - 78);
            g.renderItem(e.item(), x + 2, yy + 16);
            small(g, e.n() + "x " + e.item().getHoverName().getString(), x + 21, yy + 18, 0xFFFFFFFF, W - 20 - 21);
            if (e.have() < 0) small(g, "A bot's getting it done", x + 21, yy + 25, 0xFF88CCFF, W - 20 - 21);
            else small(g, "You have " + Math.min(e.have(), 9999) + "/" + e.n(), x + 21, yy + 25, e.have() >= e.n() ? 0xFF70E070 : 0xFFE07070, W - 20 - 21);
        }
    }

    private void initTeam() {
        int x = left() + 10, y = top() + 28, bw = W - 20;
        var list = team.entries();
        int start = page * TEAM_PER_PAGE;
        for (int i = start; i < Math.min(list.size(), start + TEAM_PER_PAGE); i++) {
            var e = list.get(i);
            var t = com.xenowarriors.character.CharacterType.byId(e.id());
            int yy = y + (i - start) * 36;
            Button b = addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(e.minutes() == -2 ? "No number" : e.called() ? "✔ Called" : e.ordered() ? "On your job" : "📞 Call"), btn ->
                    ModNetwork.sendToServer(new PhoneActionPacket(4, new UUID(0, t.ordinal()))))
                    .bounds(x + bw - 52, yy + 9, 52, 14).build());
            b.active = !e.called() && !e.ordered() && e.minutes() != -2;   // (-2: you don't have their number yet)
        }
        if (list.isEmpty()) addRenderableOnly((g, mx, my, pt) -> g.drawCenteredString(font, "Nobody's busy right now", left() + W / 2, top() + 60, 0x9090A0));
        if (page > 0) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("<"), b -> { page--; init(); }).bounds(x, top() + 180, 20, 16).build());
        if (start + TEAM_PER_PAGE < list.size()) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(">"), b -> { page++; init(); }).bounds(left() + W - 30, top() + 180, 20, 16).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Home"), b -> minecraft.setScreen(new PhoneScreen())).bounds(x + 24, top() + 180, W - 68, 16).build());
    }

    private void renderTeam(GuiGraphics g) {
        int x = left() + 10, y = top() + 28;
        var list = team.entries();
        int start = page * TEAM_PER_PAGE;
        long ms = net.minecraft.Util.getMillis();
        for (int i = start; i < Math.min(list.size(), start + TEAM_PER_PAGE); i++) {
            var e = list.get(i);
            var t = com.xenowarriors.character.CharacterType.byId(e.id());
            int yy = y + (i - start) * 36;
            g.fill(x - 2, yy - 2, x + W - 18, yy + 32, 0x60000000);
            com.xenowarriors.client.journey.JourneyScreen.face(g, t, x, yy, 30,
                    com.xenowarriors.client.bot.OffDutyIcons.face(e.act(), t == com.xenowarriors.character.CharacterType.ULTIMA, ms + t.ordinal() * 1300L));
            g.drawString(font, t.getDisplayName().getString(), x + 33, yy, 0xFF000000 | (t.getColor() & 0xFFFFFF));
            String when = e.minutes() == -2 ? "Get closer to them for their number" : e.ordered() ? "until you call them back" : "done in ~" + e.minutes() + " min (" + e.clock() + ")";
            small(g, e.label(), x + 33, yy + 12, com.xenowarriors.client.bot.OffDutyIcons.color(e.act()), W - 52 - 33 - 22);
            small(g, when, x + 33, yy + 25, e.called() ? 0xFFC080FF : 0xFF9AA0B8, W - 20 - 33);
        }
    }

    /** One line at 0.6 scale, squeezed to fit {@code w}. */
    private void small(GuiGraphics g, String s, int x, int y, int col, int w) {
        float k = Math.min(0.6F, w / (float) Math.max(1, font.width(s)));
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(k, k, 1F);
        g.drawString(font, s, 0, 0, col, false); g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x = left(), y = top();
        int model = model();
        if (model == 0) {
            g.fill(x - 5, y - 5, x + W + 5, y + H + 5, theme().caseColor());   // the phone's case (in who you play's colour): a rim...
            g.fill(x - 4, y - 4, x + W + 4, y + H + 4, 0xFF101014);           // ...and the body
        } else {                                                              // the older phones: a chunky plastic case in the phone's colour
            int pc = 0xFF000000 | com.xenowarriors.item.PhoneItem.color(held()), dk = 0xFF000000 | (pc >> 1 & 0x7F7F7F);
            if (model == 2) { g.fill(x + W - 20, y - 30, x + W - 13, y - 8, dk); g.fill(x + W - 19, y - 32, x + W - 14, y - 29, pc); }   // (its antenna)
            if (model == 1) { g.fill(x - 4, y - 16, x + W + 4, y - 9, dk); g.fill(x + 10, y - 15, x + W - 10, y - 10, pc); }          // (the hinge)
            g.fill(x - 9, y - 9, x + W + 9, y + H + 9, dk);
            g.fill(x - 8, y - 8, x + W + 8, y + H + 8, pc);
            g.fill(x - 2, y - 2, x + W + 2, y + H + 2, 0xFF0A0A0C);
        }
        wallpaper(g, x, y);
        g.fill(x, y, x + W, y + 10, 0x70000000);                           // the status bar: time, signal, battery
        small(g, clock(), x + 5, y + 2, 0xFFFFFFFF, 40);
        for (int i = 0; i < 4; i++) g.fill(x + W - 30 + i * 3, y + 7 - i * 2, x + W - 28 + i * 3, y + 8, 0xFFFFFFFF);
        float bat = battery();                                               // the battery: its level, and the % beside it
        int bl = bat < 0 ? 0 : Math.round(8 * bat / 100F), bc = bat <= 15 ? 0xFFFF5050 : bat <= 40 ? 0xFFFFC040 : 0xFF60E060;
        g.fill(x + W - 16, y + 3, x + W - 6, y + 8, 0xFFFFFFFF); g.fill(x + W - 15, y + 4, x + W - 7, y + 7, 0xFF000000); g.fill(x + W - 15, y + 4, x + W - 15 + bl, y + 7, bc); g.fill(x + W - 6, y + 4, x + W - 5, y + 7, 0xFFFFFFFF);
        if (bat >= 0) { String pc = Math.round(bat) + "%"; small(g, pc, x + W - 33 - (int) (font.width(pc) * 0.6F), y + 2, 0xFFFFFFFF, 30); }
        if (minecraft != null && minecraft.player != null && com.xenowarriors.item.PhoneBattery.lightning(minecraft.player) && bat >= 0 && bat < 100)
            small(g, "\u26A1", x + W - 21, y + 2, 0xFFFFF15A, 6);                  // (charging: a Lightning character)
        var note = com.xenowarriors.network.PhoneSidesPacket.CLIENT;               // (a notification waiting: a dot by the clock)
        boolean dot = !note.current().isEmpty() || note.entries().stream().anyMatch(e -> e.status() == 0);
        if (dot) disc(g, x + 5 + (int) (font.width(clock()) * 0.6F) + 5, y + 5, 2, accent());
        g.fill(x + W / 2 - 14, y - 2, x + W / 2 + 14, y + 2, 0xFF050507);  // notch
        if (!home()) {
            g.drawCenteredString(font, music ? "Music" : kf ? "Kusini's Farm" : garage ? "Garage" : delivery ? "Delivery" : settings ? "Settings" : team != null ? "Teammates" : factions ? "Factions" : requests != null ? "Requests" : sides != null ? "Side Missions" : "Phone", x + W / 2, y + 13, 0xFFFFFF);
            g.fill(x + W / 2 - 20, y + 23, x + W / 2 + 20, y + 24, accent());  // (an accent line under the title)
        } else renderHome(g);
        if (sides != null) renderSides(g);
        if (settings) renderSettings(g);
        if (music) renderMusic(g);
        if (kf) renderKf(g);
        if (garage) renderGarage(g);
        if (delivery) renderDelivery(g);
        if (team != null) renderTeam(g);
        if (factions) renderFactions(g);
        if (requests != null) renderRequests(g);
        if (model == 0) g.fill(x + W / 2 - 18, y + H - 6, x + W / 2 + 18, y + H - 4, accent());   // (the home bar)
        else {                                                                  // (the soft keys)
            int c = model == 1 ? 0xFFC8DCF0 : 0xFF9CC070;
            g.drawString(font, "Select", x + 4, y + H - 10, c, false);
            g.drawString(font, "Back", x + W - 4 - font.width("Back"), y + H - 10, c, false);
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (cracked()) cracks(g, x, y);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    // ---------------------------------------------------------------- Music: the mod's songs, on the phone or a speaker

    static final int SONGS_PER_PAGE = 6;
    /** (client) what the phone is playing (null: nothing). */
    static net.minecraft.client.resources.sounds.SoundInstance playing;
    static String playingId = "";

    /** (KfStatePacket) the Kusini's Farm app's state came: show it if the phone's open. */
    public static void kfUpdated() { if (Minecraft.getInstance().screen instanceof PhoneScreen s) s.refreshApp(); }

    static List<net.minecraft.world.item.RecordItem> songs() {
        List<net.minecraft.world.item.RecordItem> l = new ArrayList<>();
        for (var e : net.minecraftforge.registries.ForgeRegistries.ITEMS.getEntries())
            if (e.getKey().location().getNamespace().equals(com.xenowarriors.XenoWarriors.MOD_ID) && e.getValue() instanceof net.minecraft.world.item.RecordItem r
                    && !com.xenowarriors.item.ModItems.discLocked(r)) l.add(r);
        l.sort(java.util.Comparator.comparing(r -> String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(r))));
        return l;
    }

    static String songName(net.minecraft.world.item.RecordItem r) {
        String d = r.getDisplayName().getString();
        return d.isEmpty() ? new net.minecraft.world.item.ItemStack(r).getHoverName().getString() : d;
    }

    static boolean phonePlaying() { return playing != null && Minecraft.getInstance().getSoundManager().isActive(playing); }

    /** Plays a song on the phone (just you hear it), or stops it (null). */
    public static void playOnPhone(net.minecraft.world.item.RecordItem r) {
        var sm = Minecraft.getInstance().getSoundManager();
        if (playing != null) sm.stop(playing);
        playing = null; playingId = "";
        if (r == null) return;
        Minecraft.getInstance().getMusicManager().stopPlaying();
        playing = new net.minecraft.client.resources.sounds.SimpleSoundInstance(r.getSound().getLocation(), net.minecraft.sounds.SoundSource.RECORDS, 1F, 1F,
                net.minecraft.util.RandomSource.create(), false, 0, net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        sm.play(playing);
        playingId = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(r));
    }

    /** A Bluetooth speaker within reach (the server checks again). */
    private boolean speakerNear() {
        var p = minecraft == null ? null : minecraft.player;
        if (p == null) return false;
        net.minecraft.core.BlockPos at = p.blockPosition();
        int r = com.xenowarriors.music.Speakers.LINK_RANGE;
        for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(at.offset(-r, -4, -r), at.offset(r, 4, r)))
            if (com.xenowarriors.music.Speakers.isSpeaker(p.level().getBlockState(q))) return true;
        return false;
    }

    private boolean speaker;

    private void initMusic() {
        var list = songs();
        speaker = model() == 0 && speakerNear();             // (only a smartphone has Bluetooth - not the flip or brick phone)
        int x = left() + 8, bw = W - 16, y0 = top() + 44;
        int start = page * SONGS_PER_PAGE;
        for (int i = start; i < Math.min(list.size(), start + SONGS_PER_PAGE); i++) {
            var r = list.get(i);
            String id = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(r));
            int y = y0 + (i - start) * 22;
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal((id.equals(playingId) && phonePlaying() ? "\u25A0 " : "\u25B6 ") + songName(r)), b -> {
                if (id.equals(playingId) && phonePlaying()) playOnPhone(null); else playOnPhone(r);
                init();
            }).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Play it on your phone (only you hear it)"))).bounds(x, y, speaker ? bw - 22 : bw, 19).build());
            if (speaker) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("\uD83D\uDD0A"), b -> {
                playOnPhone(null);
                ModNetwork.sendToServer(new com.xenowarriors.network.PhoneAppPacket(com.xenowarriors.network.PhoneAppPacket.SPEAKER, id));
            }).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Play it on the Bluetooth speaker - everyone near hears it"))).bounds(x + bw - 20, y, 20, 19).build());
        }
        int by = top() + H - 30;
        if (page > 0) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("<"), b -> { page--; init(); }).bounds(x, by, 18, 16).build());
        if (start + SONGS_PER_PAGE < list.size()) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(">"), b -> { page++; init(); }).bounds(x + bw - 18, by, 18, 16).build());
        if (speaker) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Stop speaker"), b -> ModNetwork.sendToServer(new com.xenowarriors.network.PhoneAppPacket(com.xenowarriors.network.PhoneAppPacket.SPEAKER, "")))
                .bounds(x + 22, by, bw - 44, 16).build());
    }

    private void renderMusic(GuiGraphics g) {
        String now = phonePlaying() ? "Now playing" : "Pick a song";
        small(g, now, left() + 8, top() + 28, 0xFFC0C8D8, W - 16);
        if (phonePlaying()) for (var r : songs()) if (String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(r)).equals(playingId)) small(g, songName(r), left() + 8, top() + 35, accent(), W - 16);
        if (!speaker) small(g, "No Bluetooth speaker nearby", left() + 8, top() + H - 42, 0xFF8890A0, W - 16);
    }

    // ---------------------------------------------------------------- Garage: your own vehicles

    private static net.minecraft.nbt.CompoundTag garageCar(net.minecraft.nbt.CompoundTag st, int slot) {
        for (var t : st.getList("cars", 10)) if (((net.minecraft.nbt.CompoundTag) t).getInt("slot") == slot) return (net.minecraft.nbt.CompoundTag) t;
        return null;
    }

    private void garageSend(int action, String arg) { ModNetwork.sendToServer(new com.xenowarriors.network.PhoneAppPacket(action, arg)); }

    private void initGarage() {
        var st = com.xenowarriors.network.PhoneDataPacket.client("garage");
        int x = left() + 8, bw = W - 16;
        if (garageShop) {
            int y = top() + 45, step = Math.min(20, (H - 30 - 45) / Math.max(1, st.getList("shop", 10).size()));
            for (var t : st.getList("shop", 10)) {
                var o = (net.minecraft.nbt.CompoundTag) t;
                String id = o.getString("id");
                Button b = com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(o.getString("title") + " - " + com.xenowarriors.economy.Money.fmt(o.getLong("price"))), bb -> { garageSend(com.xenowarriors.network.PhoneAppPacket.GARAGE_BUY, id); garageShop = false; })
                        .bounds(x, y, bw, Math.min(17, step - 1)).build();
                b.active = st.getList("cars", 10).size() < st.getInt("max") && (st.getLong("money") >= o.getLong("price") || creative());
                addRenderableWidget(b);
                y += step;
            }
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Back to your garage"), b -> { garageShop = false; init(); }).bounds(x, top() + H - 30, bw, 16).build());
            return;
        }
        var car = garageSel < 0 ? null : garageCar(st, garageSel);
        if (car == null) {
            garageSel = -1;
            int y = top() + 45;                                                   // (under the "Your vehicles" line)
            for (var t : st.getList("cars", 10)) {
                var o = (net.minecraft.nbt.CompoundTag) t;
                int slot = o.getInt("slot");
                String state = o.getInt("fix") > 0 ? "  (repairs " + o.getInt("fix") + "s)" : o.getBoolean("out") ? "  (out)" : "";
                addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(o.getString("title") + state), b -> { garageSel = slot; init(); }).bounds(x, y, bw, 17).build());
                y += 20;
            }
            Button buy = com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Buy a vehicle"), b -> { garageShop = true; init(); }).bounds(x, top() + H - 30, bw, 16).build();
            buy.active = st.getList("cars", 10).size() < st.getInt("max");
            addRenderableWidget(buy);
            return;
        }
        int slot = garageSel, y = top() + 96, hw = bw / 2 - 2;
        String[][] ups = {{"engine", "Engine"}, {"armor", "Armor"}, {"nitro", "Nitro"}, {"paint", "Paint"}, {"decal", "Decals"}, {"guns", "Weapons"}};
        for (int i = 0; i < ups.length; i++) {
            long price = car.getLong("p_" + ups[i][0]);
            String what = ups[i][0];
            String tail = price >= 0 ? " " + com.xenowarriors.economy.Money.fmt(price) : what.equals("nitro") && !car.getBoolean("nitro") ? " -" : " \u2714";   // (maxed / fitted: a tick; not for this one: a dash)
            Button b = com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(ups[i][1] + tail),
                    bb -> garageSend(com.xenowarriors.network.PhoneAppPacket.GARAGE_UPGRADE, slot + "|" + what)).bounds(x + (i % 2) * (hw + 4), y + (i / 2) * 19, hw, 17).build();
            b.active = price >= 0 && (st.getLong("money") >= price || creative());
            b.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(switch (what) {
                case "engine" -> "Faster, quicker off the mark (up to level 3)";
                case "armor" -> "More health, takes less damage (up to level 3)";
                case "nitro" -> "Hold the Sprint key while driving to boost (not for helicopters)";
                case "paint" -> "A new colour";
                case "decal" -> "Racing stripes, flames, stars - or none";
                default -> "Blasters (attack fires them while you drive), then a Rocket Pod (use fires it)";
            })));
            addRenderableWidget(b);
        }
        int by = top() + H - 30;
        Button call = com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Call it"), b -> garageSend(com.xenowarriors.network.PhoneAppPacket.GARAGE_SUMMON, String.valueOf(slot))).bounds(x, by, bw / 3 - 2, 16).build();
        call.active = car.getInt("fix") <= 0;
        call.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Bring it to where you are")));
        addRenderableWidget(call);
        Button park = com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Park"), b -> garageSend(com.xenowarriors.network.PhoneAppPacket.GARAGE_PARK, String.valueOf(slot))).bounds(x + bw / 3 + 1, by, bw / 3 - 2, 16).build();
        park.active = car.getBoolean("out");
        park.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Send it back to your garage")));
        addRenderableWidget(park);
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("All"), b -> { garageSel = -1; init(); }).bounds(x + 2 * bw / 3 + 2, by, bw / 3 - 2, 16).build());
    }

    private boolean creative() { return minecraft != null && minecraft.player != null && minecraft.player.isCreative(); }

    private void renderGarage(GuiGraphics g) {
        var st = com.xenowarriors.network.PhoneDataPacket.client("garage");
        int x = left() + 8, w = W - 16, y = top() + 28;
        small(g, "Money: " + com.xenowarriors.economy.Money.fmt(st.getLong("money")), x, y, 0xFFFFE080, w);
        if (garageShop) { small(g, "Buy a vehicle (Money):", x, y + 2 + 7, 0xFFC0C8D8, w); return; }
        var car = garageSel < 0 ? null : garageCar(st, garageSel);
        if (car == null) {
            int n = st.getList("cars", 10).size();
            small(g, n == 0 ? "No vehicles yet - buy one below" : "Your vehicles (" + n + "/" + st.getInt("max") + ")", x, y + 9, 0xFFC0C8D8, w);
            return;
        }
        y += 9;
        small(g, car.getString("title") + " - " + car.getString("paint"), x, y, 0xFFFFFFFF, w); y += 8;
        small(g, "Engine " + car.getInt("eng") + "/3   Armor " + car.getInt("arm") + "/3", x, y, 0xFFC0C8D8, w); y += 8;
        small(g, "Nitro: " + (car.getBoolean("nitro") ? "yes (Sprint key)" : "no"), x, y, 0xFFC0C8D8, w); y += 8;
        small(g, "Decals: " + com.xenowarriors.vehicle.Garage.DECALS[Math.max(0, Math.min(3, car.getInt("decal")))], x, y, 0xFFC0C8D8, w); y += 8;
        small(g, "Weapons: " + com.xenowarriors.vehicle.Garage.GUNS[Math.max(0, Math.min(2, car.getInt("guns")))], x, y, 0xFFC0C8D8, w); y += 8;
        String state = car.getInt("fix") > 0 ? "Being repaired: " + car.getInt("fix") + "s" : car.getBoolean("out") ? "Out (call it to bring it here)" : "In the garage";
        small(g, state, x, y, car.getInt("fix") > 0 ? 0xFFFF9050 : 0xFF88DDFF, w);
    }

    // ---------------------------------------------------------------- Delivery: orders to your Home Chest

    static final int DELIVERY_PER_PAGE = 7;

    private void initDelivery() {
        var st = com.xenowarriors.network.PhoneDataPacket.client("delivery");
        var items = st.getList("items", 10);
        int x = left() + 8, bw = W - 16, y = top() + 46;
        int pages = Math.max(1, (items.size() + DELIVERY_PER_PAGE - 1) / DELIVERY_PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = page * DELIVERY_PER_PAGE; i < Math.min(items.size(), (page + 1) * DELIVERY_PER_PAGE); i++) {
            var o = items.getCompound(i);
            int idx = i;
            Button b = com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(o.getInt("n") + " " + o.getString("name") + " - " + com.xenowarriors.economy.Money.fmt(o.getLong("price"))),
                    bb -> ModNetwork.sendToServer(new com.xenowarriors.network.PhoneAppPacket(com.xenowarriors.network.PhoneAppPacket.DELIVERY_ORDER, String.valueOf(idx)))).bounds(x, y, bw, 15).build();
            b.active = st.getBoolean("chest") && st.getInt("pending") < st.getInt("maxPending") && (st.getLong("money") >= o.getLong("price") || creative());
            addRenderableWidget(b);
            y += 17;
        }
        if (page > 0) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("<"), b -> { page--; init(); }).bounds(x, top() + H - 28, 20, 14).build());
        if (page < pages - 1) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(">"), b -> { page++; init(); }).bounds(left() + W - 28, top() + H - 28, 20, 14).build());
    }

    private void renderDelivery(GuiGraphics g) {
        var st = com.xenowarriors.network.PhoneDataPacket.client("delivery");
        int x = left() + 8, w = W - 16, y = top() + 28;
        small(g, "Money: " + com.xenowarriors.economy.Money.fmt(st.getLong("money")), x, y, 0xFFFFE080, w);
        String line = !st.getBoolean("chest") ? "You need a Home Chest for deliveries" : st.getInt("pending") > 0
                ? st.getInt("pending") + " on the way - next in " + st.getInt("next") + "s" : "Delivered to your Home Chest";
        small(g, line, x, y + 9, st.getBoolean("chest") ? 0xFF88DDFF : 0xFFFF7070, w);
    }

    // ---------------------------------------------------------------- KF: Kusini's Farm (Fox Girl's deliveries)

    private void initKf() {
        var st = com.xenowarriors.network.KfStatePacket.CLIENT;
        int x = left() + 8, bw = W - 16, by = top() + H - 54;
        if (st.contains("offer")) {
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Take it"), b -> ModNetwork.sendToServer(new com.xenowarriors.network.PhoneAppPacket(com.xenowarriors.network.PhoneAppPacket.KF_ACCEPT, "")))
                    .bounds(x, by, bw / 2 - 2, 18).build());
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Pass"), b -> ModNetwork.sendToServer(new com.xenowarriors.network.PhoneAppPacket(com.xenowarriors.network.PhoneAppPacket.KF_DECLINE, "")))
                    .bounds(x + bw / 2 + 2, by, bw / 2 - 2, 18).build());
        } else if (st.contains("job")) {
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("Hand it off"), b -> ModNetwork.sendToServer(new com.xenowarriors.network.PhoneAppPacket(com.xenowarriors.network.PhoneAppPacket.KF_DECLINE, "")))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Fox Girl gives it to someone else - or takes it out of your pay if there's nobody")))
                    .bounds(x, by, bw, 18).build());
        } else {
            Button ask = com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(st.getInt("wait") > 0 ? "Ask again in " + (st.getInt("wait") / 60 + 1) + "m" : "Any deliveries?"),
                    b -> ModNetwork.sendToServer(new com.xenowarriors.network.PhoneAppPacket(com.xenowarriors.network.PhoneAppPacket.KF_ASK, ""))).bounds(x, by, bw, 18).build();
            ask.active = st.getInt("wait") <= 0;
            addRenderableWidget(ask);
        }
    }

    private void renderKf(GuiGraphics g) {
        var st = com.xenowarriors.network.KfStatePacket.CLIENT;
        int x = left() + 8, w = W - 16, y = top() + 30;
        g.fill(x, y, x + w, y + 22, 0xC0E8801A);
        small(g, "Fox Girl  \u2022  bond " + st.getInt("bond"), x + 4, y + 4, 0xFF2A1000, w - 8);
        small(g, "Kusini's Farm deliveries", x + 4, y + 13, 0xFF4A2A10, w - 8);
        y += 30;
        if (st.contains("offer")) {
            var o = st.getCompound("offer");
            small(g, "She's asking:", x, y, 0xFFFFE080, w); y += 10;
            small(g, o.getString("what"), x, y, 0xFFFFFFFF, w); y += 10;
            small(g, "for " + o.getString("for"), x, y, 0xFFC0C8D8, w);
        } else if (st.contains("job")) {
            var j = st.getCompound("job");
            small(g, "Delivering: " + j.getString("what"), x, y, 0xFFFFFFFF, w); y += 10;
            small(g, "To: " + j.getString("for"), x, y, 0xFFFFE080, w); y += 10;
            small(g, j.getInt("dist") + " blocks " + j.getString("dir"), x, y, 0xFF88DDFF, w); y += 10;
            small(g, "Time left: " + j.getInt("left") / 60 + ":" + String.format("%02d", j.getInt("left") % 60), x, y, j.getInt("left") < 60 ? 0xFFFF7070 : 0xFFC0C8D8, w); y += 12;
            small(g, "Right-click them with the crate in your bag", x, y, 0xFF8890A0, w);
        } else small(g, "No delivery on right now.", x, y, 0xFFC0C8D8, w);
    }

    // ---------------------------------------------------------------- the look: wallpaper and the clock

    private void wallpaper(GuiGraphics g, int x, int y) {
        int m = model();
        if (m == 1) {                                                             // a flip phone: a small colour LCD
            g.fillGradient(x, y, x + W, y + H, 0xFF24486E, 0xFF0C1A2C);
            for (int yy = y; yy < y + H; yy += 2) g.fill(x, yy, x + W, yy + 1, 0x14000000);
            return;
        }
        if (m == 2) {                                                             // a brick phone: green monochrome
            g.fill(x, y, x + W, y + H, 0xFF1A2812);
            for (int yy = y; yy < y + H; yy += 3) g.fill(x, yy, x + W, yy + 1, 0x22000000);
            for (int xx = x; xx < x + W; xx += 3) g.fill(xx, y, xx + 1, y + H, 0x10000000);
            return;
        }
        int w = Math.floorMod(setting(com.xenowarriors.item.PhoneSettings.WALLPAPER), com.xenowarriors.item.PhoneSettings.WALLPAPERS.length);
        int[] c = com.xenowarriors.item.PhoneSettings.WALL_COLORS[w];
        if (w == com.xenowarriors.item.PhoneSettings.THEME_WALL) { themeWall(g, x, y); return; }
        g.fillGradient(x, y, x + W, y + H, c[0], c[1]);
        if (w == 5) {                                                          // Galaxy: stars
            java.util.Random r = new java.util.Random(42);
            long t = net.minecraft.Util.getMillis() / 400;
            for (int i = 0; i < 40; i++) { int sx = x + r.nextInt(W), sy = y + r.nextInt(H); g.fill(sx, sy, sx + 1, sy + 1, (i + t) % 7 == 0 ? 0xFFFFFFC0 : 0x90FFFFFF); }
        }
        if (w == 8 && minecraft != null && minecraft.player != null) {          // your character's portrait, big and faded
            var id = ClientCharacterData.getLocal().getId();
            var rl = com.xenowarriors.XenoWarriors.id("textures/gui/hud/portrait_" + id + "_normal.png");
            if (minecraft.getResourceManager().getResource(rl).isPresent()) {
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                g.setColor(1F, 1F, 1F, 0.45F);
                g.blit(rl, x + 5, y + 40, 0, 0, W - 10, W - 10, W - 10, W - 10);
                g.setColor(1F, 1F, 1F, 1F);
            }
        }
        g.fill(x, y, x + W, y + H, 0x40000000);                                // (kept dark enough to read over)
    }

    /** Who you play: their colours, a moving pattern that fits them, their face and their group's logo, faint. */
    private void themeWall(GuiGraphics g, int x, int y) {
        var th = theme();
        g.fillGradient(x, y, x + W, y + H, th.top(), th.bottom());
        g.enableScissor(x, y, x + W, y + H);
        long ms = net.minecraft.Util.getMillis();
        float t = (ms % 1_000_000L) / 1000F;
        int ink = th.ink() & 0xFFFFFF;
        java.util.Random r = new java.util.Random(7 + th.pattern());
        switch (th.pattern()) {
            case com.xenowarriors.item.PhoneThemes.EMBERS -> {                    // sparks rising
                for (int i = 0; i < 28; i++) { float sp = 8 + r.nextInt(14); int sx = x + r.nextInt(W); int sy = y + H - (int) ((t * sp + r.nextInt(H)) % H);
                    int a = 0x30 + r.nextInt(0x60); g.fill(sx, sy, sx + 1 + (i % 3 == 0 ? 1 : 0), sy + 2, a << 24 | (i % 2 == 0 ? 0xFF8A30 : ink)); }
            }
            case com.xenowarriors.item.PhoneThemes.LIGHTNING -> {                 // a bolt now and then
                int flash = (int) (t * 1.3F) % 5;
                if (flash == 0) { int bx = x + 20 + r.nextInt(W - 40) + (int) (t * 3) % 30; int by = y + 10;
                    for (int k = 0; k < 9; k++) { int nx = bx + ((k * 37 + (int) t) % 13) - 6; g.fill(Math.min(bx, nx), by, Math.max(bx, nx) + 2, by + 12, 0x70000000 | ink); bx = nx; by += 12; } }
                for (int i = 0; i < 20; i++) { int sx = x + r.nextInt(W), sy = y + r.nextInt(H); g.fill(sx, sy, sx + 1, sy + 1, 0x50000000 | ink); }
            }
            case com.xenowarriors.item.PhoneThemes.CIRCUIT -> {                   // circuit lines, a pulse running along them
                for (int i = 0; i < 9; i++) { int ly = y + 12 + i * 23 + r.nextInt(8), lx = x + r.nextInt(W / 2), len = 30 + r.nextInt(60);
                    g.fill(lx, ly, Math.min(x + W, lx + len), ly + 1, 0x38000000 | ink); g.fill(lx + len - 1, ly, lx + len, ly + 14, 0x38000000 | ink);
                    int px = lx + (int) ((t * 40 + i * 17) % len); g.fill(px, ly - 1, px + 3, ly + 2, 0x90000000 | ink); }
            }
            case com.xenowarriors.item.PhoneThemes.WAVES -> {
                for (int i = 0; i < 6; i++) { int wy = y + 30 + i * 32; for (int k = 0; k < W; k += 2) { int dy = (int) (Math.sin((k + t * 25 + i * 20) * 0.08) * 3);
                    g.fill(x + k, wy + dy, x + k + 2, wy + dy + 1, 0x40000000 | ink); } }
            }
            case com.xenowarriors.item.PhoneThemes.PETALS, com.xenowarriors.item.PhoneThemes.LEAVES, com.xenowarriors.item.PhoneThemes.FEATHERS, com.xenowarriors.item.PhoneThemes.SNOW -> {
                int col = th.pattern() == com.xenowarriors.item.PhoneThemes.PETALS ? 0xFFB0D0 : th.pattern() == com.xenowarriors.item.PhoneThemes.LEAVES ? 0x9AD86A
                        : th.pattern() == com.xenowarriors.item.PhoneThemes.SNOW ? 0xFFFFFF : 0xF0F0FF;
                for (int i = 0; i < 18; i++) { float sp = 6 + r.nextInt(10); int sx = x + (int) ((r.nextInt(W) + Math.sin(t + i) * 8 + W) % W); int sy = y + (int) ((t * sp + r.nextInt(H)) % H);
                    int a = 0x50 + r.nextInt(0x50); g.fill(sx, sy, sx + 3, sy + 2, a << 24 | col); g.fill(sx + 1, sy + 2, sx + 2, sy + 3, a << 24 | col); }
            }
            case com.xenowarriors.item.PhoneThemes.NOTES -> {                     // music notes drifting up
                for (int i = 0; i < 10; i++) { float sp = 6 + r.nextInt(8); int sx = x + r.nextInt(W - 8); int sy = y + H - (int) ((t * sp + r.nextInt(H)) % H);
                    g.drawString(font, i % 2 == 0 ? "♪" : "♫", sx, sy, (0x50 + r.nextInt(0x50)) << 24 | ink, false); }
            }
            case com.xenowarriors.item.PhoneThemes.SMOKE -> {                     // dark wisps
                for (int i = 0; i < 7; i++) { int cx = x + (int) ((r.nextInt(W) + t * (4 + i)) % W), cy = y + 20 + r.nextInt(H - 40);
                    for (int k = 0; k < 4; k++) disc(g, cx + k * 5, cy + (int) (Math.sin(t + k + i) * 3), 7 - k, 0x16000000 | ink); }
            }
            case com.xenowarriors.item.PhoneThemes.MAGIC -> {                     // twinkling runes
                for (int i = 0; i < 16; i++) { int sx = x + r.nextInt(W - 6), sy = y + r.nextInt(H - 8); float tw = (float) (0.5 + 0.5 * Math.sin(t * 2 + i));
                    g.drawString(font, "✦", sx, sy, ((int) (0x20 + 0x70 * tw)) << 24 | ink, false); }
            }
            default -> {                                                          // stars
                for (int i = 0; i < 40; i++) { int sx = x + r.nextInt(W), sy = y + r.nextInt(H); float tw = (float) (0.5 + 0.5 * Math.sin(t * 1.5 + i));
                    g.fill(sx, sy, sx + 1, sy + 1, ((int) (0x30 + 0x90 * tw)) << 24 | (i % 5 == 0 ? ink : 0xFFFFFF)); }
            }
        }
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        var id = ClientCharacterData.getLocal().getId();                          // their face, faint
        var face = com.xenowarriors.XenoWarriors.id("textures/gui/hud/portrait_" + id + "_normal.png");
        if (minecraft != null && minecraft.getResourceManager().getResource(face).isPresent()) {
            g.setColor(1F, 1F, 1F, 0.28F);
            g.blit(face, x + W - 92, y + 96, 0, 0, 88, 88, 88, 88);
            g.setColor(1F, 1F, 1F, 1F);
        }
        if (!th.logo().isEmpty()) {                                               // their group's logo
            var logo = com.xenowarriors.XenoWarriors.id("textures/gui/" + th.logo() + ".png");
            g.setColor(1F, 1F, 1F, 0.22F);
            g.blit(logo, x + 4, y + H - 46, 0, 0, 72, 36, 72, 36);
            g.setColor(1F, 1F, 1F, 1F);
        }
        g.disableScissor();
        g.fill(x, y, x + W, y + H, 0x30000000);                                   // (kept dark enough to read over)
    }

    /** A cracked screen (Fox Girl's old phone): the cracks, and now and then a flicker. */
    private void cracks(GuiGraphics g, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        java.util.Random r = new java.util.Random(1234);
        int cx = x + W - 34, cy = y + 52;                                         // (where it was dropped on)
        for (int k = 0; k < 9; k++) {
            double a = r.nextDouble() * Math.PI * 2;
            int px = cx, py = cy, len = 25 + r.nextInt(70);
            for (int s = 0; s < len; s += 3) {
                a += (r.nextDouble() - 0.5) * 0.6;
                int nx = px + (int) Math.round(Math.cos(a) * 3), ny = py + (int) Math.round(Math.sin(a) * 3);
                if (nx < x || nx >= x + W || ny < y || ny >= y + H) break;
                g.fill(Math.min(px, nx), Math.min(py, ny), Math.max(px, nx) + 1, Math.max(py, ny) + 1, 0xB0E8F0F8);
                px = nx; py = ny;
            }
        }
        disc(g, cx, cy, 3, 0x90FFFFFF);
        long t = net.minecraft.Util.getMillis() / 90;
        if (t % 37 < 2) { int gy = y + (int) ((t * 53) % H); g.fill(x, gy, x + W, gy + 3, 0x60FFFFFF); }   // (a flicker)
        g.pose().popPose();
    }

    /** The game's time of day, as the phone shows it. */
    private String clock() {
        if (minecraft == null || minecraft.level == null) return "";
        long d = minecraft.level.getDayTime() % 24000;
        int h = (int) ((d / 1000 + 6) % 24), m = (int) (d % 1000 * 60 / 1000);
        if (setting(com.xenowarriors.item.PhoneSettings.CLOCK) == 1) return String.format(java.util.Locale.ROOT, "%02d:%02d", h, m);
        return String.format(java.util.Locale.ROOT, "%d:%02d %s", h % 12 == 0 ? 12 : h % 12, m, h < 12 ? "AM" : "PM");
    }

    // ---------------------------------------------------------------- Settings

    private static final String[] SETTING_NAMES = {"Wallpaper", "Ringtone", "Ring volume", "Request alerts", "Clock", "Accent colour"};

    private static String[] options(int key) {
        return switch (key) {
            case com.xenowarriors.item.PhoneSettings.WALLPAPER -> com.xenowarriors.item.PhoneSettings.WALLPAPERS;
            case com.xenowarriors.item.PhoneSettings.RINGTONE -> java.util.Arrays.stream(com.xenowarriors.item.PhoneSettings.TONES).map(com.xenowarriors.item.PhoneSettings.Tone::name).toArray(String[]::new);
            case com.xenowarriors.item.PhoneSettings.VOLUME -> com.xenowarriors.item.PhoneSettings.VOLUMES;
            case com.xenowarriors.item.PhoneSettings.ALERTS -> com.xenowarriors.item.PhoneSettings.ONOFF;
            case com.xenowarriors.item.PhoneSettings.CLOCK -> com.xenowarriors.item.PhoneSettings.CLOCKS;
            default -> com.xenowarriors.item.PhoneSettings.ACCENTS;
        };
    }

    /** (Tests too) steps a setting to its next / previous choice. */
    public static void change(int key, int by) {
        int n = com.xenowarriors.item.PhoneSettings.choices(key), v = Math.floorMod(setting(key) + by, n);
        com.xenowarriors.item.PhoneSettings.CLIENT[key] = v;
        ModNetwork.sendToServer(new com.xenowarriors.network.PhoneSettingsPacket(key, new int[]{v}));
    }

    private void initSettings() {
        int x = left() + 10, bw = W - 20;
        for (int k = 0; k < com.xenowarriors.item.PhoneSettings.COUNT; k++) {
            final int key = k;
            int yy = top() + 30 + k * 26;
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("<"), b -> { change(key, -1); if (key == com.xenowarriors.item.PhoneSettings.RINGTONE) preview = 0; }).bounds(x, yy + 10, 14, 13).build());
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal(">"), b -> { change(key, 1); if (key == com.xenowarriors.item.PhoneSettings.RINGTONE) preview = 0; }).bounds(x + bw - 14, yy + 10, 14, 13).build());
            if (key == com.xenowarriors.item.PhoneSettings.RINGTONE) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(PhoneScreen::accent, Component.literal("▶"), b -> preview = 0)
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Play it"))).bounds(x + bw - 30, yy + 10, 14, 13).build());
        }
    }

    private void renderSettings(GuiGraphics g) {
        int x = left() + 10, bw = W - 20;
        for (int k = 0; k < com.xenowarriors.item.PhoneSettings.COUNT; k++) {
            int yy = top() + 30 + k * 26;
            g.fill(x - 2, yy - 1, x + bw + 2, yy + 24, 0x50000000);
            small(g, SETTING_NAMES[k], x + 1, yy + 2, 0xFFB0B8C8, bw);
            String[] o = options(k);
            String v = o[Math.floorMod(setting(k), o.length)];
            int col = k == com.xenowarriors.item.PhoneSettings.ACCENT ? accent() : 0xFFFFFFFF;
            int cx = x + (k == com.xenowarriors.item.PhoneSettings.RINGTONE ? (bw - 16) / 2 : bw / 2);
            g.drawCenteredString(font, v, cx, yy + 13, col);
        }
        small(g, "Your ringtone is what people near you hear", x, top() + 30 + 6 * 26 + 2, 0xFF8890A0, bw);
    }

    private void tickPreview() {
        if (preview < 0 || minecraft == null || minecraft.player == null) return;
        var tone = com.xenowarriors.item.PhoneSettings.tone(setting(com.xenowarriors.item.PhoneSettings.RINGTONE), ClientCharacterData.getLocal());
        float vol = com.xenowarriors.item.PhoneSettings.VOLUME_MULT[Math.floorMod(setting(com.xenowarriors.item.PhoneSettings.VOLUME), 4)];
        if (preview % tone.speed() == 0) {
            int n = preview / tone.speed();
            if (n >= tone.notes().length) { preview = -1; return; }
            if (tone.notes()[n] > 0 && vol > 0) minecraft.player.playSound(tone.sound(), 0.8F * vol, tone.notes()[n]);
        }
        preview++;
    }
}
