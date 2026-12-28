package net.parkabird.changedsynergy.npc;

import net.ltxprogrammer.changed.entity.*;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.init.ChangedGameRules;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ai.*;
import net.parkabird.changedsynergy.compat.PermanentTransfurService;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.origin.NativeOriginService;

/** Reversible rites retain human identity; permanent consent adopts a native body. */
@Mod.EventBusSubscriber(modid="changed_synergy")
public final class NpcRites {
    private static CompoundTag data(ServerPlayer player){return CampMembershipData.get(player.server).player(player.getUUID());}
    public static boolean reversible(ServerPlayer player){return !data(player).getString("ReversibleForm").isEmpty();}
    public static String reversibleSource(ChangedEntity npc) {
        if (npc == null) return "";
        if (CampDialogue.chief(npc)) return "camp:" + StoryNpcService.homeKey(npc);
        var profile = StoryNpcService.profile(npc);
        return profile == null ? "" : "npc:" + profile.id();
    }
    public static boolean reversibleFromCamp(ServerPlayer player, String homeKey) {
        if (!reversible(player) || homeKey == null || homeKey.isEmpty()) return false;
        String src = data(player).getString("ReversibleSource");
        return src.isEmpty() || src.equals("camp:" + homeKey);
    }
    // A legacy save may lack the source, but never infer a loan from species alone.
    static boolean matchesLoan(CompoundTag saved, String current, boolean temporary, String source) {
        if (!matchesForm(saved, current, temporary)) return false;
        String from = saved.getString("ReversibleSource");
        return from.isEmpty() || from.equals(source);
    }

    private static boolean matchesForm(CompoundTag saved, String current, boolean temporary) {
        return !temporary && !current.isEmpty() && current.equals(saved.getString("ReversibleForm"));
    }

    // Both Burrow chiefs can undo the same camp's rite.
    static boolean canDiscussReturn(ChangedEntity npc, ServerPlayer player) {
        var current = ProcessTransfur.getPlayerTransfurVariant(player);
        String home = StoryNpcService.homeKey(npc);
        return current != null && !home.isEmpty() && matchesLoan(data(player),
                current.getParent().getFormId().toString(), current.isTemporaryFromSuit(), "camp:" + home);
    }

    public static boolean isBorrowingFrom(ChangedEntity npc, ServerPlayer player) {
        if (npc == null || player == null) return false;
        var form = ProcessTransfur.getPlayerTransfurVariant(player);
        return form != null && form.getParent() == npc.getSelfVariant()
                && matchesLoan(data(player), form.getParent().getFormId().toString(),
                        form.isTemporaryFromSuit(), reversibleSource(npc))
                && !TrueTransfurCompat.blocksReversal(player);
    }

    /** Recheck at the moment of reversal. Form and membership can change during the hold. */
    public static boolean canReleaseLoan(ChangedEntity npc, ServerPlayer player) {
        if (!CampDialogue.chief(npc)) return isBorrowingFrom(npc, player);
        return CampMembershipService.member(npc, player) && canDiscussReturn(npc, player)
                && !TrueTransfurCompat.blocksReversal(player);
    }

