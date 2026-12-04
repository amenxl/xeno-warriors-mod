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
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, edge);
        g.fill(x, y, x + w, y + h, 0xF0141420);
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
                if (t != com.xenowarriors.character.CharacterType.NONE && t != com.xenowarriors.character.CharacterType.YOU) g.blit(portrait(t.getId()), x + 10, y + 40, 0, 0, 48, 48, 48, 48);
                else g.fill(x + 10, y + 40, x + 58, y + 88, 0xFF3A4A5A);
            }
            g.drawCenteredString(font, "You", x + 34, y + 92, 0xFFFFFF);
            if (Arrays.asList(com.xenowarriors.bot.BotPartyGames.FACES).contains(who) || who.equals("sam") || who.equals("stevie") || who.equals("zane") || who.equals("technica") || who.equals("yuri") || who.equals("ultima"))
                g.blit(portrait(who), x + W - 58, y + 40, 0, 0, 48, 48, 48, 48);
            else g.fill(x + W - 58, y + 40, x + W - 10, y + 88, 0xFF3A4A5A);
            g.drawCenteredString(font, name, x + W - 34, y + 92, 0xFFFFFF);
            // the arms: two forearms clasped over the table, tilted toward whoever's losing
            int cx = width / 2, cy = y + 100;
            g.fill(cx - 60, cy + 8, cx + 60, cy + 14, 0xFF6A4A2A);                  // (the table)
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
            g.fill(bx, by, bx + bw, by + 10, 0xFF20262E);
            int split = bx + Math.round(bw * shown);
            g.fill(bx, by, split, by + 10, 0xFF40C060);
            g.fill(split, by, bx + bw, by + 10, 0xFFC04040);
            g.fill(bx + bw / 2, by - 2, bx + bw / 2 + 1, by + 12, 0xFFFFFFFF);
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
        static final int COLS = 4, ROWS = 4, CW = 40, CH = 50, GAP = 6;
        final int botId; final String name; final float skill;
        final String[] faces = new String[COLS * ROWS];
        final boolean[] up = new boolean[COLS * ROWS], taken = new boolean[COLS * ROWS];
        final int[] owner = new int[COLS * ROWS];          // 1 you, 2 the bot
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

        int x0() { return (width - (COLS * CW + (COLS - 1) * GAP)) / 2; }
        int y0() { return (height - (ROWS * CH + (ROWS - 1) * GAP)) / 2 + 10; }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 0 || botTurn || wait > 0 || done) return true;
            for (int i = 0; i < faces.length; i++) {
                int cx = x0() + (i % COLS) * (CW + GAP), cy = y0() + (i / COLS) * (CH + GAP);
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
                } else { up[first] = up[second] = false; botTurn = !botTurn; }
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
            int gw = COLS * CW + (COLS - 1) * GAP, gh = ROWS * CH + (ROWS - 1) * GAP;
            frame(g, x0() - 10, y0() - 34, gw + 20, gh + 44, 0xFF60D0FF);
            g.drawCenteredString(font, "MEMORY vs " + name.toUpperCase(), width / 2, y0() - 28, 0x9AE8FF);
            String turn = done ? (mine > theirs ? "YOU WIN!" : mine == theirs ? "A DRAW!" : name + " wins!") : botTurn ? name + "'s turn..." : "Your turn - flip two cards";
            g.drawCenteredString(font, "You " + mine + "  -  " + theirs + " " + name + "     " + turn, width / 2, y0() - 16, done && mine > theirs ? 0x60FF60 : 0xE0E8F0);
            for (int i = 0; i < faces.length; i++) {
                int cx = x0() + (i % COLS) * (CW + GAP), cy = y0() + (i / COLS) * (CH + GAP);
                boolean show = up[i] || taken[i];
                int edge = taken[i] ? (owner[i] == 1 ? 0xFF60D060 : 0xFFD06060) : !botTurn && !done && mx >= cx && mx < cx + CW && my >= cy && my < cy + CH ? 0xFFFFFFFF : 0xFF3A4A5A;
                g.fill(cx - 1, cy - 1, cx + CW + 1, cy + CH + 1, edge);
                if (show) {
                    g.fill(cx, cy, cx + CW, cy + CH, 0xFFF0EEE8);
                    g.blit(portrait(faces[i]), cx + 2, cy + 6, 0, 0, CW - 4, CW - 4, CW - 4, CW - 4);
                } else {
                    g.fill(cx, cy, cx + CW, cy + CH, 0xFF2A3A6A);
                    g.fill(cx + 4, cy + 4, cx + CW - 4, cy + CH - 4, 0xFF3A4E8A);
                    g.drawCenteredString(font, "XW", cx + CW / 2, cy + CH / 2 - 4, 0xFFD24A);
                }
            }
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
        int handY() { return height / 2 + 30; }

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
            int w = Math.min(width - 20, 400), x0 = (width - w) / 2, top = height / 2 - 110;
            frame(g, x0, top, w, 225, 0xFF40B0A0);
            g.drawCenteredString(font, "GO FISH vs " + name.toUpperCase(), width / 2, top + 6, 0x9AF0E0);
            g.drawCenteredString(font, "Your books " + myBooks.size() + "   -   " + theirBooks.size() + " " + name + "'s books      Pond: " + pond.size(), width / 2, top + 18, 0xE0E8F0);
            // the bot's hand: face down
            int n = theirHand.size();
            for (int i = 0; i < n; i++) {
                int cx = width / 2 - n * 7 + i * 14, cy = top + 32;
                g.fill(cx - 1, cy - 1, cx + 21, cy + 29, 0xFF3A4A5A);
                g.fill(cx, cy, cx + 20, cy + 28, 0xFF2A3A6A);
                g.drawCenteredString(font, "XW", cx + 10, cy + 10, 0xFFD24A);
            }
            // books laid down (small portraits)
            for (int i = 0; i < theirBooks.size(); i++) g.blit(portrait(faces[theirBooks.get(i)]), x0 + 8 + i * 14, top + 66, 0, 0, 12, 12, 12, 12);
            for (int i = 0; i < myBooks.size(); i++) g.blit(portrait(faces[myBooks.get(i)]), x0 + 8 + i * 14, handY() - 18, 0, 0, 12, 12, 12, 12);
            // the pond
            int px = width / 2 - 14, py = top + 72;
            for (int k = Math.min(3, pond.size()) - 1; k >= 0; k--) { g.fill(px + k * 2, py - k * 2, px + 28 + k * 2, py + 36 - k * 2, 0xFF1E4A6A); g.fill(px + 1 + k * 2, py + 1 - k * 2, px + 27 + k * 2, py + 35 - k * 2, 0xFF2A6A8A); }
            g.drawCenteredString(font, pond.isEmpty() ? "empty" : "~ pond ~", width / 2, py + 40, 0x80C0E0);
            g.drawCenteredString(font, log, width / 2, py + 54, 0xFFFFFF);
            g.drawCenteredString(font, log2, width / 2, py + 64, done ? (myBooks.size() > theirBooks.size() ? 0x60FF60 : 0xFFD070) : 0xB0C0D0);
            // your hand: one card for each character, with how many
            List<Integer> rs = myRanks();
            for (int i = 0; i < rs.size(); i++) {
                int r = rs.get(i), x = handX(i, rs.size()), y = handY();
                boolean over = !botTurn && !done && wait == 0 && mx >= x && mx < x + cardW() && my >= y && my < y + cardH();
                g.fill(x - 1, y - 1 - (over ? 3 : 0), x + cardW() + 1, y + cardH() + 1 - (over ? 3 : 0), over ? 0xFFFFFFFF : 0xFF3A4A5A);
                int yy = y - (over ? 3 : 0);
                g.fill(x, yy, x + cardW(), yy + cardH(), 0xFFF0EEE8);
                g.blit(portrait(faces[r]), x + 3, yy + 3, 0, 0, cardW() - 6, cardW() - 6, cardW() - 6, cardW() - 6);
                g.drawCenteredString(font, "x" + count(mineHand, r), x + cardW() / 2, yy + cardH() - 10, 0x203040);
            }
            if (!done) g.drawCenteredString(font, botTurn ? name + "'s turn..." : wait == 0 ? "Your turn - click a character to ask for it" : "", width / 2, handY() + cardH() + 6, botTurn ? 0xC0C0C0 : 0x9AF0E0);
        }

        /** (Tests) */
        public boolean botTurnForTest() { return botTurn; }
        public boolean busyForTest() { return wait != 0; }
        public boolean doneForTest() { return done; }
        public List<Integer> myRanksForTest() { return myRanks(); }
        public int cardsLeftForTest() { return pond.size() + mineHand.size() + theirHand.size(); }
        public int booksForTest() { return myBooks.size() + theirBooks.size(); }
    }
}
