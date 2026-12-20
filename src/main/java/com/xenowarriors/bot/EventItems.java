package com.xenowarriors.bot;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * Rare items that start a bonding event with your bots right away (for bond - BotPartyTime, BotPicnic): the Party
 * Popper throws a party, the Picnic Basket sets out a picnic. Right-click with your bot teammates about. They drop from
 * bosses (rarely), come as a Bonus Mission reward now and then, and can be a Shopkeeper's task reward.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EventItems {
    private EventItems() {}

    public static final RegistryObject<Item> PARTY_POPPER = com.xenowarriors.item.ModItems.ITEMS.register("party_popper", () -> new EventItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE), true));
    public static final RegistryObject<Item> PICNIC_BASKET = com.xenowarriors.item.ModItems.ITEMS.register("picnic_basket", () -> new EventItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE), false));
    /** A boss's chance to drop one; a Bonus Mission clear's. */
    public static final float BOSS_CHANCE = 0.08F, BONUS_CHANCE = 0.15F;
    /** (Tests) events started from one, items dropped. */
    public static int started, dropped;

    public static void init() {}

    /** One of the two, either. */
    public static ItemStack random(net.minecraft.util.RandomSource r) { return new ItemStack(r.nextBoolean() ? PARTY_POPPER.get() : PICNIC_BASKET.get()); }

    static final class EventItem extends Item {
        final boolean party;
        EventItem(Properties p, boolean party) { super(p); this.party = party; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player pl, InteractionHand hand) {
            ItemStack st = pl.getItemInHand(hand);
            if (level.isClientSide || !(pl instanceof ServerPlayer p)) return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
            String no = start(p, party);
            if (no != null) { p.displayClientMessage(Component.literal(no).withStyle(ChatFormatting.RED), true); return InteractionResultHolder.fail(st); }
            if (!p.isCreative()) st.shrink(1);
            return InteractionResultHolder.consume(st);
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal(party ? "Right-click: throw a party with your bot teammates" : "Right-click: a picnic with your bot teammates").withStyle(ChatFormatting.GRAY));
            tip.add(Component.literal("Right now - no waiting for one to come up. Good for your bonds.").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** Starts it (null), or why it can't. */
    public static String start(ServerPlayer p, boolean party) {
        long near = PartyBots.bots(p).stream().filter(b -> b.isAlive() && !b.downed() && b.level() == p.level() && b.distanceTo(p) < 24).count();
        if (near == 0) return "Bring your bot teammates - nobody to celebrate with";
        if (BotPartyTime.active(p) || BotPicnic.active(p)) return "There's one going on already";
        if (com.xenowarriors.story.StoryRun.inRun(p) || com.xenowarriors.story.BonusQuests.in(p)) return "Not during a mission";
        boolean ok = party ? BotPartyTime.start(p) : BotPicnic.start(p);
        if (!ok) return "Can't start one here right now";
        started++;
        p.displayClientMessage(Component.literal(party ? "Party time!" : "Picnic time!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), true);
        return null;
    }

    /** A boss beaten by a player: now and then one of them drops. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity d = e.getEntity();
        if (d.level().isClientSide || d instanceof Player || !(e.getSource().getEntity() instanceof ServerPlayer p) || p instanceof net.minecraftforge.common.util.FakePlayer) return;
        if (!(d instanceof net.minecraft.world.entity.monster.Enemy) || !com.xenowarriors.combat.Stagger.boss(d)) return;
        if (d.getRandom().nextFloat() >= BOSS_CHANCE) return;
        d.spawnAtLocation(random(d.getRandom()));
        dropped++;
    }
}
