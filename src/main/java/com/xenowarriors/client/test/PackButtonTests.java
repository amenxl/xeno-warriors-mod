package com.xenowarriors.client.test;

import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.client.journey.JourneyScreen;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * (focus "packbuttons") Presses every button on every screen, each on a fresh copy of it: none may crash, and each has to
 * do something - open another screen, tell the server something, or change what's on this one. The ones that do nothing
 * are listed.
 */
final class PackButtonTests {
    private PackButtonTests() {}

    private static final String SKIP = "(?i).*(disconnect|quit|title|save and|folder|leave world|open to lan|options|statistics|advancements|feedback|bugs).*";
    private static final java.util.Set<String> KNOWN = java.util.Set.of("youfeature", "youskin", "youlook", "youcreator", "distortionlook");
    private static int pressed, crashed;

    /** A screen drawing its own buttons: clicked all over, a fresh copy each time. How many of the clicks did something. */
    private static int all(Minecraft mc, String name, Supplier<Screen> make, int row) {
        int did = 0;
        for (int x = 8; x < mc.getWindow().getGuiScaledWidth(); x += 26) {
            String what = name + " clicked at " + x + "," + row;
            try {
                Screen s = make.get();
                mc.setScreen(s);
                if (mc.screen != s) return did;
                String before = state(mc, s);
                int sent = ModNetwork.sent;
                s.mouseClicked(x, row, 0);
                if (mc.screen == s) s.mouseReleased(x, row, 0);
                if (mc.screen != s || ModNetwork.sent != sent || !state(mc, s).equals(before)) did++;
                else { s.mouseScrolled(x, row, -1); s.mouseMoved(x, row); state(mc, s); }
            } catch (Throwable t) { CRASH.add(what + ": " + t); com.xenowarriors.XenoWarriors.LOGGER.error("XW-TEST {}", what, t); }
        }
        return did;
    }
    private static final List<String> DEAD = new ArrayList<>(), CRASH = new ArrayList<>();

    private static List<AbstractButton> buttons(Screen s) {
        List<AbstractButton> l = new ArrayList<>();
        for (GuiEventListener g : s.children()) if (g instanceof AbstractButton b && b.visible && b.active) l.add(b);
        return l;
    }

    /** What the screen says now: its texts and its buttons' labels and states. */
    private static String state(Minecraft mc, Screen s) {
        StringBuilder b = new StringBuilder();
        GuiGraphics g = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        UiTextRecorder.start();
        s.render(g, -500, -500, 0F);
        for (UiTextRecorder.Text t : UiTextRecorder.stop()) b.append(t.s()).append('@').append(Math.round(t.x0())).append(',').append(Math.round(t.y0())).append(t.color()).append('|');
        g.flush();
        for (AbstractButton w : buttons(s)) b.append(w.getMessage().getString()).append(w.active).append(w.getX()).append(';');
        return b.toString();
    }

    private static void one(Minecraft mc, String name, Supplier<Screen> make, int i, boolean canvas) {
        String what = name + " #" + i;
        try {
            Screen s = make.get();
            mc.setScreen(s);
            if (mc.screen != s) return;
            String before = state(mc, s);
            int sent = ModNetwork.sent;
            if (canvas) {
                JourneyScreen j = (JourneyScreen) s;
                if (i >= j.buttonsForTest()) return;
                what = name + " at " + j.whereForTest(i);
                j.pressForTest(i);
            } else {
                List<AbstractButton> bs = buttons(s);
                if (i >= bs.size()) return;
                AbstractButton b = bs.get(i);
                what = name + " '" + b.getMessage().getString() + "'";
                if (b.getMessage().getString().matches(SKIP)) return;
                double x = b.getX() + b.getWidth() / 2.0, y = b.getY() + b.getHeight() / 2.0;
                if (!s.mouseClicked(x, y, 0)) { DEAD.add(what + " (the click didn't reach it)"); return; }
                s.mouseReleased(x, y, 0);
            }
            pressed++;
            if (KNOWN.contains(name)) return;                                      // (theirs show in the preview or as a box round the pick, which aren't text)
            boolean did = mc.screen != s || ModNetwork.sent != sent || !state(mc, s).equals(before);
            if (!did) DEAD.add(what);
        } catch (Throwable t) {
            crashed++;
            CRASH.add(what + ": " + t);
            com.xenowarriors.XenoWarriors.LOGGER.error("XW-TEST button {}", what, t);
        }
    }

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> { mc.setScreen(null); com.xenowarriors.client.UiTest.character(com.xenowarriors.character.CharacterType.MIKIKO); PackTests.server(p -> { PackTests.arena(p); PackTests.clear(p); com.xenowarriors.character.Seasons.set(p.server, 5); }); }, 40));
        Map<String, Supplier<Screen>> C = PackUiTests.screens(mc);
        C.remove("pause"); C.remove("inventory");
        C.put("dojo", com.xenowarriors.client.rhythm.DojoPracticeScreen::new);
        C.put("distortionlook", () -> new com.xenowarriors.client.distortion.DistortionLookScreen(PackDistortionTests.make("Tester", 1), null, x -> {}));
        C.put("defense", () -> new com.xenowarriors.client.defense.DefenseScreen(null));
        C.put("select", com.xenowarriors.client.screen.CharacterSelectScreen::new);
        for (var e : C.entrySet()) {
            int[] n = {0, 0};
            l.add(new Step(null, () -> {
                try {
                    Screen s = e.getValue().get();
                    mc.setScreen(s);
                    if (mc.screen != s) { PackTests.log("buttons: " + e.getKey() + " didn't stay open"); return; }
                    state(mc, s);
                    n[0] = buttons(s).size(); n[1] = s instanceof JourneyScreen j ? j.buttonsForTest() : 0;
                    PackTests.log("buttons: " + e.getKey() + " has " + n[0] + " + " + n[1]);
                } catch (Throwable t) { CRASH.add(e.getKey() + ": " + t); }
            }, 2));
            for (int k = 0; k < 60; k += 6) {
                int from = k;
                l.add(new Step(null, () -> {
                    for (int i = from; i < from + 6; i++) { if (i < n[0]) one(mc, e.getKey(), e.getValue(), i, false); if (i < n[1]) one(mc, e.getKey(), e.getValue(), i, true); }
                    if (from == 0 || from < Math.max(n[0], n[1])) mc.setScreen(null);
                }, 1));
            }
            int[] hits = {0};
            for (int y = 6; y < 260; y += 14) {
                int row = y;
                l.add(new Step(null, () -> { if (n[0] + n[1] == 0 && row < mc.getWindow().getGuiScaledHeight()) hits[0] += all(mc, e.getKey(), e.getValue(), row); }, 1));
            }
            l.add(new Step(null, () -> { if (n[0] + n[1] == 0) PackTests.log("buttons: " + e.getKey() + " clicked all over: " + hits[0] + " did something"); mc.setScreen(null); mc.options.hideGui = false; }, 2));
        }
        l.add(new Step(null, () -> {
            for (String d : DEAD) PackTests.log("buttons: NOTHING HAPPENS " + d);
            PackTests.check("buttons: none crash", CRASH.isEmpty(), pressed + " pressed; " + CRASH);
            PackTests.check("buttons: every one does something", DEAD.isEmpty(), DEAD.size() + " of " + pressed);
        }, 5));
    }
}
