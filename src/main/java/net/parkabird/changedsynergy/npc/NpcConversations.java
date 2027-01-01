package net.parkabird.changedsynergy.npc;

import java.util.*;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.parkabird.changedsynergy.ai.*;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.network.*;

/** One server-owned conversation per speaker; clients only submit visible choice IDs. */
public final class NpcConversations {
    private static final Map<UUID,Session> sessions=new HashMap<>();
    private static final class Session {
        final UUID nonce=UUID.randomUUID();final ChangedEntity npc;final ServerPlayer player;final NpcDefinitions.Profile profile;
        String node="root";int line,revision;
        final Map<String,NpcDefinitions.Choice> shown = new HashMap<>();
        String request="",pendingMode="",pendingNext="",pendingHome="";net.minecraft.world.item.ItemStack offered=net.minecraft.world.item.ItemStack.EMPTY;
        CompoundTag state=new CompoundTag();
        Session(ChangedEntity npc,ServerPlayer player,NpcDefinitions.Profile profile){this.npc=npc;this.player=player;this.profile=profile;}
    }
    public static boolean holds(ChangedEntity npc){return sessions.values().stream().anyMatch(s->s.npc==npc);}
    public static boolean talking(ServerPlayer player){return sessions.containsKey(player.getUUID());}
    public static ServerPlayer listener(ChangedEntity npc){return sessions.values().stream().filter(s->s.npc==npc).map(s->s.player).findFirst().orElse(null);}
    public static boolean canOpen(ChangedEntity npc){var profile=StoryNpcService.profile(npc);return profile!=null?profile.dialogue():CampLifeService.mainCamp(npc);}
    private static NpcDefinitions.Node node(Session s){
        if (s.profile != null && s.profile.chief()
                && (s.node.equals("explain_form") || s.node.equals("confirm_permanent") || s.node.equals("camp_reverse_rite"))) {
            var explanation = s.profile.nodes().get("explain_form");
            if (explanation != null) {
                if (CampMembershipService.member(s.npc, s.player) && NpcRites.canDiscussReturn(s.npc, s.player))
                    return CampDialogue.node(s.npc, s.player, "camp_reverse_rite", s.request, s.offered, false);
                var response = CampDialogue.formResponse(s.npc, s.player, explanation);
                if (response != null) return response;
                if (s.node.equals("camp_reverse_rite")) return explanation;
            }
        }
        if(s.node.startsWith("camp_"))return CampDialogue.node(s.npc,s.player,s.node,s.request,s.offered,!s.pendingMode.isEmpty());
        if(s.node.startsWith("quest_"))return StoryQuestService.buildVirtualNode(s.npc,s.player,s.node);
        if(!StoryNpcService.isNpc(s.npc)&&(!CampLifeService.atHome(s.npc)||!net.parkabird.changedsynergy.dialogue.NpcDialogue.canUnderstand(s.npc,s.player)))return CampDialogue.node(s.npc,s.player,"camp_resident",s.request,s.offered,false);
        if(s.profile==null)return CampDialogue.node(s.npc,s.player,"camp_resident",s.request,s.offered,false);
        var original=s.profile.nodes().get(s.node);if(original==null)original=s.profile.nodes().get("root");
        boolean rootOrReturn = s.node.equals("root") || s.node.equals("return");
        boolean hasQuests = !s.profile.quests().isEmpty() && rootOrReturn;
        boolean hasCampMenu = CampLifeService.mainCamp(s.npc) && (Set.of("root","return","membership").contains(s.node)||s.node.equals(CampDialogue.residentRoot(s.npc,s.player)));
        if(!hasQuests && !hasCampMenu)return original;
        var choices=new ArrayList<>(original.choices());
        if(hasQuests) StoryQuestService.injectQuestChoices(s.npc,s.player,s.profile,choices);
        if(hasCampMenu){
            choices.add(CampDialogue.entry());
            if(s.node.equals("membership")&&CampMembershipService.member(s.npc,s.player))
                choices.add(NpcRites.canDiscussReturn(s.npc,s.player)?CampDialogue.reverseEntry():CampDialogue.formEntry());
        }
        return new NpcDefinitions.Node(original.lines(),List.copyOf(choices));
    }
    public static void open(ChangedEntity npc,ServerPlayer player) {
        if(!canOpen(npc))return;
        if (StoryNpcService.pendingTransfer(npc)) {
            player.displayClientMessage(Component.translatable("npc.changed_synergy.busy"), true);
            return;
        }
        if (AreaZeroSubject.isSubject(npc) && !AreaZeroSubject.unlocked(npc)) {
            player.displayClientMessage(Component.translatable("npc.changed_synergy.area_zero_x112.locked"), true);
            return;
        }
        var profile=StoryNpcService.profile(npc);boolean ordinary=profile==null;if(ordinary)profile=CampLifeService.profile(npc);if(profile==null&&!CampLifeService.mainCamp(npc))return;
        if(holds(npc)){player.displayClientMessage(Component.translatable("npc.changed_synergy.busy"),true);return;}
        var session=new Session(npc,player,profile);if(!valid(session))return;
        if(ordinary)session.node=CampDialogue.residentRoot(npc,player);
        else if(StigerTailorService.isStigerTailor(npc))session.node=StigerTailorService.resolveEntryNode(npc,player);
        else if (profile.nodes().containsKey("return") && seen(session).getBoolean(greetingKey(session))) session.node = "return";
        close(player);player.closeContainer();sessions.put(player.getUUID(),session);
        if(!ordinary)NetherEncounterService.markMet(profile,player);
        CampLifeService.register(npc);CampLifeService.rememberStores(npc);CampApproachGoal.dismiss(player);
        CreaturePersonality.rememberEncounter(npc,player);CreaturePeerInteractionService.cancel(npc);StoryNpcService.installConversationGoal(npc);npc.getNavigation().stop();npc.setDeltaMovement(0,npc.getDeltaMovement().y,0);send(session);
    }
    private static boolean valid(Session s) {
        var body=TrueTransfurCompat.interactionBody(s.player);
        return s.npc.isAlive()&&!s.npc.isRemoved()&&PlayerControlLocks.canInteract(s.player)
                &&s.npc.level()==body.level()&&s.npc.distanceToSqr(body)<=64&&s.npc.hasLineOfSight(body)
                &&s.npc.getTarget()==null&&!s.npc.isSleeping()
                &&!s.player.isSleeping()
                &&!(s.player.getLastHurtByMob()!=null&&s.player.tickCount-s.player.getLastHurtByMobTimestamp()<100)
                &&!(s.player.getLastHurtMob()!=null&&s.player.tickCount-s.player.getLastHurtMobTimestamp()<100)
                &&net.ltxprogrammer.changed.ability.GrabEntityAbility.getGrabber(s.player)==null
                &&net.ltxprogrammer.changed.ability.GrabEntityAbility.getGrabberSafe(s.npc).isEmpty()
                &&!CreatureGrabService.isGrabberBusy(s.npc);
    }
    public static void action(ServerPlayer player,UUID nonce,int revision,String choice) {
        var s=sessions.get(player.getUUID());if(s==null||!s.nonce.equals(nonce))return;
        if(choice.equals("cancel")){
            var mandatory=mandatoryTransfurChoice(s,node(s));
            if(mandatory!=null&&s.npc.isAlive()&&!s.npc.isRemoved()&&s.player.isAlive()&&!s.player.isSpectator()
                    &&s.npc.level()==s.player.level()&&s.npc.distanceToSqr(s.player)<=64.0D&&PlayerControlLocks.canInteract(s.player)){
                if(NetherEncounterService.isWarpedResident(s.npc)&&mandatoryMode(mandatory.effect())!=null&&!node(s).choices().contains(mandatory)){
                    String punchline="nether_forced_suit".equals(mandatory.effect())
                            ?"npc.changed_synergy.inverted_crib_resident.forced_suit.0.0"
                            :"npc.changed_synergy.inverted_crib_resident.punitive_takeover.0.0";
                    player.displayClientMessage(Component.translatable(punchline),false);
                }
                executeMandatoryChoice(s,player,mandatory);
                return;
            }
            close(player);return;
        }
        if(s.revision!=revision)return;
        if(!valid(s)){close(player);return;}
        var node=node(s);
        int last = visiblePassages(s, node).size() - 1;
        if(choice.equals("advance")) {
            if (s.line < last) s.line++;
        }else {
            var selected = s.shown.get(choice);
            if (s.line != last || selected == null || !node.choices().contains(selected) || !available(selected,s)) {
                send(s);
                return;
            }
            if(selected.effect().equals("close")){complete(s);close(player);return;}
            if(selected.effect().equals("reverse_rite")){complete(s);close(player);player.closeContainer();NpcRites.beginRiteReversal(s.npc,player);return;}
            if (selected.effect().startsWith("x112_")) {
                if (!AreaZeroSubject.isSubject(s.npc) || !AreaZeroSubject.unlocked(s.npc)) { close(player); return; }
                complete(s);
                close(player);
                player.closeContainer();
                boolean started = switch (selected.effect()) {
                    case "x112_borrow" -> available("x112_can_borrow", s)
                            && StigerTailorService.startSequence(s.npc, player, StigerTailorService.SequenceMode.BORROW_SHAPE);
                    case "x112_share" -> available("x112_can_share", s)
                            && StigerTailorService.startSequence(s.npc, player, StigerTailorService.SequenceMode.PLAYER_CONTROL_ABSORB);
                    case "x112_reverse" -> available("x112_can_reverse", s) && NpcRites.beginRiteReversal(s.npc, player);
                    default -> false;
                };
                if (!started) AreaZeroSubject.failed(player);
                return;
            }
            if(executeMandatoryChoice(s,player,selected))return;
            if(selected.effect().equals("stiger_hug")){complete(s);close(player);player.closeContainer();StigerTailorService.startSequence(s.npc,player,StigerTailorService.SequenceMode.HUG_TO_TAKEOVER);return;}
            if(Set.of("join","reversible","permanent").contains(selected.effect())){
                String home=CampMembershipService.membership(player).getString("HomeKey");
                if(!home.isEmpty()&&!home.equals(StoryNpcService.homeKey(s.npc))){
                    if(!CampMembershipService.canJoin(s.npc,player))return;
                    s.pendingMode=selected.effect();s.pendingNext=selected.next();s.pendingHome=home;s.node="camp_transfer";s.line=0;send(s);return;
                }
            }
            boolean success=switch(selected.effect()) {
                case "join","reversible","permanent" -> CampMembershipService.join(s.npc,player,selected.effect());
                case "leave" -> {CampMembershipService.leave(player);yield true;}
                case "camp_donate" -> CampLifeService.deliver(s.npc,player,s.offered,Integer.parseInt(selected.id().substring("camp_give_".length())),"");
                case "camp_deliver" -> {var r=CampLifeService.request(s.npc,s.request);yield r!=null&&CampLifeService.deliver(s.npc,player,s.offered,r.getInt("Count"),s.request);}
                case "camp_watch" -> CampLifeService.finishWatch(s.npc,player,s.request);
                case "camp_meal" -> CampApproachGoal.shareMeal(s.npc,player);
                case "camp_outfit" -> CampLifeService.claimOutfit(s.npc,player);
                case "camp_transfer" -> !s.pendingMode.isEmpty()&&s.pendingHome.equals(CampMembershipService.membership(player).getString("HomeKey"))&&CampMembershipService.join(s.npc,player,s.pendingMode);
                case "camp_cancel_transfer" -> {s.pendingMode="";s.pendingNext="";s.pendingHome="";yield true;}
                case "stiger_select_order" -> selected.id().startsWith("order_")
                        && StigerTailorService.selectOrder(s.npc,player,selected.id().substring("order_".length()));
                case "stiger_accept_order" -> StigerTailorService.acceptSelectedOrder(s.npc,player);
                case "stiger_deliver_order" -> StigerTailorService.deliverActiveOrder(s.npc,player);
                case "crimson_borrow" -> NetherEncounterService.applyCrimsonBorrow(s.npc,player);
                case "crimson_reverse" -> NetherEncounterService.applyCrimsonReverse(s.npc,player);
                default -> applyCustomEffect(selected.effect(), s, player);
            };
            if(!success){s.node=selected.effect().equals("camp_watch")?"camp_watch_wait":selected.effect().equals("camp_outfit")?"camp_outfit_changed":selected.effect().startsWith("camp_")?"camp_changed":"root";s.line=0;send(s);return;}
            complete(s);
            s.node=selected.effect().equals("camp_transfer")?s.pendingNext:selected.effect().equals("camp_watch")?"camp_watch_thanks":selected.next();s.line=0;
            if(selected.effect().equals("camp_transfer")){s.pendingMode="";s.pendingNext="";s.pendingHome="";}
            if(selected.id().startsWith("camp_req_"))s.request=selected.id().substring(9);
            if(s.node.equals("camp_donate")||s.node.equals("camp_request"))s.offered=player.getMainHandItem().copy();
        }
        send(s);
    }
    private static StigerTailorService.SequenceMode mandatoryMode(String effect) {
        return switch(effect) {
            case "stiger_fatal_absorb","stiger_fatal_absorb_pitfall_reward" -> StigerTailorService.SequenceMode.FATAL_ABSORB;
            case "stiger_player_control_absorb","nether_forced_suit" -> StigerTailorService.SequenceMode.PLAYER_CONTROL_ABSORB;
            case "stiger_friendly_takeover" -> StigerTailorService.SequenceMode.FRIENDLY_TAKEOVER;
            case "stiger_willing_tf" -> StigerTailorService.SequenceMode.WILLING_TRANSFUR;
            case "nether_punitive_takeover" -> StigerTailorService.SequenceMode.PUNITIVE_TAKEOVER;
            default -> null;
        };
    }
    private static NpcDefinitions.Choice mandatoryTransfurChoice(Session s,NpcDefinitions.Node node) {
        if(node==null)return null;
        NpcDefinitions.Choice only=null;
        for(var c:node.choices()){
            if(!available(c,s))continue;
            if(only!=null)return null;
            only=c;
        }
        if(only==null)return null;
        if(mandatoryMode(only.effect())!=null)return only;
        if(s.profile!=null&&!only.next().equals(s.node)){
            var nextNode=s.profile.nodes().get(only.next());
            if(nextNode!=null){
                NpcDefinitions.Choice nextOnly=null;
                for(var nc:nextNode.choices()){
                    if(!available(nc,s))continue;
                    if(nextOnly!=null)return null;
                    nextOnly=nc;
                }
                if(nextOnly!=null&&mandatoryMode(nextOnly.effect())!=null)return nextOnly;
            }
        }
        return null;
    }
    private static boolean executeMandatoryChoice(Session s,ServerPlayer player,NpcDefinitions.Choice selected) {
        var mode=mandatoryMode(selected.effect());
        if(mode==null)return false;
        if (StructureResidentGoal.migrating(s.npc)) {
            close(player);
            player.displayClientMessage(Component.translatable("message.changed_synergy.move.travelling"), false);
            return true;
        }
        String orderId="stiger_fatal_absorb_pitfall_reward".equals(selected.effect())
                ? StigerTailorService.selectedOrderId(s.npc,player) : null;
        complete(s);close(player);player.closeContainer();
        if("nether_forced_suit".equals(selected.effect())){
            NetherEncounterService.startForcedSuit(s.npc,player);
            return true;
        }
        if("nether_punitive_takeover".equals(selected.effect())){
            NetherEncounterService.startPunitiveTakeover(s.npc,player);
            return true;
        }
        StigerTailorService.startSequence(s.npc,player,mode,orderId);
        return true;
    }
    private static List<List<NpcDefinitions.Line>> visiblePassages(Session s,NpcDefinitions.Node node) {
        boolean understand=TelepathyService.enabled()&&(ProcessTransfur.isPlayerTransfurred(s.player)||TelepathyService.canUnderstand(s.player));
        var passages=new ArrayList<List<NpcDefinitions.Line>>();
        for(var line:node.lines()) {
            if(!available(line.condition(),s)||line.channel().equals("mental")&&!understand)continue;
            // A thought belongs beside the preceding spoken line, not behind another click.
            if(passages.isEmpty()||!line.channel().equals("mental"))passages.add(new ArrayList<>());
            passages.get(passages.size()-1).add(line);
        }
        return passages;
    }
    private static String spiderForm(ServerPlayer player) {
        var form = CampDialogue.currentForm(player);
        if (form instanceof net.parkabird.changedsynergy.entity.LatexSpidtaur) return "spidtaur";
        if (form instanceof net.ltxprogrammer.changed.entity.beast.LatexStiger) return "stiger";
        return "";
    }

