package com.xenowarriors.client.party;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.PartyGamePacket;
import com.xenowarriors.network.PartyGameResultPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.*;

/** The party games with a bot (bot.BotPartyGames): arm wrestling (mash left click) and Memory (flip two, find the pairs). */
public final class PartyGameScreens {
    private PartyGameScreens() {}

    public static void received(PartyGamePacket m) {
        Minecraft mc = Minecraft.getInstance();
        if (m.kind() < 0) { if (mc.screen instanceof Arm || mc.screen instanceof Memory || mc.screen instanceof GoFish) mc.setScreen(null); return; }
        mc.setScreen(m.kind() == 1 ? new Arm(m) : m.kind() == 3 ? new GoFish(m) : new Memory(m));
    }

    static ResourceLocation portrait(String id) { return XenoWarriors.id("textures/gui/hud/portrait_" + id + "_normal.png"); }

    static void frame(GuiGraphics g, int x, int y, int w, int h, int edge) {
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF000000);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, edge);
        g.fillGradient(x, y, x + w, y + h, 0xF01C1C2A, 0xF00E0E16);
    }

    /** A card table: green felt in a wooden rim. */
    static void felt(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 5, y - 5, x + w + 5, y + h + 5, 0xFF3A2410);
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF6A4424);
        g.fillGradient(x, y, x + w, y + h, 0xFF1F6A3A, 0xFF0F4024);
        for (int yy = y + 3; yy < y + h; yy += 4) g.fill(x, yy, x + w, yy + 1, 0x0A000000);   // (the weave)
    }

    /** A rounded pill (a score, a label). */
    static void pill(GuiGraphics g, int x, int y, int w, int h, int col) {
        g.fill(x + 1, y, x + w - 1, y + h, col);
        g.fill(x, y + 1, x + w, y + h - 1, col);
    }

    private static final net.minecraft.resources.ResourceLocation CARD_BACK = com.xenowarriors.XenoWarriors.id("textures/gui/party/card_back.png");

    /** A card's back: the Xeno Warriors Recarnet card back (the user's art). */
    static void cardBack(GuiGraphics g, net.minecraft.client.gui.Font font, int x, int y, int w, int h) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(CARD_BACK, x, y, w, h, 0, 0, 256, 320, 256, 320);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    /** Anyone's 48 px picture: their drawn portrait, or - Kid Goku, Kid Krillin, your own warriors - their live face; nobody: a plain box. */
    static void picture(GuiGraphics g, com.xenowarriors.character.CharacterType t, int x, int y) {
        if (t == null || t == com.xenowarriors.character.CharacterType.NONE) g.fill(x, y, x + 48, y + 48, 0xFF3A4A5A);
        else if (com.xenowarriors.client.HudFaces.hasArt(t)) g.blit(portrait(t.getId()), x, y, 0, 0, 48, 48, 48, 48);
        else com.xenowarriors.client.journey.JourneyScreen.face(g, t, x, y, 48);
    }

    /** A face-up character card: their portrait and name. */
    static void cardFace(GuiGraphics g, net.minecraft.client.gui.Font font, String who, int x, int y, int w, int h, int edge) {
        g.fill(x, y, x + w, y + h, 0xFFF6F2E8);
        g.fill(x + 2, y + 2, x + w - 2, y + 2 + (w - 4), 0xFFDCD6C8);
        g.blit(portrait(who), x + 2, y + 2, 0, 0, w - 4, w - 4, w - 4, w - 4);
        String nm = com.xenowarriors.character.CharacterType.byId(who).getDisplayName().getString();
        float k = Math.min(0.6F, (w - 2) / (float) Math.max(1, font.width(nm)));
        g.pose().pushPose(); g.pose().translate(x + w / 2F, y + w + 0.5F, 0); g.pose().scale(k, k, 1F);
        g.drawCenteredString(font, nm, 0, 0, 0xFF203040);
        g.pose().popPose();
        if (edge != 0) { g.fill(x, y, x + w, y + 1, edge); g.fill(x, y + h - 1, x + w, y + h, edge); g.fill(x, y, x + 1, y + h, edge); g.fill(x + w - 1, y, x + w, y + h, edge); }
    }

    // ================================================================ arm wrestling

    /**
     * Mash left click (anywhere) to push the bar your way; the bot pushes back all the while. All the way over wins; after
     * {@value #TIME} seconds whoever's ahead wins. The arms in the middle tilt with it.
     */
    public static class Arm extends Screen {
        static final int TIME = 20, W = 260, H = 170;
        final int botId; final String name, who; final float push;
        /** 0: their arm is down (you win) .. 1: yours is. */
        float bar = 0.5F, shown = 0.5F;
        int ticks, clicks, closeIn = -1, countdown = 40, outcome = -1;
        long pushedAt;
        public static int seen;

        Arm(PartyGamePacket m) {
            super(Component.literal("Arm wrestling"));
            botId = m.botId(); name = m.name(); push = m.f(); who = m.data();
            seen++;
        }

        @Override public boolean isPauseScreen() { return false; }

        @Override
        public boolean mouseClicked(double x, double y, int button) {
            if (button == 0) mash();
            return true;
        }

        /** One push (a left click). */
        public void mash() {
            if (countdown > 0 || outcome >= 0) return;
            clicks++;
            pushedAt = net.minecraft.Util.getMillis();
            bar = Math.max(0F, bar - 0.045F);
        if (bar <= 0F) { finish(1); return; }                                       // (pinned: you win - the bot's push used to lift it back off 0 before it was checked)
            if (minecraft != null && minecraft.player != null && clicks % 3 == 0)
                minecraft.player.playSound(net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_WEAK, 0.4F, 0.8F + bar * 0.6F);
        }

        @Override
        public void tick() {
            ticks++;
            if (closeIn > 0) { if (--closeIn == 0) onClose(); return; }
            if (countdown > 0) { countdown--; return; }
            if (outcome >= 0) return;
            float strain = 1F + Mth.sin(ticks * 0.35F) * 0.35F;                    // (it heaves in bursts)
            bar = Math.min(1F, bar + push * strain);
            int played = ticks - 40;
            if (bar <= 0F || bar >= 1F || played >= TIME * 20) finish(bar < 0.5F ? 1 : 0);
        }

        /** (Tests) the last arm wrestle's outcome: 1 you won, 0 they did. */
        public static int lastOutcome = -1;

        void finish(int youWon) {
            outcome = youWon; lastOutcome = youWon;
            closeIn = 50;
            ModNetwork.sendToServer(new PartyGameResultPacket(botId, youWon, 1 - youWon));
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            com.xenowarriors.client.menu.Flat.background(this, g);
            shown = Mth.lerp(0.35F, shown, bar);
            int x = (width - W) / 2, y = (height - H) / 2;
            frame(g, x, y, W, H, 0xFFFFB040);
            g.drawCenteredString(font, "ARM WRESTLING vs " + name.toUpperCase(), width / 2, y + 8, 0xFFE070);
            String sub = countdown > 0 ? (countdown > 26 ? "Ready..." : countdown > 13 ? "Set..." : "GO!") : outcome < 0 ? "MASH LEFT CLICK!" : outcome == 1 ? "YOU WIN!" : name + " wins!";
            g.drawCenteredString(font, sub, width / 2, y + 20, outcome == 1 ? 0x60FF60 : outcome == 0 ? 0xFF7070 : 0xFFFFFF);
            // portraits either side
            var me = minecraft == null ? null : minecraft.player;
            if (me == null || !com.xenowarriors.client.HudPortrait.draw(g, me, com.xenowarriors.client.ClientCharacterData.get(me), x + 10, y + 40, 48, false))
            {
                var t = me == null ? com.xenowarriors.character.CharacterType.NONE : com.xenowarriors.client.ClientCharacterData.get(me);
                picture(g, t, x + 10, y + 40);
            }
            g.drawCenteredString(font, "You", x + 34, y + 92, 0xFFFFFF);
            picture(g, com.xenowarriors.character.CharacterType.byId(who), x + W - 58, y + 40);
            g.drawCenteredString(font, name, x + W - 34, y + 92, 0xFFFFFF);
            // the arms: two forearms clasped over the table, tilted toward whoever's losing
            int cx = width / 2, cy = y + 100;
            g.fill(cx - 70, cy + 8, cx + 70, cy + 18, 0xFF3A2410);                  // (the table, with a pad for each elbow)
            g.fillGradient(cx - 68, cy + 8, cx + 68, cy + 16, 0xFF9A6A3A, 0xFF6A4424);
            g.fill(cx - 12, cy + 5, cx + 12, cy + 9, 0xFF2A2A34);
            float flash = Math.max(0F, 1F - (net.minecraft.Util.getMillis() - pushedAt) / 150F);   // (a push: a flash round the hands)
            if (flash > 0F && outcome < 0) { int a = (int) (0x70 * flash); g.fill(cx - 22, cy - 60, cx + 22, cy - 20, a << 24 | 0xFFF0A0); }
            float ang = (shown - 0.5F) * 2F * 1.2F;                                 // -1.2 (theirs down) .. 1.2 (yours down)
            var ps = g.pose();
            ps.pushPose();
            ps.translate(cx, cy + 8, 0);
            ps.mulPose(com.mojang.math.Axis.ZP.rotation(ang));
            g.fill(-5, -46, 1, 0, 0xFFE0B090);                                       // your forearm
            g.fill(-1, -46, 5, 0, 0xFFC89070);                                       // theirs
            g.fill(-7, -52, 7, -42, 0xFFD8A880);                                     // the clasped hands
            ps.popPose();
            // the bar
            int bx = x + 20, bw = W - 40, by = y + H - 34;
            g.fill(bx - 2, by - 2, bx + bw + 2, by + 12, 0xFF000000);
            int split = bx + Math.round(bw * shown);
            g.fillGradient(bx, by, split, by + 10, 0xFF70F090, 0xFF2A9A4A);
            g.fillGradient(split, by, bx + bw, by + 10, 0xFFF07070, 0xFF9A2A2A);
            g.fill(split - 1, by - 3, split + 1, by + 13, 0xFFFFFFFF);
            g.fill(bx + bw / 2, by - 2, bx + bw / 2 + 1, by + 12, 0x80FFFFFF);
            g.drawString(font, "YOU", bx, by - 11, 0xFF70F090, false);
            g.drawString(font, "THEM", bx + bw - font.width("THEM"), by - 11, 0xFFF07070, false);
            int left = Math.max(0, TIME - Math.max(0, ticks - 40) / 20);
            g.drawCenteredString(font, outcome < 0 && countdown <= 0 ? left + "s  -  " + clicks + " pushes" : "", width / 2, y + H - 18, 0xA0A8B0);
        }

        /** (Tests) */
        public float barForTest() { return bar; }
        public int outcomeForTest() { return outcome; }
    }

    // ================================================================ Memory

    /**
     * Memory (Concentration, Pairs): 16 cards face down - 8 pairs of the show's characters. Flip two: a pair stays face
     * up and you go again; otherwise they flip back and it's the bot's turn. The bot remembers cards it has seen (not
     * always). Most pairs when they're all found wins.
     */
    public static class Memory extends Screen {
        static final int CARDS = 16, CW = 40, CH = 50, GAP = 6;
        final int botId; final String name; final float skill;
        final String[] faces = new String[CARDS];
        final boolean[] up = new boolean[CARDS], taken = new boolean[CARDS];
        final int[] owner = new int[CARDS];          // 1 you, 2 the bot
        final long[] flipAt = new long[CARDS];        // (when each card last turned: the flip animation)
        final Set<Integer> seenByBot = new HashSet<>();
        final Random rnd;
        int first = -1, second = -1, wait, mine, theirs, closeIn = -1;
        boolean botTurn, done;
        public static int seen;
        /** (Tests) the last game's pairs: yours, the bot's. */
        public static final int[] lastResult = {-1, -1};

        Memory(PartyGamePacket m) {
            super(Component.literal("Memory"));
            botId = m.botId(); name = m.name(); skill = m.f();
            String[] parts = m.data().split(";");
            String[] deck = parts[0].split(",");
            long seed = parts.length > 1 ? Long.parseLong(parts[1]) : 1L;
            rnd = new Random(seed);
            List<String> cards = new ArrayList<>();
            for (String d : deck) { cards.add(d); cards.add(d); }
            while (cards.size() < faces.length) cards.add("mikiko");
            Collections.shuffle(cards, rnd);
            for (int i = 0; i < faces.length; i++) faces[i] = cards.get(i);
            seen++;
        }

        @Override public boolean isPauseScreen() { return false; }

        /** Four rows of four - two rows of eight on a low window, where the bottom row was cut off. */
        int cols() { return height < 4 * (CH + GAP) + 66 && width >= 8 * (CW + GAP) + 20 ? 8 : 4; }
        int rows() { return CARDS / cols(); }

        int x0() { return (width - (cols() * CW + (cols() - 1) * GAP)) / 2; }
        int y0() { return (height - (rows() * CH + (rows() - 1) * GAP)) / 2 + 10; }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 0 || botTurn || wait > 0 || done) return true;
            for (int i = 0; i < faces.length; i++) {
                int cx = x0() + (i % cols()) * (CW + GAP), cy = y0() + (i / cols()) * (CH + GAP);
                if (mx >= cx && mx < cx + CW && my >= cy && my < cy + CH) { flip(i); break; }
            }
            return true;
        }

        /** You flip card {@code i}. */
        public void flip(int i) {
            if (botTurn || wait > 0 || done || i < 0 || i >= faces.length || up[i] || taken[i]) return;
            turn(i);
        }

        private void turn(int i) {
            up[i] = true;
            flipAt[i] = net.minecraft.Util.getMillis();
            seenByBot.add(i);
            if (minecraft != null && minecraft.player != null) minecraft.player.playSound(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 0.6F, 1.2F);
            if (first < 0) { first = i; return; }
            second = i;
            wait = 20;                                                          // (a look at both before they go back or stay)
        }

        @Override
        public void tick() {
            if (closeIn > 0) { if (--closeIn == 0) onClose(); return; }
            if (done) return;
            if (wait > 0) {
                if (--wait > 0) return;
                boolean pair = faces[first].equals(faces[second]);
                if (pair) {
                    taken[first] = taken[second] = true;
                    owner[first] = owner[second] = botTurn ? 2 : 1;
                    if (botTurn) theirs++; else mine++;
                    if (minecraft != null && minecraft.player != null) minecraft.player.playSound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6F, 1.3F);
                } else { up[first] = up[second] = false; flipAt[first] = flipAt[second] = net.minecraft.Util.getMillis(); botTurn = !botTurn; }
                first = second = -1;
                if (mine + theirs >= faces.length / 2) { done = true; closeIn = 70; lastResult[0] = mine; lastResult[1] = theirs; ModNetwork.sendToServer(new PartyGameResultPacket(botId, mine, theirs)); return; }
                if (botTurn) wait = -12;                                         // (the bot thinks a moment)
                return;
            }
            if (wait < 0) { if (++wait < 0) return; }
            if (botTurn && first < 0) { turn(botPick(-1)); wait = -14; return; }
            if (botTurn && second < 0 && first >= 0) turn(botPick(first));
        }

        /** The bot's pick: a card it remembers that matches (if it remembers), else a card it hasn't seen, else any. */
        private int botPick(int other) {
            List<Integer> open = new ArrayList<>();
            for (int i = 0; i < faces.length; i++) if (!taken[i] && !up[i]) open.add(i);
            if (other >= 0) {
                for (int i : open) if (seenByBot.contains(i) && faces[i].equals(faces[other]) && rnd.nextFloat() < skill) return i;
            } else {
                for (int a : open) for (int b : open) if (a < b && seenByBot.contains(a) && seenByBot.contains(b) && faces[a].equals(faces[b]) && rnd.nextFloat() < skill) return a;
            }
            List<Integer> fresh = new ArrayList<>();
            for (int i : open) if (!seenByBot.contains(i)) fresh.add(i);
            List<Integer> from = fresh.isEmpty() ? open : fresh;
            return from.get(rnd.nextInt(from.size()));
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            com.xenowarriors.client.menu.Flat.background(this, g);
            int gw = cols() * CW + (cols() - 1) * GAP, gh = rows() * CH + (rows() - 1) * GAP;
            felt(g, x0() - 12, y0() - 40, gw + 24, gh + 52);
            g.drawCenteredString(font, "MEMORY", width / 2, y0() - 34, 0xFFFFE8A0);
            // the score: you on the left, them on the right; the one whose turn it is lit up
            boolean yours = !botTurn && !done;
            pill(g, x0() - 8, y0() - 22, 70, 14, yours ? 0xFF2E8A4A : 0x80000000);
            g.drawString(font, "You  " + mine, x0() - 2, y0() - 19, 0xFFFFFFFF, false);
            pill(g, x0() + gw - 62, y0() - 22, 70, 14, botTurn && !done ? 0xFF8A3A3A : 0x80000000);
            String them = theirs + "  " + (font.width(name) > 40 ? font.plainSubstrByWidth(name, 38) + "." : name);
            g.drawString(font, them, x0() + gw + 2 - font.width(them), y0() - 19, 0xFFFFFFFF, false);
            long now = net.minecraft.Util.getMillis();
            for (int i = 0; i < faces.length; i++) {
                int cx = x0() + (i % cols()) * (CW + GAP), cy = y0() + (i / cols()) * (CH + GAP);
                boolean show = up[i] || taken[i];
                float age = (now - flipAt[i]) / 160F;                                // (turning over: it narrows, then widens showing the other side)
                float sx = age >= 1F ? 1F : Math.abs(1F - 2F * age);
                boolean face = age >= 0.5F ? show : !show;
                boolean hov = !botTurn && !done && !show && mx >= cx && mx < cx + CW && my >= cy && my < cy + CH;
                int lift = hov ? 2 : 0;
                g.fill(cx + 2, cy + 3, cx + CW + 2, cy + CH + 3, 0x50000000);         // (its shadow)
                g.pose().pushPose();
                g.pose().translate(cx + CW / 2F, cy - lift, 0);
                g.pose().scale(Math.max(0.05F, sx), 1F, 1F);
                g.pose().translate(-CW / 2F, 0, 0);
                int edge = taken[i] ? (owner[i] == 1 ? 0xFF60E070 : 0xFFE06060) : hov ? 0xFFFFFFFF : 0;
                if (face) cardFace(g, font, faces[i], 0, 0, CW, CH, edge);
                else { cardBack(g, font, 0, 0, CW, CH); if (hov) { g.fill(0, 0, CW, 1, 0xFFFFFFFF); g.fill(0, CH - 1, CW, CH, 0xFFFFFFFF); g.fill(0, 0, 1, CH, 0xFFFFFFFF); g.fill(CW - 1, 0, CW, CH, 0xFFFFFFFF); } }
                g.pose().popPose();
            }
            String turn = done ? (mine > theirs ? "YOU WIN!" : mine == theirs ? "A DRAW!" : name + " wins!") : botTurn ? name + " is thinking..." : "Your turn - flip two cards";
            int tw = font.width(turn) + 16;
            pill(g, width / 2 - tw / 2, y0() + gh + 4, tw, 13, done ? (mine > theirs ? 0xFF2E8A4A : mine == theirs ? 0xFF6A6A30 : 0xFF8A3A3A) : 0xA0000000);
            g.drawCenteredString(font, turn, width / 2, y0() + gh + 7, 0xFFFFFFFF);
        }

        /** (Tests) where the pair of card {@code i} is (-1: none). */
        public int pairOfForTest(int i) { for (int j = 0; j < faces.length; j++) if (j != i && faces[j].equals(faces[i])) return j; return -1; }
        public boolean botTurnForTest() { return botTurn; }
        public boolean busyForTest() { return wait != 0; }
        public boolean doneForTest() { return done; }
        public int mineForTest() { return mine; }
        public int theirsForTest() { return theirs; }
        public boolean takenForTest(int i) { return taken[i]; }
    }

    // ================================================================ Go Fish

    /**
     * Go Fish with a bot: ten of the show's characters, four cards of each (40 cards); seven dealt to each of you, the
     * rest in the pond. On your turn click one of your characters to ask the bot for it: if it has any it hands them all
     * over and you go again; if not - "Go fish!" - you draw from the pond (draw the one you asked for: you go again).
     * Four of a kind is a book, laid down. Run out of cards: draw one. When every book's down, most books wins. The bot
     * asks for what it holds - and remembers what you've asked for (mostly).
     */
    public static class GoFish extends Screen {
        public static final int RANKS = 10, DEAL = 7;
        final int botId; final String name; final float skill;
        final String[] faces = new String[RANKS];
        final List<Integer> pond = new ArrayList<>(), mineHand = new ArrayList<>(), theirHand = new ArrayList<>();
        final List<Integer> myBooks = new ArrayList<>(), theirBooks = new ArrayList<>();
        /** Ranks the bot knows you hold (you asked for them) - forgotten when you give them away. */
        final Set<Integer> knownYouHave = new HashSet<>();
        final Random rnd;
        boolean botTurn, done;
        /** You see their hand face up (you're Ultima, or a Government-modified Human). */
        final boolean see;
        int wait, closeIn = -1;
        String log = "Your turn - click one of your characters to ask for it", log2 = "";
        public static int seen;
        /** (Tests) the last game's books: yours, the bot's. */
        public static final int[] lastResult = {-1, -1};

        GoFish(PartyGamePacket m) {
            super(Component.literal("Go Fish"));
            botId = m.botId(); name = m.name(); skill = m.f();
            String[] parts = m.data().split(";");
            String[] deck = parts[0].split(",");
            for (int i = 0; i < RANKS; i++) faces[i] = i < deck.length ? deck[i] : "mikiko";
            rnd = new Random(parts.length > 1 ? Long.parseLong(parts[1]) : 1L);
            see = parts.length > 2 && "1".equals(parts[2]);
            for (int r = 0; r < RANKS; r++) for (int k = 0; k < 4; k++) pond.add(r);
            Collections.shuffle(pond, rnd);
            for (int i = 0; i < DEAL; i++) { mineHand.add(pond.remove(pond.size() - 1)); theirHand.add(pond.remove(pond.size() - 1)); }
            books(mineHand, myBooks); books(theirHand, theirBooks);
            seen++;
        }

        @Override public boolean isPauseScreen() { return false; }

        String nm(int r) { return com.xenowarriors.character.CharacterType.byId(faces[r]).getDisplayName().getString(); }

        static int count(List<Integer> hand, int r) { int c = 0; for (int x : hand) if (x == r) c++; return c; }

        /** Four of a kind: off the hand, into the books. */
        static int books(List<Integer> hand, List<Integer> into) {
            int made = 0;
            for (int r = 0; r < RANKS; r++) if (count(hand, r) == 4) { final int rr = r; hand.removeIf(x -> x == rr); into.add(r); made++; }
            return made;
        }

        /** The ranks in your hand, in order (one card each on screen, with how many). */
        List<Integer> myRanks() { List<Integer> l = new ArrayList<>(); for (int r = 0; r < RANKS; r++) if (count(mineHand, r) > 0) l.add(r); return l; }

        int cardW() { return 34; }
        int cardH() { return 44; }
        int handX(int i, int n) { int gap = 4, w = n * cardW() + (n - 1) * gap; return (width - w) / 2 + i * (cardW() + gap); }
        int handY() { return height / 2 + 72; }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 0 || botTurn || wait != 0 || done) return true;
            List<Integer> rs = myRanks();
            for (int i = 0; i < rs.size(); i++) {
                int x = handX(i, rs.size()), y = handY();
                if (mx >= x && mx < x + cardW() && my >= y && my < y + cardH()) { ask(rs.get(i)); break; }
            }
            return true;
        }

        /** You ask the bot for this character. */
        public void ask(int r) {
            if (botTurn || wait != 0 || done || count(mineHand, r) == 0) return;
            knownYouHave.add(r);
            int got = count(theirHand, r);
            if (got > 0) {
                theirHand.removeIf(x -> x == r);
                for (int k = 0; k < got; k++) mineHand.add(r);
                log = "You asked " + name + " for " + nm(r) + " - they hand over " + got + "!";
                log2 = books(mineHand, myBooks) > 0 ? "A book of " + nm(r) + "! Go again." : "Go again.";
                sound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 1.3F);
            } else {
                log = "You asked " + name + " for " + nm(r) + " - \"Go fish!\"";
                if (pond.isEmpty()) { log2 = "The pond's empty."; botTurn = true; }
                else {
                    int d = pond.remove(pond.size() - 1);
                    mineHand.add(d);
                    boolean booked = books(mineHand, myBooks) > 0;
                    if (d == r) log2 = "You fished up " + nm(r) + "! Go again." + (booked ? " (a book!)" : "");
                    else { log2 = "You fished up " + nm(d) + (booked ? " - a book!" : "") + ". " + name + "'s turn."; botTurn = true; }
                }
                sound(net.minecraft.sounds.SoundEvents.FISHING_BOBBER_SPLASH, 1.2F);
            }
            wait = 24;
            if (botTurn) knownYouHave.add(r);
        }

        private void sound(net.minecraft.sounds.SoundEvent e, float pitch) {
            if (minecraft != null && minecraft.player != null) minecraft.player.playSound(e, 0.6F, pitch);
        }

        /** Out of cards: draw one (if the pond has any). */
        private void refill(List<Integer> hand, List<Integer> books) {
            if (hand.isEmpty() && !pond.isEmpty()) { hand.add(pond.remove(pond.size() - 1)); books(hand, books); }
        }

        private boolean over() { return myBooks.size() + theirBooks.size() >= RANKS; }

        @Override
        public void tick() {
            if (closeIn > 0) { if (--closeIn == 0) onClose(); return; }
            if (done) return;
            if (wait > 0) { wait--; return; }
            if (over()) { finish(); return; }
            if (!botTurn) {
                refill(mineHand, myBooks);
                if (mineHand.isEmpty()) { botTurn = true; log2 = "You've no cards and the pond's empty - " + name + "'s turn."; wait = 20; }
                return;
            }
            refill(theirHand, theirBooks);
            if (theirHand.isEmpty()) { botTurn = false; log2 = name + " has no cards left - your turn."; wait = 20; return; }
            int r = botChoice();
            int got = count(mineHand, r);
            if (got > 0) {
                mineHand.removeIf(x -> x == r);
                knownYouHave.remove(r);
                for (int k = 0; k < got; k++) theirHand.add(r);
                log = name + " asks you for " + nm(r) + " - you hand over " + got + ".";
                log2 = books(theirHand, theirBooks) > 0 ? name + " makes a book of " + nm(r) + "!" : name + " goes again...";
                sound(net.minecraft.sounds.SoundEvents.ITEM_PICKUP, 0.9F);
            } else {
                log = name + " asks you for " + nm(r) + " - \"Go fish!\"";
                if (pond.isEmpty()) { log2 = "Your turn."; botTurn = false; }
                else {
                    int d = pond.remove(pond.size() - 1);
                    theirHand.add(d);
                    boolean booked = books(theirHand, theirBooks) > 0;
                    if (d == r) log2 = name + " fished up the one they wanted - goes again!" + (booked ? " (a book!)" : "");
                    else { log2 = (booked ? name + " made a book! " : "") + "Your turn."; botTurn = false; }
                }
                sound(net.minecraft.sounds.SoundEvents.FISHING_BOBBER_SPLASH, 0.9F);
            }
            wait = 30;
        }

        /** The bot's ask: one you're known to hold (if it remembers), else the one it holds most of. */
        private int botChoice() {
            List<Integer> held = new ArrayList<>();
            for (int r = 0; r < RANKS; r++) if (count(theirHand, r) > 0) held.add(r);
            for (int r : held) if (knownYouHave.contains(r) && rnd.nextFloat() < skill + 0.25F) return r;
            int best = held.get(rnd.nextInt(held.size()));
            if (rnd.nextFloat() < 0.5F) for (int r : held) if (count(theirHand, r) > count(theirHand, best)) best = r;
            return best;
        }

        private void finish() {
            done = true; closeIn = 90;
            int a = myBooks.size(), b = theirBooks.size();
            lastResult[0] = a; lastResult[1] = b;
            log = a > b ? "You win, " + a + " books to " + b + "!" : a == b ? "A draw - " + a + " books each!" : name + " wins, " + b + " books to " + a + "!";
            log2 = "";
            ModNetwork.sendToServer(new PartyGameResultPacket(botId, a, b));
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            com.xenowarriors.client.menu.Flat.background(this, g);
            int w = Math.min(width - 20, 400), x0 = (width - w) / 2, top = height / 2 - 120;
            felt(g, x0, top, w, 252);
            g.drawCenteredString(font, "GO FISH", width / 2, top + 4, 0xFFFFE8A0);
            long now = net.minecraft.Util.getMillis();
            // them: their face, their hand fanned out face down, their books
            int n = theirHand.size();
            for (int i = 0; i < n; i++) {
                float a = (i - (n - 1) / 2F) * 0.08F;
                int cx = width / 2 - 9, cy = top + 22;
                g.pose().pushPose();
                g.pose().translate(cx + 9, cy + 40, 0);
                g.pose().mulPose(com.mojang.math.Axis.ZP.rotation(a));
                g.pose().translate(-9, -40, 0);
                if (see) cardFace(g, font, faces[theirHand.get(i)], 0, 0, 18, 26, 0xFF60C0FF);   // (you can see what they hold)
                else cardBack(g, font, 0, 0, 18, 26);
                g.pose().popPose();
            }
            if (see) { String sl = "You can see their cards"; int sw = font.width(sl) + 10; pill(g, x0 + 6, top + 20, sw, 13, 0xA0103050); g.drawString(font, sl, x0 + 11, top + 23, 0xFF9AD8FF, false); }
            pill(g, x0 + w - 98, top + 20, 92, 13, botTurn && !done ? 0xFF8A3A3A : 0xA0000000);
            g.drawString(font, font.plainSubstrByWidth(name, 56) + ": " + theirBooks.size() + " bk", x0 + w - 94, top + 23, 0xFFFFFFFF, false);
            for (int i = 0; i < theirBooks.size(); i++) cardFace(g, font, faces[theirBooks.get(i)], x0 + w - 8 - (i + 1) * 15, top + 36, 13, 18, 0xFFE06060);
            // the pond: water with ripples, a stack of cards in it
            int pcx = width / 2, pcy = top + 92;
            for (int r = 30; r > 0; r -= 2) {
                int col = r > 26 ? 0xFF1A4A6A : r > 14 ? 0xFF2A6A90 : 0xFF3A86B0;
                g.fill(pcx - r * 2, pcy - r / 2, pcx + r * 2, pcy + r / 2, col);
            }
            float rip = (now % 2000) / 2000F;
            int rw = (int) (20 + rip * 36), ra = (int) (0x80 * (1F - rip));
            g.fill(pcx - rw, pcy - rw / 5, pcx + rw, pcy - rw / 5 + 1, ra << 24 | 0xFFFFFF);
            g.fill(pcx - rw, pcy + rw / 5, pcx + rw, pcy + rw / 5 + 1, ra << 24 | 0xFFFFFF);
            for (int k = Math.min(3, pond.size()) - 1; k >= 0; k--) cardBack(g, font, pcx - 9 + k * 2, pcy - 13 - k * 2, 18, 26);
            pill(g, pcx - 22, pcy + 18, 44, 11, 0xA0000000);
            g.drawCenteredString(font, pond.isEmpty() ? "empty" : pond.size() + " left", pcx, pcy + 20, 0xFF9AD8F0);
            // what just happened, in a speech box
            int lw = Math.min(w - 20, Math.max(font.width(log), font.width(log2)) + 16), ly = top + 132;
            pill(g, width / 2 - lw / 2, ly, lw, 24, 0xD0F4F0E4);
            g.drawCenteredString(font, log, width / 2, ly + 3, 0xFF202830);
            g.drawCenteredString(font, log2, width / 2, ly + 13, done ? (myBooks.size() > theirBooks.size() ? 0xFF208A30 : 0xFFA06010) : 0xFF4A5A70);
            // your books
            pill(g, x0 + 6, top + 160, 76, 13, !botTurn && !done ? 0xFF2E8A4A : 0xA0000000);
            g.drawString(font, "Your books: " + myBooks.size(), x0 + 10, top + 163, 0xFFFFFFFF, false);
            for (int i = 0; i < myBooks.size(); i++) cardFace(g, font, faces[myBooks.get(i)], x0 + 88 + i * 15, top + 157, 13, 18, 0xFF60E070);
            // your hand: one card per character, how many in a badge; hovering lifts it
            List<Integer> rs = myRanks();
            for (int i = 0; i < rs.size(); i++) {
                int r = rs.get(i), x = handX(i, rs.size()), y = handY();
                boolean over = !botTurn && !done && wait == 0 && mx >= x && mx < x + cardW() && my >= y && my < y + cardH();
                int yy = y - (over ? 5 : 0);
                g.fill(x + 2, y + 3, x + cardW() + 2, y + cardH() + 3, 0x60000000);
                cardFace(g, font, faces[r], x, yy, cardW(), cardH(), over ? 0xFFFFFFFF : 0xFF8A8070);
                int c = count(mineHand, r);
                g.fill(x + cardW() - 10, yy - 3, x + cardW() + 2, yy + 9, 0xFFD04030);
                g.drawCenteredString(font, String.valueOf(c), x + cardW() - 4, yy - 1, 0xFFFFFFFF);
            }
            if (!done) {
                String t = botTurn ? name + " is thinking..." : wait == 0 ? "Your turn - click a character to ask for it" : "";
                if (!t.isEmpty()) { int tw = font.width(t) + 14; pill(g, width / 2 - tw / 2, handY() + cardH() + 4, tw, 12, botTurn ? 0xA0000000 : 0xFF2E8A4A); g.drawCenteredString(font, t, width / 2, handY() + cardH() + 6, 0xFFFFFFFF); }
            }
        }

        /** (Tests) */
        public boolean botTurnForTest() { return botTurn; }
        public boolean seesForTest() { return see; }
        public boolean busyForTest() { return wait != 0; }
        public boolean doneForTest() { return done; }
        public List<Integer> myRanksForTest() { return myRanks(); }
        public int cardsLeftForTest() { return pond.size() + mineHand.size() + theirHand.size(); }
        public int booksForTest() { return myBooks.size() + theirBooks.size(); }
    }
}
