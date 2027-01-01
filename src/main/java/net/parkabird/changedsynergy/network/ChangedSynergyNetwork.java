package net.parkabird.changedsynergy.network;

import java.util.Optional;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ChangedSynergyNetwork {
    private static final String PROTOCOL = "73";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(ChangedSynergyMod.MOD_ID, "network"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static boolean registered;

    private ChangedSynergyNetwork() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        CHANNEL.registerMessage(51, BreakawayBandPacket.Trigger.class, BreakawayBandPacket.Trigger::encode,
                BreakawayBandPacket.Trigger::decode, BreakawayBandPacket.Trigger::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(52, BreakawayBandPacket.class, BreakawayBandPacket::encode,
                BreakawayBandPacket::decode, BreakawayBandPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(50, FireflyGlowStatePacket.class, FireflyGlowStatePacket::encode,
                FireflyGlowStatePacket::decode, FireflyGlowStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(48, WhiteLatexPillarGrabStatePacket.class, WhiteLatexPillarGrabStatePacket::encode,
                WhiteLatexPillarGrabStatePacket::decode, WhiteLatexPillarGrabStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(49, WhiteLatexPillarGrabInputPacket.class, WhiteLatexPillarGrabInputPacket::encode,
                WhiteLatexPillarGrabInputPacket::decode, WhiteLatexPillarGrabInputPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(46, PlayerOutpostBuildStatePacket.class, PlayerOutpostBuildStatePacket::encode,
                PlayerOutpostBuildStatePacket::decode, PlayerOutpostBuildStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(47, PlayerOutpostBuildActionPacket.class, PlayerOutpostBuildActionPacket::encode,
                PlayerOutpostBuildActionPacket::decode, PlayerOutpostBuildActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(44, StoryNpcStatePacket.class, StoryNpcStatePacket::encode,
                StoryNpcStatePacket::decode, StoryNpcStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(45, StoryNpcActionPacket.class, StoryNpcActionPacket::encode,
                StoryNpcActionPacket::decode, StoryNpcActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(43, ClothingStylePacket.class, ClothingStylePacket::encode,
                ClothingStylePacket::decode, ClothingStylePacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(42, MuntjacJumpInputPacket.class, MuntjacJumpInputPacket::encode,
                MuntjacJumpInputPacket::decode, MuntjacJumpInputPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(40, PlayerHugActionPacket.class, PlayerHugActionPacket::encode,
                PlayerHugActionPacket::decode, PlayerHugActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(41, PlayerHugStatePacket.class, PlayerHugStatePacket::encode,
                PlayerHugStatePacket::decode, PlayerHugStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(38, CompanionSeatInputPacket.class, CompanionSeatInputPacket::encode,
                CompanionSeatInputPacket::decode, CompanionSeatInputPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(39, CompanionSeatStatePacket.class, CompanionSeatStatePacket::encode,
                CompanionSeatStatePacket::decode, CompanionSeatStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(36, ChasePlayInputPacket.class, ChasePlayInputPacket::encode,
                ChasePlayInputPacket::decode, ChasePlayInputPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(37, ChasePlayStatePacket.class, ChasePlayStatePacket::encode,
                ChasePlayStatePacket::decode, ChasePlayStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(35, SilkMothWingFlapPacket.class, SilkMothWingFlapPacket::encode,
                SilkMothWingFlapPacket::decode, SilkMothWingFlapPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(34, NativeRoleplayStatePacket.class, NativeRoleplayStatePacket::encode,
                NativeRoleplayStatePacket::decode, NativeRoleplayStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(33, ServerConfigSnapshotPacket.class, ServerConfigSnapshotPacket::encode,
                ServerConfigSnapshotPacket::decode, ServerConfigSnapshotPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(32, PlayerBodyPacket.class, PlayerBodyPacket::encode,
                PlayerBodyPacket::decode, PlayerBodyPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(31, HypnosisTapPacket.class, HypnosisTapPacket::encode,
                HypnosisTapPacket::decode, HypnosisTapPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(30, NativeOriginPolicyPacket.class, NativeOriginPolicyPacket::encode,
                NativeOriginPolicyPacket::decode, NativeOriginPolicyPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(28, NativeOriginStatePacket.class, NativeOriginStatePacket::encode,
                NativeOriginStatePacket::decode, NativeOriginStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(29, NativeOriginChoosePacket.class, NativeOriginChoosePacket::encode,
                NativeOriginChoosePacket::decode, NativeOriginChoosePacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(
                0,
                TransfurVisualPacket.class,
                TransfurVisualPacket::encode,
                TransfurVisualPacket::decode,
                TransfurVisualPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                1,
                FriendlySuitSyncPacket.class,
                FriendlySuitSyncPacket::encode,
                FriendlySuitSyncPacket::decode,
                FriendlySuitSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                2,
                GrabQteSyncPacket.class,
                GrabQteSyncPacket::encode,
                GrabQteSyncPacket::decode,
                GrabQteSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                4,
                NativePetReassimilatePacket.class,
                NativePetReassimilatePacket::encode,
                NativePetReassimilatePacket::decode,
                NativePetReassimilatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(
                5,
                HypnosisQteSyncPacket.class,
                HypnosisQteSyncPacket::encode,
                HypnosisQteSyncPacket::decode,
                HypnosisQteSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                7,
                EmoteTransitionPacket.class,
                EmoteTransitionPacket::encode,
                EmoteTransitionPacket::decode,
                EmoteTransitionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                8,
                TelepathyDialoguePacket.class,
                TelepathyDialoguePacket::encode,
                TelepathyDialoguePacket::decode,
                TelepathyDialoguePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                9,
                TerritorySyncPacket.class,
                TerritorySyncPacket::encode,
                TerritorySyncPacket::decode,
                TerritorySyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                11,
                FriendlySocialHugSyncPacket.class,
                FriendlySocialHugSyncPacket::encode,
                FriendlySocialHugSyncPacket::decode,
                FriendlySocialHugSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(
                13,
                WhiteHiveTargetsPacket.class,
                WhiteHiveTargetsPacket::encode,
                WhiteHiveTargetsPacket::decode,
                WhiteHiveTargetsPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                14,
                PlayerRelationshipOpenPacket.class,
                PlayerRelationshipOpenPacket::encode,
                PlayerRelationshipOpenPacket::decode,
                PlayerRelationshipOpenPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(
                15,
                ScoutTargetPacket.class,
                ScoutTargetPacket::encode,
                ScoutTargetPacket::decode,
                ScoutTargetPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                16,
                AbsorptionNegotiationStatePacket.class,
                AbsorptionNegotiationStatePacket::encode,
                AbsorptionNegotiationStatePacket::decode,
                AbsorptionNegotiationStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                17,
                OpenAbsorptionNegotiationPacket.class,
                OpenAbsorptionNegotiationPacket::encode,
                OpenAbsorptionNegotiationPacket::decode,
                OpenAbsorptionNegotiationPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(
                18,
                PatAnimationPacket.class,
                PatAnimationPacket::encode,
                PatAnimationPacket::decode,
                PatAnimationPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                19,
                PatAnimationControlPacket.class,
                PatAnimationControlPacket::encode,
                PatAnimationControlPacket::decode,
                PatAnimationControlPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(
                20,
                TakeoverStatePacket.class,
                TakeoverStatePacket::encode,
                TakeoverStatePacket::decode,
                TakeoverStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                21,
                TakeoverActionPacket.class,
                TakeoverActionPacket::encode,
                TakeoverActionPacket::decode,
                TakeoverActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(
                22,
                ExoskeletonMotionPacket.class,
                ExoskeletonMotionPacket::encode,
                ExoskeletonMotionPacket::decode,
                ExoskeletonMotionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                23,
                PerformanceSnapshotPacket.class,
                PerformanceSnapshotPacket::encode,
                PerformanceSnapshotPacket::decode,
                PerformanceSnapshotPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                24,
                MergedPlayerIdentityPacket.class,
                MergedPlayerIdentityPacket::encode,
                MergedPlayerIdentityPacket::decode,
                MergedPlayerIdentityPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                26,
                PatAnimationSpeedPacket.class,
                PatAnimationSpeedPacket::encode,
                PatAnimationSpeedPacket::decode,
                PatAnimationSpeedPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(
                27,
                RevivalGrabAbilityPacket.class,
                RevivalGrabAbilityPacket::encode,
                RevivalGrabAbilityPacket::decode,
                RevivalGrabAbilityPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
