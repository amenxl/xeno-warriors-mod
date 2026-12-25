package com.xenowarriors.network;

import com.xenowarriors.XenoWarriors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String VERSION = "116";      // (bump whenever packets are added or moved)
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            XenoWarriors.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private ModNetwork() {}

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(SkillLoadoutPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SkillLoadoutPacket::encode).decoder(SkillLoadoutPacket::decode).consumerMainThread(SkillLoadoutPacket::handle).add();
        CHANNEL.messageBuilder(SetSkillSlotPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetSkillSlotPacket::encode).decoder(SetSkillSlotPacket::decode).consumerMainThread(SetSkillSlotPacket::handle).add();
        CHANNEL.messageBuilder(KaEffectPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KaEffectPacket::encode).decoder(KaEffectPacket::decode).consumerMainThread(KaEffectPacket::handle).add();
        CHANNEL.messageBuilder(ClashStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClashStatePacket::encode).decoder(ClashStatePacket::decode).consumerMainThread(ClashStatePacket::handle).add();
        CHANNEL.messageBuilder(ClashPushPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ClashPushPacket::encode).decoder(ClashPushPacket::decode).consumerMainThread(ClashPushPacket::handle).add();
        CHANNEL.messageBuilder(EntityPosePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(EntityPosePacket::encode).decoder(EntityPosePacket::decode).consumerMainThread(EntityPosePacket::handle).add();
        CHANNEL.messageBuilder(EnemyLevelPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(EnemyLevelPacket::encode).decoder(EnemyLevelPacket::decode).consumerMainThread(EnemyLevelPacket::handle).add();
        CHANNEL.messageBuilder(OpenBotPickPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenBotPickPacket::encode).decoder(OpenBotPickPacket::decode).consumerMainThread(OpenBotPickPacket::handle).add();
        CHANNEL.messageBuilder(BotPickPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BotPickPacket::encode).decoder(BotPickPacket::decode).consumerMainThread(BotPickPacket::handle).add();
        CHANNEL.messageBuilder(OpenBotMenuPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenBotMenuPacket::encode).decoder(OpenBotMenuPacket::decode).consumerMainThread(OpenBotMenuPacket::handle).add();
        CHANNEL.messageBuilder(BotActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BotActionPacket::encode).decoder(BotActionPacket::decode).consumerMainThread(BotActionPacket::handle).add();
        CHANNEL.messageBuilder(OpenPartyMenuPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenPartyMenuPacket::encode).decoder(OpenPartyMenuPacket::decode).consumerMainThread(OpenPartyMenuPacket::handle).add();
        CHANNEL.messageBuilder(CollectionActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CollectionActionPacket::encode).decoder(CollectionActionPacket::decode).consumerMainThread(CollectionActionPacket::handle).add();
        CHANNEL.messageBuilder(BountyPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BountyPacket::encode).decoder(BountyPacket::decode).consumerMainThread(BountyPacket::handle).add();
        CHANNEL.messageBuilder(BountyClaimPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BountyClaimPacket::encode).decoder(BountyClaimPacket::decode).consumerMainThread(BountyClaimPacket::handle).add();
        CHANNEL.messageBuilder(OpenVrPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenVrPacket::encode).decoder(OpenVrPacket::decode).consumerMainThread(OpenVrPacket::handle).add();
        CHANNEL.messageBuilder(VrActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(VrActionPacket::encode).decoder(VrActionPacket::decode).consumerMainThread(VrActionPacket::handle).add();
        CHANNEL.messageBuilder(PetBarsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PetBarsPacket::encode).decoder(PetBarsPacket::decode).consumerMainThread(PetBarsPacket::handle).add();
        CHANNEL.messageBuilder(DemonStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DemonStatePacket::encode).decoder(DemonStatePacket::decode).consumerMainThread(DemonStatePacket::handle).add();
        CHANNEL.messageBuilder(CollectionPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CollectionPacket::encode).decoder(CollectionPacket::decode).consumerMainThread(CollectionPacket::handle).add();
        CHANNEL.messageBuilder(FxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FxPacket::encode).decoder(FxPacket::decode).consumerMainThread(FxPacket::handle).add();
        CHANNEL.messageBuilder(GovShopPacket.class, id++)
                .encoder(GovShopPacket::encode).decoder(GovShopPacket::decode).consumerMainThread(GovShopPacket::handle).add();
        CHANNEL.messageBuilder(TakenCharsPacket.class, id++)
                .encoder(TakenCharsPacket::encode).decoder(TakenCharsPacket::decode).consumerMainThread(TakenCharsPacket::handle).add();
        CHANNEL.messageBuilder(CharLevelsPacket.class, id++)
                .encoder(CharLevelsPacket::encode).decoder(CharLevelsPacket::decode).consumerMainThread(CharLevelsPacket::handle).add();
        CHANNEL.messageBuilder(ChangeFormPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ChangeFormPacket::encode).decoder(ChangeFormPacket::decode).consumerMainThread(ChangeFormPacket::handle).add();
        CHANNEL.messageBuilder(OpenDealerPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenDealerPacket::encode).decoder(OpenDealerPacket::decode).consumerMainThread(OpenDealerPacket::handle).add();
        CHANNEL.messageBuilder(DealerBuyPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DealerBuyPacket::encode).decoder(DealerBuyPacket::decode).consumerMainThread(DealerBuyPacket::handle).add();
        CHANNEL.messageBuilder(DataSensedPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DataSensedPacket::encode).decoder(DataSensedPacket::decode).consumerMainThread(DataSensedPacket::handle).add();
        CHANNEL.messageBuilder(BigHungerPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BigHungerPacket::encode).decoder(BigHungerPacket::decode).consumerMainThread(BigHungerPacket::handle).add();
        CHANNEL.messageBuilder(LunarStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(LunarStatePacket::encode).decoder(LunarStatePacket::decode).consumerMainThread(LunarStatePacket::handle).add();
        CHANNEL.messageBuilder(UltimaOutputPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(UltimaOutputPacket::encode).decoder(UltimaOutputPacket::decode).consumerMainThread(UltimaOutputPacket::handle).add();
        CHANNEL.messageBuilder(PhoneActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PhoneActionPacket::encode)
                .decoder(PhoneActionPacket::decode)
                .consumerMainThread(PhoneActionPacket::handle)
                .add();
        CHANNEL.messageBuilder(RequestPopupPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RequestPopupPacket::encode)
                .decoder(RequestPopupPacket::decode)
                .consumerMainThread(RequestPopupPacket::handle)
                .add();
        CHANNEL.messageBuilder(SelectCharacterPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SelectCharacterPacket::encode)
                .decoder(SelectCharacterPacket::decode)
                .consumerMainThread(SelectCharacterPacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncCharacterPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncCharacterPacket::encode)
                .decoder(SyncCharacterPacket::decode)
                .consumerMainThread(SyncCharacterPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenSelectScreenPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenSelectScreenPacket::encode)
                .decoder(OpenSelectScreenPacket::decode)
                .consumerMainThread(OpenSelectScreenPacket::handle)
                .add();
        CHANNEL.messageBuilder(UseSkillPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UseSkillPacket::encode)
                .decoder(UseSkillPacket::decode)
                .consumerMainThread(UseSkillPacket::handle)
                .add();
        CHANNEL.messageBuilder(SkillCooldownPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SkillCooldownPacket::encode)
                .decoder(SkillCooldownPacket::decode)
                .consumerMainThread(SkillCooldownPacket::handle)
                .add();
        CHANNEL.messageBuilder(SkillAnimPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SkillAnimPacket::encode)
                .decoder(SkillAnimPacket::decode)
                .consumerMainThread(SkillAnimPacket::handle)
                .add();
        CHANNEL.messageBuilder(KarmaSyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KarmaSyncPacket::encode)
                .decoder(KarmaSyncPacket::decode)
                .consumerMainThread(KarmaSyncPacket::handle)
                .add();
        CHANNEL.messageBuilder(SummonBladePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SummonBladePacket::encode)
                .decoder(SummonBladePacket::decode)
                .consumerMainThread(SummonBladePacket::handle)
                .add();
        CHANNEL.messageBuilder(RhalixHungerPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RhalixHungerPacket::encode)
                .decoder(RhalixHungerPacket::decode)
                .consumerMainThread(RhalixHungerPacket::handle)
                .add();
        CHANNEL.messageBuilder(PoisonStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PoisonStatePacket::encode)
                .decoder(PoisonStatePacket::decode)
                .consumerMainThread(PoisonStatePacket::handle)
                .add();
        CHANNEL.messageBuilder(DoubleJumpPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DoubleJumpPacket::encode)
                .decoder(DoubleJumpPacket::decode)
                .consumerMainThread(DoubleJumpPacket::handle)
                .add();
        CHANNEL.messageBuilder(DoubleJumpFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DoubleJumpFxPacket::encode)
                .decoder(DoubleJumpFxPacket::decode)
                .consumerMainThread(DoubleJumpFxPacket::handle)
                .add();
        CHANNEL.messageBuilder(StatLevelPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StatLevelPacket::encode)
                .decoder(StatLevelPacket::decode)
                .consumerMainThread(StatLevelPacket::handle)
                .add();
        CHANNEL.messageBuilder(KarmaSensePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(KarmaSensePacket::encode)
                .decoder(KarmaSensePacket::decode)
                .consumerMainThread(KarmaSensePacket::handle)
                .add();
        CHANNEL.messageBuilder(KarmaSensedPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KarmaSensedPacket::encode)
                .decoder(KarmaSensedPacket::decode)
                .consumerMainThread(KarmaSensedPacket::handle)
                .add();
        CHANNEL.messageBuilder(HekubladeFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(HekubladeFxPacket::encode)
                .decoder(HekubladeFxPacket::decode)
                .consumerMainThread(HekubladeFxPacket::handle)
                .add();
        CHANNEL.messageBuilder(NetsuPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(NetsuPacket::encode)
                .decoder(NetsuPacket::decode)
                .consumerMainThread(NetsuPacket::handle)
                .add();
        CHANNEL.messageBuilder(TrackTargetPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TrackTargetPacket::encode)
                .decoder(TrackTargetPacket::decode)
                .consumerMainThread(TrackTargetPacket::handle)
                .add();
        CHANNEL.messageBuilder(FlightSkillPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FlightSkillPacket::encode)
                .decoder(FlightSkillPacket::decode)
                .consumerMainThread(FlightSkillPacket::handle)
                .add();
        CHANNEL.messageBuilder(FoxSyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FoxSyncPacket::encode)
                .decoder(FoxSyncPacket::decode)
                .consumerMainThread(FoxSyncPacket::handle)
                .add();
        CHANNEL.messageBuilder(RenameFoxPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RenameFoxPacket::encode)
                .decoder(RenameFoxPacket::decode)
                .consumerMainThread(RenameFoxPacket::handle)
                .add();
        CHANNEL.messageBuilder(BackFoxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BackFoxPacket::encode)
                .decoder(BackFoxPacket::decode)
                .consumerMainThread(BackFoxPacket::handle)
                .add();
        CHANNEL.messageBuilder(FoxLevelPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FoxLevelPacket::encode)
                .decoder(FoxLevelPacket::decode)
                .consumerMainThread(FoxLevelPacket::handle)
                .add();
        CHANNEL.messageBuilder(AbsorbPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AbsorbPacket::encode)
                .decoder(AbsorbPacket::decode)
                .consumerMainThread(AbsorbPacket::handle)
                .add();
        CHANNEL.messageBuilder(FoxStatsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FoxStatsPacket::encode)
                .decoder(FoxStatsPacket::decode)
                .consumerMainThread(FoxStatsPacket::handle)
                .add();
        CHANNEL.messageBuilder(FoxSkinPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FoxSkinPacket::encode)
                .decoder(FoxSkinPacket::decode)
                .consumerMainThread(FoxSkinPacket::handle)
                .add();
        CHANNEL.messageBuilder(FoxFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FoxFxPacket::encode)
                .decoder(FoxFxPacket::decode)
                .consumerMainThread(FoxFxPacket::handle)
                .add();
        CHANNEL.messageBuilder(SetFoxSkinPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetFoxSkinPacket::encode)
                .decoder(SetFoxSkinPacket::decode)
                .consumerMainThread(SetFoxSkinPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenFoxBagPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(OpenFoxBagPacket::encode)
                .decoder(OpenFoxBagPacket::decode)
                .consumerMainThread(OpenFoxBagPacket::handle)
                .add();
        CHANNEL.messageBuilder(ToggleWingsPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleWingsPacket::encode)
                .decoder(ToggleWingsPacket::decode)
                .consumerMainThread(ToggleWingsPacket::handle)
                .add();
        CHANNEL.messageBuilder(WingsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WingsPacket::encode)
                .decoder(WingsPacket::decode)
                .consumerMainThread(WingsPacket::handle)
                .add();
        CHANNEL.messageBuilder(TornPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TornPacket::encode)
                .decoder(TornPacket::decode)
                .consumerMainThread(TornPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenNamePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenNamePacket::encode)
                .decoder(OpenNamePacket::decode)
                .consumerMainThread(OpenNamePacket::handle)
                .add();
        CHANNEL.messageBuilder(PartySyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PartySyncPacket::encode)
                .decoder(PartySyncPacket::decode)
                .consumerMainThread(PartySyncPacket::handle)
                .add();
        CHANNEL.messageBuilder(KnockoutPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KnockoutPacket::encode)
                .decoder(KnockoutPacket::decode)
                .consumerMainThread(KnockoutPacket::handle)
                .add();
        CHANNEL.messageBuilder(AplPacket.class, id++)
                .encoder(AplPacket::encode)
                .decoder(AplPacket::decode)
                .consumerMainThread(AplPacket::handle)
                .add();
        CHANNEL.messageBuilder(DuelFoePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DuelFoePacket::encode)
                .decoder(DuelFoePacket::decode)
                .consumerMainThread(DuelFoePacket::handle)
                .add();
        CHANNEL.messageBuilder(PlayerActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PlayerActionPacket::encode)
                .decoder(PlayerActionPacket::decode)
                .consumerMainThread(PlayerActionPacket::handle)
                .add();
        CHANNEL.messageBuilder(FlightHeightPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FlightHeightPacket::encode)
                .decoder(FlightHeightPacket::decode)
                .consumerMainThread(FlightHeightPacket::handle)
                .add();
        CHANNEL.messageBuilder(CharacterLevelPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CharacterLevelPacket::encode)
                .decoder(CharacterLevelPacket::decode)
                .consumerMainThread(CharacterLevelPacket::handle)
                .add();
        CHANNEL.messageBuilder(CorruptionPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CorruptionPacket::encode)
                .decoder(CorruptionPacket::decode)
                .consumerMainThread(CorruptionPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenWingPetPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenWingPetPacket::encode)
                .decoder(OpenWingPetPacket::decode)
                .consumerMainThread(OpenWingPetPacket::handle)
                .add();
        CHANNEL.messageBuilder(WingPetActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WingPetActionPacket::encode)
                .decoder(WingPetActionPacket::decode)
                .consumerMainThread(WingPetActionPacket::handle)
                .add();
        CHANNEL.messageBuilder(WingSkinPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WingSkinPacket::encode)
                .decoder(WingSkinPacket::decode)
                .consumerMainThread(WingSkinPacket::handle)
                .add();
        CHANNEL.messageBuilder(PlayerStatsRequestPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PlayerStatsRequestPacket::encode)
                .decoder(PlayerStatsRequestPacket::decode)
                .consumerMainThread(PlayerStatsRequestPacket::handle)
                .add();
        CHANNEL.messageBuilder(PlayerStatsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PlayerStatsPacket::encode)
                .decoder(PlayerStatsPacket::decode)
                .consumerMainThread(PlayerStatsPacket::handle)
                .add();
        CHANNEL.messageBuilder(BladeSwingPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BladeSwingPacket::encode)
                .decoder(BladeSwingPacket::decode)
                .consumerMainThread(BladeSwingPacket::handle)
                .add();
        CHANNEL.messageBuilder(MiningLevelPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MiningLevelPacket::encode)
                .decoder(MiningLevelPacket::decode)
                .consumerMainThread(MiningLevelPacket::handle)
                .add();
        CHANNEL.messageBuilder(FoxKingPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FoxKingPacket::encode)
                .decoder(FoxKingPacket::decode)
                .consumerMainThread(FoxKingPacket::handle)
                .add();
        CHANNEL.messageBuilder(FoxKingTogglePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FoxKingTogglePacket::encode)
                .decoder(FoxKingTogglePacket::decode)
                .consumerMainThread(FoxKingTogglePacket::handle)
                .add();
        CHANNEL.messageBuilder(SetOutfitPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetOutfitPacket::encode)
                .decoder(SetOutfitPacket::decode)
                .consumerMainThread(SetOutfitPacket::handle)
                .add();
        CHANNEL.messageBuilder(PoleGustPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PoleGustPacket::encode)
                .decoder(PoleGustPacket::decode)
                .consumerMainThread(PoleGustPacket::handle)
                .add();
        CHANNEL.messageBuilder(BladeChannelPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BladeChannelPacket::encode)
                .decoder(BladeChannelPacket::decode)
                .consumerMainThread(BladeChannelPacket::handle)
                .add();
        CHANNEL.messageBuilder(BladeChannelStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BladeChannelStatePacket::encode)
                .decoder(BladeChannelStatePacket::decode)
                .consumerMainThread(BladeChannelStatePacket::handle)
                .add();
        CHANNEL.messageBuilder(PetOwnerPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PetOwnerPacket::encode)
                .decoder(PetOwnerPacket::decode)
                .consumerMainThread(PetOwnerPacket::handle)
                .add();
        CHANNEL.messageBuilder(DarkJumpPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DarkJumpPacket::encode)
                .decoder(DarkJumpPacket::decode)
                .consumerMainThread(DarkJumpPacket::handle)
                .add();
        CHANNEL.messageBuilder(SkyOreSensedPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SkyOreSensedPacket::encode)
                .decoder(SkyOreSensedPacket::decode)
                .consumerMainThread(SkyOreSensedPacket::handle)
                .add();
        CHANNEL.messageBuilder(PullArrowPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PullArrowPacket::encode)
                .decoder(PullArrowPacket::decode)
                .consumerMainThread(PullArrowPacket::handle)
                .add();
        CHANNEL.messageBuilder(KarmaFocusPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KarmaFocusPacket::encode)
                .decoder(KarmaFocusPacket::decode)
                .consumerMainThread(KarmaFocusPacket::handle)
                .add();
        CHANNEL.messageBuilder(AerialComboPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AerialComboPacket::encode)
                .decoder(AerialComboPacket::decode)
                .consumerMainThread(AerialComboPacket::handle)
                .add();
        CHANNEL.messageBuilder(BladeReachPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BladeReachPacket::encode)
                .decoder(BladeReachPacket::decode)
                .consumerMainThread(BladeReachPacket::handle)
                .add();
        CHANNEL.messageBuilder(RealmKeyPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RealmKeyPacket::encode)
                .decoder(RealmKeyPacket::decode)
                .consumerMainThread(RealmKeyPacket::handle)
                .add();
        CHANNEL.messageBuilder(HoodTogglePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(HoodTogglePacket::encode)
                .decoder(HoodTogglePacket::decode)
                .consumerMainThread(HoodTogglePacket::handle)
                .add();
        CHANNEL.messageBuilder(HoodStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(HoodStatePacket::encode)
                .decoder(HoodStatePacket::decode)
                .consumerMainThread(HoodStatePacket::handle)
                .add();
        CHANNEL.messageBuilder(RopeThrowPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RopeThrowPacket::encode)
                .decoder(RopeThrowPacket::decode)
                .consumerMainThread(RopeThrowPacket::handle)
                .add();
        CHANNEL.messageBuilder(RopeLashPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RopeLashPacket::encode)
                .decoder(RopeLashPacket::decode)
                .consumerMainThread(RopeLashPacket::handle)
                .add();
        CHANNEL.messageBuilder(RopeFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RopeFxPacket::encode)
                .decoder(RopeFxPacket::decode)
                .consumerMainThread(RopeFxPacket::handle)
                .add();
        CHANNEL.messageBuilder(ComboStartPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ComboStartPacket::encode).decoder(ComboStartPacket::decode).consumerMainThread(ComboStartPacket::handle).add();
        CHANNEL.messageBuilder(ComboHitPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ComboHitPacket::encode).decoder(ComboHitPacket::decode).consumerMainThread(ComboHitPacket::handle).add();
        CHANNEL.messageBuilder(ComboSwingPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ComboSwingPacket::encode).decoder(ComboSwingPacket::decode).consumerMainThread(ComboSwingPacket::handle).add();
        CHANNEL.messageBuilder(PartyCardsPacket.class, id++)
                .encoder(PartyCardsPacket::encode).decoder(PartyCardsPacket::decode).consumerMainThread(PartyCardsPacket::handle).add();
        CHANNEL.messageBuilder(PetListPacket.class, id++)
                .encoder(PetListPacket::encode).decoder(PetListPacket::decode).consumerMainThread(PetListPacket::handle).add();
        CHANNEL.messageBuilder(PetActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PetActionPacket::encode).decoder(PetActionPacket::decode).consumerMainThread(PetActionPacket::handle).add();
        CHANNEL.messageBuilder(XenoMashPacket.class, id++)
                .encoder(XenoMashPacket::encode).decoder(XenoMashPacket::decode).consumerMainThread(XenoMashPacket::handle).add();
        CHANNEL.messageBuilder(XenoFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(XenoFxPacket::encode).decoder(XenoFxPacket::decode).consumerMainThread(XenoFxPacket::handle).add();
        CHANNEL.messageBuilder(XenoClashPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(XenoClashPacket::encode).decoder(XenoClashPacket::decode).consumerMainThread(XenoClashPacket::handle).add();
        CHANNEL.messageBuilder(XenoCounterPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(XenoCounterPacket::encode).decoder(XenoCounterPacket::decode).consumerMainThread(XenoCounterPacket::handle).add();
        CHANNEL.messageBuilder(XenoCutscenePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(XenoCutscenePacket::encode).decoder(XenoCutscenePacket::decode).consumerMainThread(XenoCutscenePacket::handle).add();
        CHANNEL.messageBuilder(GroundedPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(GroundedPacket::encode).decoder(GroundedPacket::decode).consumerMainThread(GroundedPacket::handle).add();
        CHANNEL.messageBuilder(KarmaLockPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KarmaLockPacket::encode).decoder(KarmaLockPacket::decode).consumerMainThread(KarmaLockPacket::handle).add();
        CHANNEL.messageBuilder(PopupPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PopupPacket::encode).decoder(PopupPacket::decode).consumerMainThread(PopupPacket::handle).add();
        CHANNEL.messageBuilder(MoneyPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MoneyPacket::encode).decoder(MoneyPacket::decode).consumerMainThread(MoneyPacket::handle).add();
        CHANNEL.messageBuilder(DefensePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DefensePacket::encode).decoder(DefensePacket::decode).consumerMainThread(DefensePacket::handle).add();
        CHANNEL.messageBuilder(DefenseActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DefenseActionPacket::encode).decoder(DefenseActionPacket::decode).consumerMainThread(DefenseActionPacket::handle).add();
        CHANNEL.messageBuilder(KhCrystalPacket.class, id++)
                .encoder(KhCrystalPacket::encode).decoder(KhCrystalPacket::decode).consumerMainThread(KhCrystalPacket::handle).add();
        CHANNEL.messageBuilder(AuraMarkPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AuraMarkPacket::encode).decoder(AuraMarkPacket::decode).consumerMainThread(AuraMarkPacket::handle).add();
        CHANNEL.messageBuilder(ScannerGlowPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ScannerGlowPacket::encode).decoder(ScannerGlowPacket::decode).consumerMainThread(ScannerGlowPacket::handle).add();
        CHANNEL.messageBuilder(RepPacket.class, id++)
                .encoder(RepPacket::encode).decoder(RepPacket::decode).consumerMainThread(RepPacket::handle).add();
        CHANNEL.messageBuilder(JourneyStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(JourneyStatePacket::encode).decoder(JourneyStatePacket::decode).consumerMainThread(JourneyStatePacket::handle).add();
        CHANNEL.messageBuilder(JourneyActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(JourneyActionPacket::encode).decoder(JourneyActionPacket::decode).consumerMainThread(JourneyActionPacket::handle).add();
        CHANNEL.messageBuilder(KarmaReadingPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KarmaReadingPacket::encode).decoder(KarmaReadingPacket::decode).consumerMainThread(KarmaReadingPacket::handle).add();
        CHANNEL.messageBuilder(YouStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(YouStatePacket::encode).decoder(YouStatePacket::decode).consumerMainThread(YouStatePacket::handle).add();
        CHANNEL.messageBuilder(YouSlotsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(YouSlotsPacket::encode).decoder(YouSlotsPacket::decode).consumerMainThread(YouSlotsPacket::handle).add();
        CHANNEL.messageBuilder(YouActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(YouActionPacket::encode).decoder(YouActionPacket::decode).consumerMainThread(YouActionPacket::handle).add();
        CHANNEL.messageBuilder(SkinFilePacket.class, id++)                                              // (both ways: uploads / requests, and the files)
                .encoder(SkinFilePacket::encode).decoder(SkinFilePacket::decode).consumerMainThread(SkinFilePacket::handle).add();
        CHANNEL.messageBuilder(BoostBagPacket.class, id++)                                              // (both ways: the bag's contents, and its buttons)
                .encoder(BoostBagPacket::encode).decoder(BoostBagPacket::decode).consumerMainThread(BoostBagPacket::handle).add();
        CHANNEL.messageBuilder(DmzRacePickPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DmzRacePickPacket::encode).decoder(DmzRacePickPacket::decode).consumerMainThread(DmzRacePickPacket::handle).add();
        CHANNEL.messageBuilder(MenuStatePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(MenuStatePacket::encode).decoder(MenuStatePacket::decode).consumerMainThread(MenuStatePacket::handle).add();
        CHANNEL.messageBuilder(MenuSeenPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MenuSeenPacket::encode).decoder(MenuSeenPacket::decode).consumerMainThread(MenuSeenPacket::handle).add();
        CHANNEL.messageBuilder(PartySwapPacket.class, id++)                     // (both ways: the toggle, and its state)
                .encoder(PartySwapPacket::encode).decoder(PartySwapPacket::decode).consumerMainThread(PartySwapPacket::handle).add();
        CHANNEL.messageBuilder(DmzFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DmzFxPacket::encode).decoder(DmzFxPacket::decode).consumerMainThread(DmzFxPacket::handle).add();
        CHANNEL.messageBuilder(KishiWarpPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(KishiWarpPacket::encode).decoder(KishiWarpPacket::decode).consumerMainThread(KishiWarpPacket::handle).add();
        CHANNEL.messageBuilder(KishiFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KishiFxPacket::encode).decoder(KishiFxPacket::decode).consumerMainThread(KishiFxPacket::handle).add();
        CHANNEL.messageBuilder(SkillLevelsPacket.class, id++)                   // (both ways: ability levels, and a tier upgrade)
                .encoder(SkillLevelsPacket::encode).decoder(SkillLevelsPacket::decode).consumerMainThread(SkillLevelsPacket::handle).add();
        CHANNEL.messageBuilder(BladeRideJumpPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BladeRideJumpPacket::encode).decoder(BladeRideJumpPacket::decode).consumerMainThread(BladeRideJumpPacket::handle).add();
        CHANNEL.messageBuilder(GunLevelPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(GunLevelPacket::encode).decoder(GunLevelPacket::decode).consumerMainThread(GunLevelPacket::handle).add();
        CHANNEL.messageBuilder(BotDmzPacket.class, id++)                        // (both ways: a bot's DragonMineZ menu)
                .encoder(BotDmzPacket::encode).decoder(BotDmzPacket::decode).consumerMainThread(BotDmzPacket::handle).add();
        CHANNEL.messageBuilder(PlayerOptionPacket.class, id++)                  // (both ways: Gravity Magnet / auto step-up on or off)
                .encoder(PlayerOptionPacket::encode).decoder(PlayerOptionPacket::decode).consumerMainThread(PlayerOptionPacket::handle).add();
        // weapon forms (Hekublade / Rhalix's wires: guns, tools, umbrella, whip and bind)
        CHANNEL.messageBuilder(WeaponFormsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WeaponFormsPacket::encode).decoder(WeaponFormsPacket::decode).consumerMainThread(WeaponFormsPacket::handle).add();
        CHANNEL.messageBuilder(FormPickPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FormPickPacket::encode).decoder(FormPickPacket::decode).consumerMainThread(FormPickPacket::handle).add();
        CHANNEL.messageBuilder(WireActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WireActionPacket::encode).decoder(WireActionPacket::decode).consumerMainThread(WireActionPacket::handle).add();
        CHANNEL.messageBuilder(WireFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WireFxPacket::encode).decoder(WireFxPacket::decode).consumerMainThread(WireFxPacket::handle).add();
        CHANNEL.messageBuilder(DmzWishPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (a bot summoned the dragon: its wish menu opens for you)
                .encoder(DmzWishPacket::encode).decoder(DmzWishPacket::decode).consumerMainThread(DmzWishPacket::handle).add();
        CHANNEL.messageBuilder(FoxMasteryPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FoxMasteryPacket::encode).decoder(FoxMasteryPacket::decode).consumerMainThread(FoxMasteryPacket::handle).add();
        CHANNEL.messageBuilder(ReviveWarpPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ReviveWarpPacket::encode).decoder(ReviveWarpPacket::decode).consumerMainThread(ReviveWarpPacket::handle).add();
        CHANNEL.messageBuilder(KarmaShieldPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KarmaShieldPacket::encode).decoder(KarmaShieldPacket::decode).consumerMainThread(KarmaShieldPacket::handle).add();
        CHANNEL.messageBuilder(PartyKiPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (DragonMineZ: party members' ki for the party HUD)
                .encoder(PartyKiPacket::encode).decoder(PartyKiPacket::decode).consumerMainThread(PartyKiPacket::handle).add();
        CHANNEL.messageBuilder(GunActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)   // (summoned guns: aim in / out, a shot)
                .encoder(GunActionPacket::encode).decoder(GunActionPacket::decode).consumerMainThread(GunActionPacket::handle).add();
        CHANNEL.messageBuilder(TowerLevelPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (your Tower Level, for the stats menu)
                .encoder(TowerLevelPacket::encode).decoder(TowerLevelPacket::decode).consumerMainThread(TowerLevelPacket::handle).add();
        CHANNEL.messageBuilder(CutsceneGuardPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (a hit on your cutscene's guard: Guard x/3)
                .encoder(CutsceneGuardPacket::encode).decoder(CutsceneGuardPacket::decode).consumerMainThread(CutsceneGuardPacket::handle).add();
        CHANNEL.messageBuilder(PartyHatsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (a bot party: hats and confetti)
                .encoder(PartyHatsPacket::encode).decoder(PartyHatsPacket::decode).consumerMainThread(PartyHatsPacket::handle).add();
        CHANNEL.messageBuilder(com.xenowarriors.mining.CoMinePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (mining together: helpers on your block)
                .encoder(com.xenowarriors.mining.CoMinePacket::encode).decoder(com.xenowarriors.mining.CoMinePacket::decode).consumerMainThread(com.xenowarriors.mining.CoMinePacket::handle).add();
        CHANNEL.messageBuilder(com.xenowarriors.compat.FusionLooks.FusionLookPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (a fused player's look)
                .encoder(com.xenowarriors.compat.FusionLooks.FusionLookPacket::encode).decoder(com.xenowarriors.compat.FusionLooks.FusionLookPacket::decode).consumerMainThread(com.xenowarriors.compat.FusionLooks.FusionLookPacket::handle).add();
        CHANNEL.messageBuilder(com.xenowarriors.vehicle.BikeFirePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)   // (Technica's bike guns)
                .encoder(com.xenowarriors.vehicle.BikeFirePacket::encode).decoder(com.xenowarriors.vehicle.BikeFirePacket::decode).consumerMainThread(com.xenowarriors.vehicle.BikeFirePacket::handle).add();
        CHANNEL.messageBuilder(ScentPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (Kaeru's scent picker and trail)
                .encoder(ScentPacket::encode).decoder(ScentPacket::decode).consumerMainThread(ScentPacket::handle).add();
        CHANNEL.messageBuilder(TogglesPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (toggle wheel, Passives / R+L Click tabs)
                .encoder(TogglesPacket::encode).decoder(TogglesPacket::decode).consumerMainThread(TogglesPacket::handle).add();
        CHANNEL.messageBuilder(RpsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (a bot's rock, paper, scissors challenge at a party)
                .encoder(RpsPacket::encode).decoder(RpsPacket::decode).consumerMainThread(RpsPacket::handle).add();
        CHANNEL.messageBuilder(RpsPickPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RpsPickPacket::encode).decoder(RpsPickPacket::decode).consumerMainThread(RpsPickPacket::handle).add();
        CHANNEL.messageBuilder(C2Packet.class, id++)
                .encoder(C2Packet::encode).decoder(C2Packet::decode).consumerMainThread(C2Packet::handle).add();
        CHANNEL.messageBuilder(ToggleActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleActionPacket::encode).decoder(ToggleActionPacket::decode).consumerMainThread(ToggleActionPacket::handle).add();
        CHANNEL.messageBuilder(BusyCharsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (character select: who's busy off duty)
                .encoder(BusyCharsPacket::encode).decoder(BusyCharsPacket::decode).consumerMainThread(BusyCharsPacket::handle).add();
        CHANNEL.messageBuilder(PhoneTeamPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (the phone's Teammates page)
                .encoder(PhoneTeamPacket::encode).decoder(PhoneTeamPacket::decode).consumerMainThread(PhoneTeamPacket::handle).add();
        CHANNEL.messageBuilder(NcStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (the new characters' forms / Hidden Will)
                .encoder(NcStatePacket::encode).decoder(NcStatePacket::decode).consumerMainThread(NcStatePacket::handle).add();
        CHANNEL.messageBuilder(StoryStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (story mode)
                .encoder(StoryStatePacket::encode).decoder(StoryStatePacket::decode).consumerMainThread(StoryStatePacket::handle).add();
        CHANNEL.messageBuilder(StoryDialoguePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StoryDialoguePacket::encode).decoder(StoryDialoguePacket::decode).consumerMainThread(StoryDialoguePacket::handle).add();
        CHANNEL.messageBuilder(StoryActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(StoryActionPacket::encode).decoder(StoryActionPacket::decode).consumerMainThread(StoryActionPacket::handle).add();
        CHANNEL.messageBuilder(UltShowPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(UltShowPacket::encode).decoder(UltShowPacket::decode).consumerMainThread(UltShowPacket::handle).add();
        CHANNEL.messageBuilder(NpcParkourPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(NpcParkourPacket::encode).decoder(NpcParkourPacket::decode).consumerMainThread(NpcParkourPacket::handle).add();
        CHANNEL.messageBuilder(ReviveAnimPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ReviveAnimPacket::encode).decoder(ReviveAnimPacket::decode).consumerMainThread(ReviveAnimPacket::handle).add();
        CHANNEL.messageBuilder(DodgeAnimPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DodgeAnimPacket::encode).decoder(DodgeAnimPacket::decode).consumerMainThread(DodgeAnimPacket::handle).add();
        CHANNEL.messageBuilder(GuardStatePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GuardStatePacket::encode).decoder(GuardStatePacket::decode).consumerMainThread(GuardStatePacket::handle).add();
        CHANNEL.messageBuilder(PartyGamePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PartyGamePacket::encode).decoder(PartyGamePacket::decode).consumerMainThread(PartyGamePacket::handle).add();
        CHANNEL.messageBuilder(PartyGameResultPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PartyGameResultPacket::encode).decoder(PartyGameResultPacket::decode).consumerMainThread(PartyGameResultPacket::handle).add();
        CHANNEL.messageBuilder(BeatboxFansPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BeatboxFansPacket::encode).decoder(BeatboxFansPacket::decode).consumerMainThread(BeatboxFansPacket::handle).add();
        CHANNEL.messageBuilder(KarmaNoticedPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KarmaNoticedPacket::encode).decoder(KarmaNoticedPacket::decode).consumerMainThread(KarmaNoticedPacket::handle).add();
        CHANNEL.messageBuilder(RequestsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (the phone's Requests app)
                .encoder(RequestsPacket::encode).decoder(RequestsPacket::decode).consumerMainThread(RequestsPacket::handle).add();
        CHANNEL.messageBuilder(RequestActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RequestActionPacket::encode).decoder(RequestActionPacket::decode).consumerMainThread(RequestActionPacket::handle).add();
        CHANNEL.messageBuilder(SenzuPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (eating a Senzu Bean instead of going down)
                .encoder(SenzuPacket::encode).decoder(SenzuPacket::decode).consumerMainThread(SenzuPacket::handle).add();
        CHANNEL.messageBuilder(DbSlotsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (Dragon Ball techniques in your skill slots)
                .encoder(DbSlotsPacket::encode).decoder(DbSlotsPacket::decode).consumerMainThread(DbSlotsPacket::handle).add();
        CHANNEL.messageBuilder(DbSlotPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DbSlotPacket::encode).decoder(DbSlotPacket::decode).consumerMainThread(DbSlotPacket::handle).add();
        CHANNEL.messageBuilder(SkillDamagePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)   // (how much your skills really hit for)
                .encoder(SkillDamagePacket::encode).decoder(SkillDamagePacket::decode).consumerMainThread(SkillDamagePacket::handle).add();
        CHANNEL.messageBuilder(PhoneSettingsPacket.class, id++)                // (the phone's Settings app: both ways)
                .encoder(PhoneSettingsPacket::encode).decoder(PhoneSettingsPacket::decode).consumerMainThread(PhoneSettingsPacket::handle).add();
        CHANNEL.messageBuilder(DarkModePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)    // (Mikiko's Dark mode: state and heart rate)
                .encoder(DarkModePacket::encode).decoder(DarkModePacket::decode).consumerMainThread(DarkModePacket::handle).add();
        CHANNEL.messageBuilder(PhoneSidesPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PhoneSidesPacket::encode).decoder(PhoneSidesPacket::decode).consumerMainThread(PhoneSidesPacket::handle).add();
        CHANNEL.messageBuilder(ShopPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ShopPacket::encode).decoder(ShopPacket::decode).consumerMainThread(ShopPacket::handle).add();
        CHANNEL.messageBuilder(ShopActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ShopActionPacket::encode).decoder(ShopActionPacket::decode).consumerMainThread(ShopActionPacket::handle).add();
        CHANNEL.messageBuilder(RhythmStartPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RhythmStartPacket::encode).decoder(RhythmStartPacket::decode).consumerMainThread(RhythmStartPacket::handle).add();
        CHANNEL.messageBuilder(RhythmResultPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RhythmResultPacket::encode).decoder(RhythmResultPacket::decode).consumerMainThread(RhythmResultPacket::handle).add();
        CHANNEL.messageBuilder(DeskStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DeskStatePacket::encode).decoder(DeskStatePacket::decode).consumerMainThread(DeskStatePacket::handle).add();
        CHANNEL.messageBuilder(DeskActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DeskActionPacket::encode).decoder(DeskActionPacket::decode).consumerMainThread(DeskActionPacket::handle).add();
        CHANNEL.messageBuilder(KfStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KfStatePacket::encode).decoder(KfStatePacket::decode).consumerMainThread(KfStatePacket::handle).add();
        CHANNEL.messageBuilder(BoundsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BoundsPacket::encode).decoder(BoundsPacket::decode).consumerMainThread(BoundsPacket::handle).add();
        CHANNEL.messageBuilder(BasesPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BasesPacket::encode).decoder(BasesPacket::decode).consumerMainThread(BasesPacket::handle).add();
        CHANNEL.messageBuilder(TitleCardPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TitleCardPacket::encode).decoder(TitleCardPacket::decode).consumerMainThread(TitleCardPacket::handle).add();
        CHANNEL.messageBuilder(RhythmNotePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RhythmNotePacket::encode).decoder(RhythmNotePacket::decode).consumerMainThread(RhythmNotePacket::handle).add();
        CHANNEL.messageBuilder(PhoneAppPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PhoneAppPacket::encode).decoder(PhoneAppPacket::decode).consumerMainThread(PhoneAppPacket::handle).add();
        CHANNEL.messageBuilder(PvpMenuPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PvpMenuPacket::encode).decoder(PvpMenuPacket::decode).consumerMainThread(PvpMenuPacket::handle).add();
        CHANNEL.messageBuilder(PvpChoicePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PvpChoicePacket::encode).decoder(PvpChoicePacket::decode).consumerMainThread(PvpChoicePacket::handle).add();
        CHANNEL.messageBuilder(PvpArmPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PvpArmPacket::encode).decoder(PvpArmPacket::decode).consumerMainThread(PvpArmPacket::handle).add();
        CHANNEL.messageBuilder(PhoneDataPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PhoneDataPacket::encode).decoder(PhoneDataPacket::decode).consumerMainThread(PhoneDataPacket::handle).add();
        CHANNEL.messageBuilder(RhythmSkullPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RhythmSkullPacket::encode).decoder(RhythmSkullPacket::decode).consumerMainThread(RhythmSkullPacket::handle).add();
        CHANNEL.messageBuilder(RhythmTeamPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RhythmTeamPacket::encode).decoder(RhythmTeamPacket::decode).consumerMainThread(RhythmTeamPacket::handle).add();
        CHANNEL.messageBuilder(UnoStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(UnoStatePacket::encode).decoder(UnoStatePacket::decode).consumerMainThread(UnoStatePacket::handle).add();
        CHANNEL.messageBuilder(UnoActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UnoActionPacket::encode).decoder(UnoActionPacket::decode).consumerMainThread(UnoActionPacket::handle).add();
        CHANNEL.messageBuilder(MissionLoadPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MissionLoadPacket::encode).decoder(MissionLoadPacket::decode).consumerMainThread(MissionLoadPacket::handle).add();
        CHANNEL.messageBuilder(RaidGlowPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RaidGlowPacket::encode).decoder(RaidGlowPacket::decode).consumerMainThread(RaidGlowPacket::handle).add();
        CHANNEL.messageBuilder(TitleCardSkipPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TitleCardSkipPacket::encode).decoder(TitleCardSkipPacket::decode).consumerMainThread(TitleCardSkipPacket::handle).add();
        CHANNEL.messageBuilder(AirChasePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AirChasePacket::encode).decoder(AirChasePacket::decode).consumerMainThread(AirChasePacket::handle).add();
        CHANNEL.messageBuilder(KarmaTracerPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KarmaTracerPacket::encode).decoder(KarmaTracerPacket::decode).consumerMainThread(KarmaTracerPacket::handle).add();
        CHANNEL.messageBuilder(KkPathPacket.class, id++)
                .encoder(KkPathPacket::encode).decoder(KkPathPacket::decode).consumerMainThread(KkPathPacket::handle).add();
        CHANNEL.messageBuilder(KkBotDrivePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KkBotDrivePacket::encode).decoder(KkBotDrivePacket::decode).consumerMainThread(KkBotDrivePacket::handle).add();
        CHANNEL.messageBuilder(DiscoTrainingPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DiscoTrainingPacket::encode).decoder(DiscoTrainingPacket::decode).consumerMainThread(DiscoTrainingPacket::handle).add();
        CHANNEL.messageBuilder(YouDmzLookPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(YouDmzLookPacket::encode).decoder(YouDmzLookPacket::decode).consumerMainThread(YouDmzLookPacket::handle).add();
        CHANNEL.messageBuilder(ElementFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ElementFxPacket::encode).decoder(ElementFxPacket::decode).consumerMainThread(ElementFxPacket::handle).add();
    }

    /** (Tests) messages this client has sent. */
    public static int sent;

    public static void sendToServer(Object msg) {
        // (no connection - leaving a world, the integrated server gone after a crash: nothing to send to; it used to crash the game)
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient() && !ClientConn.connected()) return;
        sent++;
        CHANNEL.sendToServer(msg);
    }

    /** Whether the client has a connection to a server right now (kept apart so a dedicated server never loads Minecraft's client class). */
    private static final class ClientConn {
        static boolean connected() { return net.minecraft.client.Minecraft.getInstance().getConnection() != null; }
    }

    public static void sendToPlayer(Object msg, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendToTrackingAndSelf(Object msg, ServerPlayer player) {
        if (player instanceof net.minecraftforge.common.util.FakePlayer) {          // a bot's stand-in skill player: what it sends goes to those who see the bot
            com.xenowarriors.bot.PartyBotEntity bot = com.xenowarriors.bot.PartyBots.botOf(player);
            if (bot != null) {
                if (msg instanceof SkillAnimPacket s && s.entityId() == player.getId()) { msg = new SkillAnimPacket(bot.getId(), s.anim(), s.airborne()); com.xenowarriors.bot.PartyBots.animSent(bot); }
                final Object m = msg;
                CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> bot), m);
                return;
            }
        }
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), msg);
    }

    public static void sendToTrackingEntityAndSelf(Object msg, net.minecraft.world.entity.Entity e) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> e), msg);
    }
}
