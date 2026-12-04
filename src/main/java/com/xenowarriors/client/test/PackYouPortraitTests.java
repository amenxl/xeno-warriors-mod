package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.ClientSettings;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.client.YouPortrait;
import com.xenowarriors.network.YouActionPacket;
import com.xenowarriors.you.YouSlot;
import com.xenowarriors.you.YouSlots;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * (focus "packyouportrait") Your own warrior's HUD portrait: their head straight on in a ring in their colour (like the
 * show's characters' drawn portraits), on the Modern and Blazing Wind HUDs; and the KA orb off the bars. Pictures of each.
 */
final class PackYouPortraitTests {
    private PackYouPortraitTests() {}

    static void build(Minecraft mc, List<Step> l) {
        String[] style = {ClientSettings.hudStyle()};
        l.add(new Step(null, () -> { mc.setScreen(null); mc.options.hideGui = false; PackTests.server(p -> { PackTests.arena(p); PackTests.clear(p);
            var d = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).orElse(null);
            d.youSlots[7] = new YouSlot();
            YouSlot s = new YouSlot(); s.name = "Corvin"; s.race = com.xenowarriors.character.Race.HUMAN; s.element = com.xenowarriors.ka.Element.FIRE; s.colour = 0x30D0A0;
            YouSlots.act(p, YouActionPacket.CREATE, 7, s);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        }); }, 40));
        for (String st : new String[]{"kh", "blazing"}) {
            l.add(new Step(null, () -> { ClientSettings.setHudStyle(st); YouPortrait.lastFilled = 0; YouPortrait.retakeForTest(); }, 25));
            l.add(new Step("youportrait_" + st, () -> {
                PackTests.check("youportrait " + st + ": your own warrior's portrait taken (" + ClientSettings.hudStyle() + ")",
                        com.xenowarriors.client.ClientCharacterData.getLocal() == CharacterType.YOU && YouPortrait.taken > 0 && YouPortrait.lastFilled > 1500,
                        "type " + com.xenowarriors.client.ClientCharacterData.getLocal() + " taken " + YouPortrait.taken + " head pixels " + YouPortrait.lastFilled);
            }, 3));
        }
        // a party card for a made warrior too (another player / bot isn't one: the HUD's own is enough)
        l.add(new Step(null, () -> { ClientSettings.setHudStyle(style[0]); PackTests.server(p -> com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MIKIKO)); }, 20));
        l.add(new Step("youportrait_mikiko_kh", () -> ClientSettings.setHudStyle("kh"), 20));
        l.add(new Step(null, () -> ClientSettings.setHudStyle(style[0]), 3));
    }
}
