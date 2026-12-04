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
        if (team != null) { initTeam(); return; }
        if (factions) { initFactions(); return; }
        if (requests != null) { initRequests(); return; }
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
        addRenderableWidget(Button.builder(Component.literal("📋 Requests"), b -> openRequests())
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("What your bots are asking you for - bring it and give it to them for bond")))
                .bounds(x, top() + 159, W - 24, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Pretend call"), b -> {
            ModNetwork.sendToServer(new PhoneActionPacket(2, new UUID(0, 0)));
            onClose();
        }).bounds(x + 24, top() + 180, W - 72, 16).build());
        addRenderableWidget(Button.builder(Component.literal("👥 Team"), b -> ModNetwork.sendToServer(new PhoneActionPacket(3, new UUID(0, 0))))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Call a busy teammate and ask them to join you when they're done")))
                .bounds(x, top() + 199, (W - 24) / 2 - 1, 14).build());
        addRenderableWidget(Button.builder(Component.literal("⚑ Factions"), b -> openFactions())
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Call a faction you're Friendly with for backup")))
                .bounds(x + (W - 24) / 2 + 1, top() + 199, (W - 24) / 2 - 1, 14).build());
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
        addRenderableWidget(Button.builder(Component.literal("Contacts"), b -> minecraft.setScreen(new PhoneScreen())).bounds(x + 24, top() + 180, W - 68, 16).build());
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
        if (factions && com.xenowarriors.network.RepPacket.CLIENT.length > 0 && !factionsReady) { factionsReady = true; init(); }   // (your standing came in: buttons on)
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
        addRenderableWidget(Button.builder(Component.literal("Contacts"), b -> minecraft.setScreen(new PhoneScreen())).bounds(x + 24, top() + 180, W - 68, 16).build());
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
            if (e.minutes() < 0) g.fill(x - 2, yy - 2, x + 1, yy + 32, TIER_COLOR[Math.max(0, Math.min(3, e.tier()))]);
            com.xenowarriors.client.journey.JourneyScreen.face(g, t, x + 2, yy, 16);
            small(g, e.name(), x + 21, yy + 1, 0xFF000000 | (t.getColor() & 0xFFFFFF), W - 20 - 21 - 50);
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
        addRenderableWidget(Button.builder(Component.literal("Contacts"), b -> minecraft.setScreen(new PhoneScreen())).bounds(x + 24, top() + 180, W - 68, 16).build());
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
        g.fill(x - 4, y - 4, x + W + 4, y + H + 4, 0xFF101014);           // the phone's case
        g.fill(x, y, x + W, y + H, 0xFF1A1E2C);                            // screen
        g.fill(x + W / 2 - 14, y - 2, x + W / 2 + 14, y + 2, 0xFF050507);  // notch
        g.drawCenteredString(font, team != null ? "Teammates" : factions ? "Factions" : requests != null ? "Requests" : "Contacts", x + W / 2, y + 12, 0xFFFFFF);
        if (team != null) renderTeam(g);
        if (factions) renderFactions(g);
        if (requests != null) renderRequests(g);
        g.fill(x + W / 2 - 18, y + H - 10, x + W / 2 + 18, y + H - 7, 0xFF404660);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
