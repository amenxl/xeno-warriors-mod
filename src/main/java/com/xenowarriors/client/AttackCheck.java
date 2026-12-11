package com.xenowarriors.client;

import com.xenowarriors.XenoWarriors;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * When attacking does nothing: /xenoattack (a client command) lists what took your last attack clicks (one of ours -
 * a clash, a bind, a phone call, being knocked out...), and what's on right now (Epic Fight's battle mode, a combo
 * swing still running...). Every attack click we swallow is noted here with why.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AttackCheck {
    private AttackCheck() {}

    private static final Deque<String> LAST = new ArrayDeque<>();

    /** An attack click taken by something of ours, and why. */
    public static void took(String why) {
        long now = net.minecraft.Util.getMillis();
        LAST.addFirst(now + "|" + why);
        while (LAST.size() > 8) LAST.removeLast();
    }

    /** The last attack click that reached the end of the line uncancelled (vanilla / Epic Fight got it). */
    private static long passedAt = -1;

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onClick(InputEvent.InteractionKeyMappingTriggered e) {
        if (!e.isAttack()) return;
        if (!e.isCanceled()) passedAt = net.minecraft.Util.getMillis();
    }

    public static java.util.List<String> report() {
        java.util.List<String> out = new java.util.ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        long now = net.minecraft.Util.getMillis();
        if (p == null) { out.add("not in a world"); return out; }
        out.add("Epic Fight battle mode: " + AttackHooks.externalCombat.test(p));
        out.add("our combo swing running: " + com.xenowarriors.client.combo.ComboClient.committed());
        out.add("in a clash: " + ClashClient.active());
        out.add("knocked out / downed: " + com.xenowarriors.client.party.PartyClient.knockedOut(p));
        out.add("on a phone call: " + com.xenowarriors.item.PhoneItem.onCall(p));
        out.add("held in a bind: " + (com.xenowarriors.client.forms.FormsFx.boundBy(p.getId()) >= 0));
        out.add("a screen open: " + (mc.screen != null) + ", using an item: " + p.isUsingItem());
        out.add("last attack that got through: " + (passedAt < 0 ? "none yet" : (now - passedAt) / 1000 + "s ago"));
        for (String s : LAST) {
            int k = s.indexOf('|');
            out.add("taken " + (now - Long.parseLong(s.substring(0, k))) / 1000 + "s ago by: " + s.substring(k + 1));
        }
        return out;
    }

    @SubscribeEvent
    public static void onCommands(net.minecraftforge.client.event.RegisterClientCommandsEvent e) {
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("xenoattack").executes(c -> {
            var mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.sendSystemMessage(Component.literal("Attack check:").withStyle(net.minecraft.ChatFormatting.GOLD));
                for (String s : report()) mc.player.sendSystemMessage(Component.literal(" - " + s).withStyle(net.minecraft.ChatFormatting.GRAY));
            }
            return 1;
        }));
    }
}