    // Only profiles with a dedicated first encounter remember that form separately.
    private static String greetingKey(Session s) {
        var root = s.profile.nodes().get("root");
        for (var line : root.lines()) {
            String condition = line.condition();
            if (("stiger".equals(condition) || "spidtaur".equals(condition)) && available(condition, s))
                return "root." + condition;
        }
        return "root";
    }

    private static boolean available(String condition,Session s) {
        if (StructureResidentGoal.migrating(s.npc) && (condition.startsWith("x112_can_")
                || condition.startsWith("crimson_can_"))) return false;
        return switch(condition) {
            case "always" -> true;
            case "chief" -> CampDialogue.chief(s.npc);
            case "x112_can_borrow" -> AreaZeroSubject.isSubject(s.npc) && NpcRites.canCopy(s.npc, s.player)
                    && !InvoluntaryTransfurNegotiation.hasAbsorptionClaim(s.player);
            case "x112_can_reverse" -> AreaZeroSubject.isSubject(s.npc) && NpcRites.isBorrowingFrom(s.npc, s.player)
                    && !InvoluntaryTransfurNegotiation.hasAbsorptionClaim(s.player);
            case "x112_can_share" -> AreaZeroSubject.canShare(s.npc, s.player);
            case "crimson_can_borrow" -> NetherEncounterService.canBorrowCrimsonForm(s.npc, s.player);
            case "crimson_can_reverse" -> NetherEncounterService.canReverseCrimsonForm(s.npc, s.player);
            case "can_join" -> CampMembershipService.canJoin(s.npc,s.player);
            case "cannot_join" -> !CampMembershipService.canJoin(s.npc,s.player);
            case "member" -> CampMembershipService.member(s.npc,s.player);
            case "can_reversible" -> CampMembershipService.canJoin(s.npc,s.player)&&NpcRites.canCopy(s.npc,s.player);
            case "can_permanent" -> CampMembershipService.canJoin(s.npc,s.player)&&NpcRites.canCopy(s.npc,s.player)&&NpcRites.supportsPermanent();
            case "understands" -> TelepathyService.enabled()&&(ProcessTransfur.isPlayerTransfurred(s.player)||TelepathyService.canUnderstand(s.player));
            case "stranger" -> !CampMembershipService.member(s.npc,s.player);
            case "human" -> !ProcessTransfur.isPlayerTransfurred(s.player)&&TrueTransfurCompat.interactionBody(s.player)==s.player;
            case "transformed" -> ProcessTransfur.isPlayerTransfurred(s.player)||TrueTransfurCompat.interactionBody(s.player)!=s.player;
            case "stiger", "spidtaur" -> condition.equals(spiderForm(s.player));
            case "other_transformed" -> available("transformed",s) && spiderForm(s.player).isEmpty();
            case "day" -> s.npc.level().isDay();
            case "night_human" -> !s.npc.level().isDay()&&available("human",s);
            case "night_transformed" -> !s.npc.level().isDay()&&available("transformed",s);
            case "human_join" -> available("human",s)&&CampMembershipService.canJoin(s.npc,s.player);
            case "transformed_join" -> available("transformed",s)&&CampMembershipService.canJoin(s.npc,s.player);
            case "hardcore" -> StigerTailorService.isHardcore(s.player);
            case "not_hardcore" -> !StigerTailorService.isHardcore(s.player);
            case "high_familiarity" -> StigerTailorService.isHighFamiliarity(s.npc,s.player);
            case "low_familiarity" -> !StigerTailorService.isHighFamiliarity(s.npc,s.player);
            case "high_familiarity_human" -> StigerTailorService.isHighFamiliarity(s.npc,s.player)&&available("human",s);
            case "low_familiarity_human" -> !StigerTailorService.isHighFamiliarity(s.npc,s.player)&&available("human",s);
            case "high_familiarity_not_hardcore" -> StigerTailorService.isHighFamiliarity(s.npc,s.player)&&!StigerTailorService.isHardcore(s.player);
            case "low_familiarity_not_hardcore" -> !StigerTailorService.isHighFamiliarity(s.npc,s.player)&&!StigerTailorService.isHardcore(s.player);
            case "stiger_has_order" -> StigerTailorService.hasActiveOrder(s.npc,s.player);
            case "stiger_can_deliver" -> StigerTailorService.canDeliverActiveOrder(s.npc,s.player);
            case "stiger_has_earned_outfits" -> StigerTailorService.hasAnyEarnedOutfit(s.player);
            case "stiger_no_earned_outfits" -> !StigerTailorService.hasAnyEarnedOutfit(s.player);
            default -> evaluateCustomCondition(condition, s);
        };
    }

