package com.xenowarriors.client.menu;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.ClientCharacterData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The menus' shared look (the Pets and Character Customization menus' style): a dark backdrop, flat buttons in your
 * character's colour (lighter under the mouse, dark when they can't be pressed), labels shrunk to fit their button.
 * {@link #builder} is a drop-in for {@link Button#builder}.
 */
public final class Flat {
    private Flat() {}

    /** Your character's colour (grey without one). */
    public static int col() {
        CharacterType t = ClientCharacterData.getLocal();
        if (t == CharacterType.YOU && Minecraft.getInstance().player != null) return ClientCharacterData.color(Minecraft.getInstance().player) & 0xFFFFFF;
        return t == CharacterType.NONE ? 0x6A7A8C : t.getColor() & 0xFFFFFF;
    }

    public static int light(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return ((r + (255 - r) * 45 / 100) << 16) | ((g + (255 - g) * 45 / 100) << 8) | (b + (255 - b) * 45 / 100);
    }

    public static int dark(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return ((r * 30 / 100) << 16) | ((g * 30 / 100) << 8) | (b * 30 / 100);
    }

    /** A colour too dark to read white text on gets lifted (Ultima's black, Kill's...). */
    private static int readable(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return r * 3 + g * 6 + b < 260 ? light(light(c)) : c;
    }

    /** The backdrop behind a menu (instead of Minecraft's dirt / grey). */
    public static void background(Screen s, GuiGraphics g) {
        g.fillGradient(0, 0, s.width, s.height, 0xF0101016, 0xF0060608);
    }

    public static void box(GuiGraphics g, int x0, int y0, int x1, int y1, int c) {
        g.fill(x0, y0, x1, y0 + 1, c); g.fill(x0, y1 - 1, x1, y1, c);
        g.fill(x0, y0, x0 + 1, y1, c); g.fill(x1 - 1, y0, x1, y1, c);
    }

    /** Like Button.builder, but the button is drawn flat in your colour. */
    public static Button.Builder builder(Component message, Button.OnPress press) {
        return new Builder(message, press);
    }

    /** (NewLook.BUTTONS) A flat button where there's still one of the game's grey stone ones; in {@code color}, or yours if null. */
    public static Button.Builder orGrey(java.util.function.IntSupplier color, Component message, Button.OnPress press) {
        if (!com.xenowarriors.client.NewLook.on(com.xenowarriors.client.NewLook.BUTTONS)) return Button.builder(message, press);
        Builder b = new Builder(message, press);
        b.color = color;
        return b;
    }

    private static final class Builder extends Button.Builder {
        java.util.function.IntSupplier color;
        Builder(Component message, Button.OnPress press) { super(message, press); }
        @Override public Button build() {
            Button b = build(FlatButton::new);
            if (b instanceof FlatButton f) f.color = color;
            return b;
        }
    }

    public static final class FlatButton extends Button {
        /** Its own colour (null = your character's). */
        java.util.function.IntSupplier color;

        FlatButton(Button.Builder b) { super(b); }

        /** (NewLook.BUTTONS) lighter at the top, a bright top edge and a dark foot; off: just an outline. */
        private void depth(GuiGraphics g, int c, boolean over) {
            int x0 = getX(), y0 = getY(), x1 = x0 + width, y1 = y0 + height, a = (int) (alpha * 255) << 24;
            if (!active) {
                g.fill(x0, y0, x1, y1, a | dark(c)); box(g, x0, y0, x1, y1, a | mul(c, 0.62F));
                return;
            }
            int top = over ? light(c) : mix(c, 0xFFFFFF, 0.10F), bottom = over ? mix(c, 0xFFFFFF, 0.22F) : mul(c, 0.84F);
            g.fillGradient(x0, y0, x1, y1, a | top, a | bottom);
            g.fill(x0, y0, x1, y0 + 1, a | mix(c, 0xFFFFFF, over ? 0.8F : 0.38F));
            g.fill(x0, y1 - 2, x1, y1, a | mul(c, 0.55F));
            if (over) box(g, x0 - 1, y0 - 1, x1 + 1, y1 + 1, a | 0xFFFFFF);
        }

        private static int mul(int c, float f) { return ((int) (((c >> 16) & 255) * f) << 16) | ((int) (((c >> 8) & 255) * f) << 8) | (int) ((c & 255) * f); }
        private static int mix(int c, int d, float f) {
            int r = (int) (((c >> 16) & 255) * (1 - f) + ((d >> 16) & 255) * f), g = (int) (((c >> 8) & 255) * (1 - f) + ((d >> 8) & 255) * f), b = (int) ((c & 255) * (1 - f) + (d & 255) * f);
            return r << 16 | g << 8 | b;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            int c = readable(color == null ? col() : color.getAsInt() & 0xFFFFFF);
            boolean deep = com.xenowarriors.client.NewLook.on(com.xenowarriors.client.NewLook.BUTTONS);
            boolean over = active && isHoveredOrFocused();
            int bg = !active ? 0xFF000000 | dark(c) : over ? 0xFF000000 | light(c) : 0xFF000000 | c;
            if (deep) depth(g, c, over);
            else g.fill(getX(), getY(), getX() + width, getY() + height, (int) (alpha * 255) << 24 | (bg & 0xFFFFFF));
            if (!active && !deep) box(g, getX(), getY(), getX() + width, getY() + height, 0xFF000000 | c);   // (the tab you're on / an option that can't change now)
            var font = Minecraft.getInstance().font;
            String label = getMessage().getString();
            float k = Math.min(1F, (width - 6) / Math.max(1F, font.width(label)));
            g.pose().pushPose();
            g.pose().translate(getX() + width / 2F, getY() + height / 2F - 4 * k, 0);
            g.pose().scale(k, k, 1F);
            boolean dark = over || deep && (((c >> 16) & 255) * 3 + ((c >> 8) & 255) * 6 + (c & 255)) > 1750;   // (white letters got lost on a gold, pale or yellow button)
            int tc = !active ? light(c) : dark ? 0x101010 : 0xFFFFFF;
            g.drawString(font, getMessage(), -font.width(getMessage()) / 2, 0, tc, !dark || !active);   // (no shadow on the light hover colour: it smudged the dark text)
            g.pose().popPose();
        }
    }
}
