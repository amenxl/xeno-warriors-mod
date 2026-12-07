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
    private boolean home() { return team == null && !factions && requests == null && !settings && !contacts && sides == null; }

    /** (Tests too) opens the Settings app. */
    public static void openSettings() { PhoneScreen s = new PhoneScreen(); s.settings = true; Minecraft.getInstance().setScreen(s); }

    static int setting(int key) { return com.xenowarriors.item.PhoneSettings.CLIENT[key]; }
    static int accent() { return com.xenowarriors.item.PhoneSettings.ACCENT_COLORS[Math.floorMod(setting(com.xenowarriors.item.PhoneSettings.ACCENT), com.xenowarriors.item.PhoneSettings.ACCENT_COLORS.length)]; }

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
            addRenderableWidget(Button.builder(Component.literal("<"), b -> minecraft.setScreen(new PhoneScreen()))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Back"))).bounds(left() + 4, top() + 10, 14, 13).build());
        if (settings) { initSettings(); return; }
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
            addRenderableWidget(Button.builder(Component.literal("📞 " + info.getProfile().getName()), b -> {
                ModNetwork.sendToServer(new PhoneActionPacket(0, id));
                onClose();
            }).bounds(x, y, W - 24, 18).build());
            y += 21;
        }
        if (people.isEmpty()) addRenderableOnly((g, mx, my, pt) -> g.drawCenteredString(font, "Nobody else online", left() + W / 2, top() + 60, 0x9090A0));
        if (page > 0) addRenderableWidget(Button.builder(Component.literal("<"), b -> { page--; init(); }).bounds(x, top() + 180, 20, 16).build());
        if (start + perPage < people.size()) addRenderableWidget(Button.builder(Component.literal(">"), b -> { page++; init(); }).bounds(left() + W - 32, top() + 180, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Pretend call"), b -> {
            ModNetwork.sendToServer(new PhoneActionPacket(2, new UUID(0, 0)));
            onClose();
        }).bounds(x + 24, top() + 180, W - 72, 16).build());
    }

    // ---------------------------------------------------------------- the home screen: app bubbles, a notification on top

    /** An app on the home screen: its label, its round bubble's colour, its icon (a character drawn big), and what it opens. */
    private record App(String label, int color, String icon, String tip, Runnable open) {}

    private List<App> apps() {
        return List.of(
                new App("Phone", 0xFF2FB463, "\u260E", "Call someone online (or a pretend call)", PhoneScreen::openContacts),
                new App("Team", 0xFF2E7FD8, "\u263B", "Call a busy teammate and ask them to join you when they're done",
                        () -> ModNetwork.sendToServer(new PhoneActionPacket(3, new UUID(0, 0)))),
                new App("Factions", 0xFFD8443A, "\u2691", "Call a faction you're Friendly with for backup", PhoneScreen::openFactions),
                new App("Requests", 0xFFF0912E, "\u2709", "What your bots are asking you for - bring it and give it to them for bond", PhoneScreen::openRequests),
                new App("Side Missions", 0xFF8A4AD8, "\u2694", "Every side mission, how many you've done - and start one from here", PhoneScreen::openSides),
                new App("Settings", 0xFF6A7080, "\u2699", "Wallpaper, ringtone, alerts, clock, colour", PhoneScreen::openSettings));
    }

    /** Where app i's bubble sits (its middle): three across, two rows, under the notification. */
    private int appX(int i) { return left() + W / 6 + (i % 3) * (W / 3); }
    private int appY(int i) { return top() + 74 + (i / 3) * 52; }
    static final int BUBBLE = 15;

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
            disc(g, cx, cy, BUBBLE, hot ? lighter(app.color()) : app.color());
            disc(g, cx - 4, cy - 5, 5, 0x30FFFFFF);                                  // (a shine)
            g.pose().pushPose(); g.pose().translate(cx, cy - 6, 0); g.pose().scale(1.6F, 1.6F, 1F);
            g.drawCenteredString(font, app.icon(), 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
            float k = Math.min(0.7F, (W / 3F - 4) / Math.max(1, font.width(app.label())));
            g.pose().pushPose(); g.pose().translate(cx, cy + BUBBLE + 3, 0); g.pose().scale(k, k, 1F);
            g.drawCenteredString(font, app.label(), 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
        }
        @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput n) { defaultButtonNarrationText(n); }
    }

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
        for (int i = 0; i < list.size(); i++) addRenderableWidget(new Bubble(list.get(i), appX(i), appY(i)));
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
            String label = e.status() == 0 ? (fac ? "Take" : "Go") : e.status() == 1 ? Math.max(1, e.waitTicks() / 1200 + 1) + "m" : e.status() == 3 ? "On" : "?";
            Button b = addRenderableWidget(Button.builder(Component.literal(label), btn -> {
                ModNetwork.sendToServer(new PhoneActionPacket(7, new UUID(0, idx)));
                onClose();
            }).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(fac && e.status() == 0 ? "Take the job - beat them out in the world (not on missions); the standing comes when it's done"
                    : fac && e.status() == 3 ? "On it: " + e.what() : e.status() == 0 ? "Start it now - you (and whoever's with you at a hub) go to its arena"
                    : e.status() == 1 ? "They'll have something for you in about " + Math.max(1, e.waitTicks() / 1200 + 1) + " min" : "Meet them in the story first")))
                    .bounds(x + bw - 22, yy + 4, 22, 14).build());
            b.active = e.status() == 0 && (fac || sides.current().isEmpty());
        }
        if (page > 0) addRenderableWidget(Button.builder(Component.literal("<"), b -> { page--; init(); }).bounds(x, top() + 180, 20, 16).build());
        if (start + SIDE_PER_PAGE < list.size()) addRenderableWidget(Button.builder(Component.literal(">"), b -> { page++; init(); }).bounds(left() + W - 28, top() + 180, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Home"), b -> minecraft.setScreen(new PhoneScreen())).bounds(x + 24, top() + 180, W - 64, 16).build());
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
            Button b = addRenderableWidget(Button.builder(Component.literal("📞 Backup"), btn -> {
                ModNetwork.sendToServer(new PhoneActionPacket(5, new UUID(0, f.ordinal())));
                onClose();
            }).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("About 10 of their people come and fight with you (Friendly or better; every 10 minutes)")))
                    .bounds(x + bw - 56, yy + 16, 56, 14).build());
            int[] v = com.xenowarriors.network.RepPacket.CLIENT;
            b.active = v.length > i && com.xenowarriors.faction.Reputation.Tier.of(v[i]).atLeast(com.xenowarriors.faction.Reputation.Tier.FRIENDLY);
        }
        addRenderableWidget(Button.builder(Component.literal("Home"), b -> minecraft.setScreen(new PhoneScreen())).bounds(x + 24, top() + 180, W - 68, 16).build());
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
                Button ask = addRenderableWidget(Button.builder(Component.literal("Ask"), btn -> ModNetwork.sendToServer(new com.xenowarriors.network.RequestActionPacket(1, e.key())))
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Hands over " + e.n() + " of your rounds; they come back as Sky Rounds in " + com.xenowarriors.bot.SkyRoundOrders.MINUTES + " minutes")))
                        .bounds(x + bw - 30, yy + 2, 30, 13).build());
                ask.active = !e.item().isEmpty() && e.have() >= e.n();
                continue;
            }
            if (e.key().startsWith("zane:")) {                                    // Zane's crystal work: pick the element, ask
                boolean pick = !e.key().equals(com.xenowarriors.bot.ZaneCrystals.REMOVE);
                Button ask = addRenderableWidget(Button.builder(Component.literal("Ask"), btn -> ModNetwork.sendToServer(new com.xenowarriors.network.RequestActionPacket(1,
                                pick ? e.key() + ":" + com.xenowarriors.bot.ZaneCrystals.CHOICES[zanePick].id() : e.key())))
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Gives Zane the materials and he does it")))
                        .bounds(x + bw - 30, yy + 2, 30, 13).build());
                ask.active = e.have() > 0;
                if (pick) {
                    addRenderableWidget(Button.builder(Component.literal("<"), btn -> { zanePick = (zanePick + com.xenowarriors.bot.ZaneCrystals.CHOICES.length - 1) % com.xenowarriors.bot.ZaneCrystals.CHOICES.length; })
                            .bounds(x + bw - 74, yy + 19, 11, 11).build());
                    addRenderableWidget(Button.builder(Component.literal(">"), btn -> { zanePick = (zanePick + 1) % com.xenowarriors.bot.ZaneCrystals.CHOICES.length; })
                            .bounds(x + bw - 11, yy + 19, 11, 11).build());
                }
                continue;
            }
            Button give = addRenderableWidget(Button.builder(Component.literal("Give"), btn ->
                    ModNetwork.sendToServer(new com.xenowarriors.network.RequestActionPacket(1, e.key())))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Takes " + e.n() + " from your inventory and gives them to " + e.name())))
                    .bounds(x + bw - 46, yy + 2, 34, 13).build());
            give.active = e.have() >= e.n();
            addRenderableWidget(Button.builder(Component.literal("✕"), btn ->
                    ModNetwork.sendToServer(new com.xenowarriors.network.RequestActionPacket(2, e.key())))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Say no - they'll ask for something else in a few minutes")))
                    .bounds(x + bw - 11, yy + 2, 11, 13).build());
        }
        if (list.isEmpty()) addRenderableOnly((g, mx, my, pt) -> g.drawCenteredString(font, "No requests right now", left() + W / 2, top() + 60, 0x9090A0));
        if (page > 0) addRenderableWidget(Button.builder(Component.literal("<"), b -> { page--; init(); }).bounds(x, top() + 180, 20, 16).build());
        if (start + REQ_PER_PAGE < list.size()) addRenderableWidget(Button.builder(Component.literal(">"), b -> { page++; init(); }).bounds(left() + W - 30, top() + 180, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Home"), b -> minecraft.setScreen(new PhoneScreen())).bounds(x + 24, top() + 180, W - 68, 16).build());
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
            small(g, e.name(), x + 21, yy + 1, 0xFF000000 | (t.getColor() & 0xFFFFFF), W - 20 - 21 - 50);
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
            small(g, com.xenowarriors.bot.BotItemRequests.TIER[tier] + " request  ♥ +" + com.xenowarriors.bot.BotItemRequests.BOND_LEVELS[tier] + " bond", x + 21, yy + 9, TIER_COLOR[tier], W - 20 - 21 - 50);
            g.renderItem(e.item(), x + 2, yy + 16);
            small(g, e.n() + "x " + e.item().getHoverName().getString(), x + 21, yy + 18, 0xFFFFFFFF, W - 20 - 21);
            small(g, "You have " + Math.min(e.have(), 9999) + "/" + e.n(), x + 21, yy + 25, e.have() >= e.n() ? 0xFF70E070 : 0xFFE07070, W - 20 - 21);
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
            Button b = addRenderableWidget(Button.builder(Component.literal(e.minutes() == -2 ? "No number" : e.called() ? "✔ Called" : e.ordered() ? "On your job" : "📞 Call"), btn ->
                    ModNetwork.sendToServer(new PhoneActionPacket(4, new UUID(0, t.ordinal()))))
                    .bounds(x + bw - 52, yy + 9, 52, 14).build());
            b.active = !e.called() && !e.ordered() && e.minutes() != -2;   // (-2: you don't have their number yet)
        }
        if (list.isEmpty()) addRenderableOnly((g, mx, my, pt) -> g.drawCenteredString(font, "Nobody's busy right now", left() + W / 2, top() + 60, 0x9090A0));
        if (page > 0) addRenderableWidget(Button.builder(Component.literal("<"), b -> { page--; init(); }).bounds(x, top() + 180, 20, 16).build());
        if (start + TEAM_PER_PAGE < list.size()) addRenderableWidget(Button.builder(Component.literal(">"), b -> { page++; init(); }).bounds(left() + W - 30, top() + 180, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Home"), b -> minecraft.setScreen(new PhoneScreen())).bounds(x + 24, top() + 180, W - 68, 16).build());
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
        g.fill(x - 5, y - 5, x + W + 5, y + H + 5, 0xFF2A2E38);           // the phone's case: a lighter rim...
        g.fill(x - 4, y - 4, x + W + 4, y + H + 4, 0xFF101014);           // ...and the body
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
            g.drawCenteredString(font, settings ? "Settings" : team != null ? "Teammates" : factions ? "Factions" : requests != null ? "Requests" : sides != null ? "Side Missions" : "Phone", x + W / 2, y + 13, 0xFFFFFF);
            g.fill(x + W / 2 - 20, y + 23, x + W / 2 + 20, y + 24, accent());  // (an accent line under the title)
        } else renderHome(g);
        if (sides != null) renderSides(g);
        if (settings) renderSettings(g);
        if (team != null) renderTeam(g);
        if (factions) renderFactions(g);
        if (requests != null) renderRequests(g);
        g.fill(x + W / 2 - 18, y + H - 6, x + W / 2 + 18, y + H - 4, accent());   // (the home bar)
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    // ---------------------------------------------------------------- the look: wallpaper and the clock

    private void wallpaper(GuiGraphics g, int x, int y) {
        int w = Math.floorMod(setting(com.xenowarriors.item.PhoneSettings.WALLPAPER), com.xenowarriors.item.PhoneSettings.WALLPAPERS.length);
        int[] c = com.xenowarriors.item.PhoneSettings.WALL_COLORS[w];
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
            addRenderableWidget(Button.builder(Component.literal("<"), b -> { change(key, -1); if (key == com.xenowarriors.item.PhoneSettings.RINGTONE) preview = 0; }).bounds(x, yy + 10, 14, 13).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> { change(key, 1); if (key == com.xenowarriors.item.PhoneSettings.RINGTONE) preview = 0; }).bounds(x + bw - 14, yy + 10, 14, 13).build());
            if (key == com.xenowarriors.item.PhoneSettings.RINGTONE) addRenderableWidget(Button.builder(Component.literal("▶"), b -> preview = 0)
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
        var tone = com.xenowarriors.item.PhoneSettings.TONES[Math.floorMod(setting(com.xenowarriors.item.PhoneSettings.RINGTONE), com.xenowarriors.item.PhoneSettings.TONES.length)];
        float vol = com.xenowarriors.item.PhoneSettings.VOLUME_MULT[Math.floorMod(setting(com.xenowarriors.item.PhoneSettings.VOLUME), 4)];
        if (preview % tone.speed() == 0) {
            int n = preview / tone.speed();
            if (n >= tone.notes().length) { preview = -1; return; }
            if (tone.notes()[n] > 0 && vol > 0) minecraft.player.playSound(tone.sound(), 0.8F * vol, tone.notes()[n]);
        }
        preview++;
    }
}