    private static boolean evaluateCustomCondition(String condition, Session s) {
        if (condition.startsWith("clue:") || condition.startsWith("flag:")) {
            return StoryClueService.hasFlag(s.player, condition);
        }
        if (condition.startsWith("!clue:") || condition.startsWith("!flag:")) {
            return !StoryClueService.hasFlag(s.player, condition.substring(1));
        }
        if (condition.startsWith("quest_available:")) {
            return StoryQuestService.isAvailable(s.player, condition.substring(16));
        }
        if (condition.startsWith("quest_active:")) {
            return StoryQuestService.isActive(s.player, condition.substring(13));
        }
        if (condition.startsWith("quest_ready:")) {
            return StoryQuestService.isReadyToComplete(s.player, condition.substring(12));
        }
        if (condition.startsWith("quest_completed:")) {
            return StoryQuestService.isCompleted(s.player, condition.substring(16));
        }
        if (condition.startsWith("advancement:")) {
            return StoryQuestService.hasAdvancement(s.player, condition.substring(12));
        }
        if (condition.startsWith("has_item:")) {
            var spec = NpcDefinitions.parseItemAndCount(condition.substring(9), 2304);
            return spec != null && StoryQuestService.countItem(s.player, spec.itemId()) >= spec.count();
        }
        if (condition.startsWith("stiger_earned:")) {
            return StigerTailorService.hasEarnedOutfit(s.player, condition.substring("stiger_earned:".length()));
        }
        if (condition.startsWith("met:")) {
            return NetherEncounterService.hasMet(s.player, condition.substring(4));
        }
        return false;
    }