    public static void clearReversibleForm(ServerPlayer player) {
        data(player).remove("ReversibleForm");
        data(player).remove("ReversibleSource");
        PermanentTransfurService.setTrueTransfurBackend(player, false);
        CampMembershipData.get(player.server).setDirty();
    }
    public static void revertReversibleForm(ServerPlayer player) {
        var form = ProcessTransfur.getPlayerTransfurVariant(player);
        if (form == null || !matchesForm(data(player), form.getParent().getFormId().toString(), form.isTemporaryFromSuit())
                || TrueTransfurCompat.blocksReversal(player)
                || InvoluntaryTransfurNegotiation.sharingSubjectBody(player)) return;
        InvoluntaryTransfurNegotiation.applyPlayerReversal(player, false);
        clearReversibleForm(player);
    }
    public static boolean beginRiteReversal(ChangedEntity npc, ServerPlayer player) {
        if (!reversible(player) || !npc.isAlive() || !player.isAlive()) return false;
        if (TrueTransfurCompat.blocksReversal(player)) {
            net.parkabird.changedsynergy.dialogue.NpcDialogue.trigger(npc, player, net.parkabird.changedsynergy.dialogue.NpcDialogue.Cue.BOND_REVERSE_UNSAFE);
            return false;
        }
        return InvoluntaryTransfurNegotiation.beginRiteReleaseHold(npc, player);
    }
    /** Legacy marker only; new permanent rites use NativeOriginData. */
    public static boolean permanent(ServerPlayer player){return !data(player).getString("PermanentForm").isEmpty();}
    public static boolean canCopy(ChangedEntity npc,ServerPlayer player) {
        return player.isAlive()&&!player.isSpectator()&&!ProcessTransfur.isPlayerTransfurred(player)
                &&!NativeOriginService.isNative(player)&&!NativeOriginService.pending(player)&&!TakeoverService.active(player)
                &&!TrueTransfurCompat.isInstinctShell(player)&&!permanent(player)&&npc.getSelfVariant()!=null;
    }
    public static boolean supportsPermanent() {
        return PermanentTransfurService.supportsPermanent();
    }
    public static boolean apply(ChangedEntity npc,ServerPlayer player,boolean irreversible) {
        if(!canCopy(npc,player)||irreversible&&!supportsPermanent())return false;
        if(irreversible) {
            if(!PermanentTransfurService.applyPermanentTransfur(player,npc.getSelfVariant(),npc,TransfurCause.GRAB_REPLICATE,false))return false;
            CreaturePersonality.rewardVoluntaryTransfur(npc,player);
            net.parkabird.changedsynergy.advancement.SynergyAdvancements.grant(player,net.parkabird.changedsynergy.advancement.SynergyAdvancements.VOLUNTARY_TRANSFUR);
            ChangedSounds.broadcastSound(player,npc.getSelfVariant().sound,1F,1F);
            return true;
        }
        var store=CampMembershipData.get(player.server);var previous=data(player).copy();String form=npc.getSelfVariant().getFormId().toString();
        try {
            var context=TransfurContext.npcLatexHazard(npc,TransfurCause.GRAB_REPLICATE);
            float progress=player.level().getGameRules().getBoolean(ChangedGameRules.RULE_DO_TRANSFUR_ANIMATION)?0F:1F;
            data(player).putString("ReversibleForm",form);
            String source = reversibleSource(npc);
            if (!source.isEmpty()) data(player).putString("ReversibleSource", source);
            else data(player).remove("ReversibleSource");
            var instance=ProcessTransfur.setPlayerTransfurVariant(player,npc.getSelfVariant(),context,progress);
            if(instance==null||instance.getParent()!=npc.getSelfVariant())throw new IllegalStateException("Ritual form was rejected");
            instance.willSurviveTransfur=true;instance.setTemporaryForSuit(false);
            if (AreaZeroSubject.isSubject(npc)
                    && instance.getChangedEntity() instanceof net.ltxprogrammer.changed.entity.beast.CustomLatexEntity custom) {
                custom.setRawFormFlags(0);
                net.ltxprogrammer.changed.Changed.PACKET_HANDLER.send(
                        net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                        net.ltxprogrammer.changed.network.packet.SyncTransfurPacket.Builder.of(player));
            }
            if(!PermanentTransfurService.setTrueTransfurBackend(player,false))throw new IllegalStateException("TT did not accept reversal permission");
            InvoluntaryTransfurNegotiation.abandonForVoluntaryBond(player);
            CreaturePersonality.rewardVoluntaryTransfur(npc,player);
            net.parkabird.changedsynergy.advancement.SynergyAdvancements.grant(player,net.parkabird.changedsynergy.advancement.SynergyAdvancements.VOLUNTARY_TRANSFUR);
            store.setDirty();
            ChangedSounds.broadcastSound(player,npc.getSelfVariant().sound,1F,1F);
            return true;
        }catch(RuntimeException e) {
            net.parkabird.changedsynergy.ChangedSynergyMod.LOGGER.warn("NPC ritual rolled back for {}",player.getUUID(),e);
            data(player).remove("PermanentForm");data(player).putString("ReversibleForm",form);PermanentTransfurService.setTrueTransfurBackend(player,false);
            ProcessTransfur.removePlayerTransfurVariant(player);store.players.put(player.getUUID(),previous);store.setDirty();return false;
        }
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer player)||player.tickCount%20!=0)return;
        var data=data(player);var form=ProcessTransfur.getPlayerTransfurVariant(player);
        if (InvoluntaryTransfurNegotiation.sharingSubjectBody(player)) return;
        if(!data.getString("ReversibleForm").isEmpty()&&(form==null||!form.isTemporaryFromSuit()&&!form.getParent().getFormId().toString().equals(data.getString("ReversibleForm")))) {
            if(form==null)PermanentTransfurService.setTrueTransfurBackend(player,false);
            data.remove("ReversibleForm");data.remove("ReversibleSource");CampMembershipData.get(player.server).setDirty();
        }
        migratePermanent(player);
    }
    /** Consume the old second body record once; subsequent recovery belongs to Native Origin. */
    public static void migratePermanent(ServerPlayer player) {
        if(!permanent(player))return;
        var saved=data(player);var registry=net.ltxprogrammer.changed.init.ChangedRegistry.TRANSFUR_VARIANT.get();
        if(!NativeOriginService.isNative(player)) {
            var current=ProcessTransfur.getPlayerTransfurVariant(player);
            String currentId=current!=null&&!current.isTemporaryFromSuit()?current.getParent().getFormId().toString()
                    :saved.getString("PermanentCurrentForm");
            var id=net.minecraft.resources.ResourceLocation.tryParse(saved.getString("PermanentForm"));
            var original=id==null?null:registry.getValue(id);
            if(original==null) {
                id=net.minecraft.resources.ResourceLocation.tryParse(currentId);
                original=id==null?null:registry.getValue(id);
            }
            if(original==null)return;
            NativeOriginService.adoptNativeBody(player,original);
            id=net.minecraft.resources.ResourceLocation.tryParse(currentId);
            if(id!=null&&registry.getValue(id)!=null)NativeOriginService.identity(player).current=currentId;
        }
        saved.remove("PermanentForm");saved.remove("PermanentCurrentForm");
        CampMembershipData.get(player.server).setDirty();
    }
}