    private static boolean applyCustomEffect(String effect, Session s, ServerPlayer player) {
        if (effect.startsWith("set_flag:")) {
            StoryClueService.unlock(player, effect.substring(9));
            return true;
        }
        if (effect.startsWith("clear_flag:")) {
            StoryClueService.revoke(player, effect.substring(11));
            return true;
        }
        if (effect.startsWith("start_quest:")) {
            return StoryQuestService.startQuest(player, effect.substring(12));
        }
        if (effect.startsWith("complete_quest:")) {
            return StoryQuestService.completeQuest(player, s.npc, effect.substring(15));
        }
        if (effect.startsWith("give_item:")) {
            var spec = NpcDefinitions.parseItemAndCount(effect.substring(10), 64);
            return spec != null && StoryQuestService.giveItem(player, spec.itemId(), spec.count());
        }
        if (effect.startsWith("take_item:")) {
            var spec = NpcDefinitions.parseItemAndCount(effect.substring(10), 64);
            return spec != null && StoryQuestService.takeItem(player, spec.itemId(), spec.count());
        }
        return true;
    }

    // Dynamic quest IDs can exceed the action packet budget. Aliases live for one revision.
    static String wireId(String id, int index) {
        return id.length() > 64 || id.startsWith("#") || id.equals("advance") || id.equals("cancel")
                ? "#" + index : id;
    }

    private static void send(Session s) {
        var node=node(s);var lines=visiblePassages(s,node);
        if(lines.isEmpty()){close(s.player);return;}
        s.line=Math.min(s.line,lines.size()-1);
        var state=new CompoundTag();state.putUUID("Session",s.nonce);state.putInt("Revision",++s.revision);state.putInt("Entity",s.npc.getId());
        String customTitle = s.profile != null && !s.profile.name().isEmpty()
                ? s.profile.name()
                : (s.profile != null && StoryNpcService.isNpc(s.npc) ? "npc." + s.profile.id().replace(':', '.') + ".title" : s.npc.getType().getDescriptionId());
        state.putString("Name",Component.Serializer.toJson(s.npc.getDisplayName()));state.putString("Title",customTitle);
        state.putString("Profile",s.profile==null?"":s.profile.id());state.putString("Node",s.node);
        state.putBoolean("Chief",CampDialogue.chief(s.npc)||CampLifeService.mainCamp(s.npc));state.putInt("Trust",CampMembershipService.score(s.npc,s.player));
        boolean organic=LatexSocialMemory.isOrganic(s.npc)||!s.npc.getType().is(net.ltxprogrammer.changed.init.ChangedTags.EntityTypes.LATEX);
        state.putBoolean("Organic",organic);
        if(s.npc.getSelfVariant()!=null){var colors=s.npc.getSelfVariant().getColors();state.putInt("Background",colors.getFirst().toInt());state.putInt("Foreground",colors.getSecond().toInt());}
        if(s.profile!=null&&s.profile.backgroundColor()>=0)state.putInt("Background",s.profile.backgroundColor());
        if(s.profile!=null&&s.profile.foregroundColor()>=0)state.putInt("Foreground",s.profile.foregroundColor());
        state.putBoolean("Last",s.line==lines.size()-1);state.putInt("Line",s.line);state.putInt("Lines",lines.size());
        var parts=new ListTag();
        for(var line:lines.get(s.line))for(int i=0;i<line.parts().size();i++) {
            var p=line.parts().get(i);var part=new CompoundTag();
            part.putString("Text",p.text());part.putString("Channel",line.channel());part.putBoolean("Break",i==0&&!parts.isEmpty());
            part.putBoolean("Beat",p.beat());
            part.putString("Effect",p.effect());part.putInt("Pause",p.pause());part.putString("Emotion",p.emotion());part.putFloat("Speed",p.speed());part.putFloat("Intensity",p.intensity());parts.add(part);
            part.put("Arguments",CampDialogue.arguments(p.text(),"",s.npc,s.player,s.request,s.offered));
        }
        state.put("Parts",parts);
        var choices=new ListTag();
        s.shown.clear();
        if(s.line==lines.size()-1)for(var c:node.choices())if(available(c,s)){
            var choice=new CompoundTag();
            String id = wireId(c.id(), choices.size());
            s.shown.put(id, c);
            choice.putString("Id",id);
            choice.putString("Text",c.text());
            choice.put("Arguments", c.text().startsWith("npc.changed_synergy.quest.choice.")
                    ? StoryQuestService.questChoiceArguments(c.id())
                    : CampDialogue.arguments(c.text(),c.id(),s.npc,s.player,s.request,s.offered));
            choices.add(choice);
        }
        state.put("Choices",choices);
        ChangedSynergyNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(()->s.player),new StoryNpcStatePacket(state));
        s.state=state.copy();
    }
    public static CompoundTag state(ServerPlayer player){var session=sessions.get(player.getUUID());return session==null?new CompoundTag():session.state.copy();}
    private static CompoundTag progressOwner(Session s) {
        var store = StoryNpcData.get(s.player.server);
        if (s.profile != null && s.profile.sharedProgress()) {
            return store.sharedProfile(s.profile.id());
        }
        return store.records.get(StoryNpcService.key(s.npc));
    }

    private static CompoundTag seen(Session s) {
        var owner = progressOwner(s);
        return owner == null ? new CompoundTag() : owner.getCompound("Progress").getCompound(s.player.getStringUUID());
    }

    private static void complete(Session s) {
        var owner = progressOwner(s);
        if (owner == null) return;
        var progress = owner.getCompound("Progress");
        String id = s.player.getStringUUID();
        var seen = progress.getCompound(id);
        String key = "root".equals(s.node) && s.profile != null ? greetingKey(s) : s.node;
        if (seen.getBoolean(key)) return;
        seen.putBoolean(key, true);
        seen.putBoolean(s.node, true);
        progress.put(id, seen);
        owner.put("Progress", progress);
        StoryNpcData.get(s.player.server).setDirty();
    }

    private static boolean available(NpcDefinitions.Choice choice,Session s) {
        return available(choice.condition(), s)
                && (choice.requires().isEmpty() || choice.requires().stream().allMatch(seen(s)::getBoolean));
    }
    public static void close(ServerPlayer player){var old=sessions.remove(player.getUUID());if(old!=null){StigerTailorService.markTalked(old.npc,player);ChangedSynergyNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new StoryNpcStatePacket(new CompoundTag()));}}
    public static void tick(MinecraftServer server) {
        if(server.overworld().getGameTime()%10!=0)return;
        CampApproachGoal.reap(server);
        for(var s:new ArrayList<>(sessions.values()))if(server.getPlayerList().getPlayer(s.player.getUUID())!=s.player||!valid(s)
                ||(s.profile==null?!CampLifeService.mainCamp(s.npc):NpcDefinitions.get(s.profile.id())!=s.profile))close(s.player);
    }
    public static void clear(){sessions.clear();CampApproachGoal.clear();}
}
