package net.parkabird.changedsynergy.client;

import java.util.List;
import java.util.UUID;
import net.ltxprogrammer.changed.Changed;
import net.ltxprogrammer.changed.client.gui.AbstractRadialScreen;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.util.Color3;
import net.ltxprogrammer.changed.util.SingleRunnable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.network.TakeoverActionPacket;
import net.parkabird.changedsynergy.network.TakeoverStatePacket;

/** Body-control choices presented through Changed's native radial-wheel language. */
public final class TakeoverScreen extends AbstractRadialScreen<TakeoverScreen.TakeoverMenu> {
    private static final Action BORROW = icon(TakeoverActionPacket.REQUEST_CONTROL, "idea");
    private static final Action ESCAPE = icon(TakeoverActionPacket.START_STRUGGLE, "deny");
    private static final Action NEGOTIATE = icon(TakeoverActionPacket.NEGOTIATE, "idea");
    private static final Action RETURN = icon(TakeoverActionPacket.RETURN_CONTROL, "pause");
    private static final Action SURRENDER = icon(TakeoverActionPacket.SURRENDER, "sleepy");
    private static final Action ATONE = icon(TakeoverActionPacket.ATONE, "heart");
    private final UUID session;
    private List<Action> actions;
    private boolean escapeConfirmationPending;

    public TakeoverScreen() {
        this(new TakeoverMenu(), Minecraft.getInstance().player.getInventory(),
                TakeoverClientState.current());
    }

    private TakeoverScreen(TakeoverMenu menu, Inventory inventory, TakeoverStatePacket state) {
        super(menu, inventory, TakeoverClientState.text("title"),
                colors(state).background(), colors(state).foreground(), center(state, inventory.player));
        session = state == null ? null : state.sessionId();
        actions = actions(state);
    }

    private static List<Action> actions(TakeoverStatePacket state) {
        var result = new java.util.ArrayList<Action>();
        if (state == null) return List.of();
        if (state.phase() == TakeoverStatePacket.BORROWED) result.add(RETURN);
        else {
            if (state.kind() == TakeoverStatePacket.NORMAL
                    && ServerConfigClient.value(net.parkabird.changedsynergy.ChangedSynergyConfig.COMMON.takeoverBorrow)) result.add(BORROW);
            if ((state.kind() == TakeoverStatePacket.NORMAL || state.kind() == TakeoverStatePacket.INSTINCT)
                    && ServerConfigClient.value(net.parkabird.changedsynergy.ChangedSynergyConfig.COMMON.takeoverEscape)) result.add(ESCAPE);
        }
        if ((state.kind() == TakeoverStatePacket.NORMAL || state.kind() == TakeoverStatePacket.INSTINCT) && state.negotiationEnabled()) result.add(NEGOTIATE);
        if (state.kind() == TakeoverStatePacket.NORMAL && state.atonementAllowed()) result.add(ATONE);
        if (state.kind() == TakeoverStatePacket.NORMAL && state.surrenderAllowed()) result.add(SURRENDER);
        return List.copyOf(result);
    }

    private static Action icon(int action, String emote) {
        return new Action(action, ResourceLocation.fromNamespaceAndPath(ChangedSynergyMod.MOD_ID,
                "textures/gui/radial/icons/emote/" + emote + "_gray.png"));
    }

    private static LivingEntity center(TakeoverStatePacket state, Player fallback) {
        if (state != null && fallback.level() != null
                && fallback.level().getEntity(state.carrierId()) instanceof LivingEntity living) return living;
        return fallback;
    }

    private static ColorScheme colors(TakeoverStatePacket state) {
        var player = Minecraft.getInstance().player;
        if (state != null && player != null && player.level() != null
                && player.level().getEntity(state.carrierId()) instanceof ChangedEntity carrier
                && carrier.getSelfVariant() != null) {
            var pair = carrier.getSelfVariant().getColors();
            return new ColorScheme(pair.getFirst(), pair.getSecond()).setForegroundToBright();
        }
        return new ColorScheme(Color3.GRAY, Color3.WHITE).setForegroundToBright();
    }

    static int foregroundColor(TakeoverStatePacket state) {
        return colors(state).foreground().toInt() & 0xFFFFFF;
    }

    static int backgroundColor(TakeoverStatePacket state) {
        var player = Minecraft.getInstance().player;
        if (state == null || player == null || player.level() == null
                || !(player.level().getEntity(state.carrierId()) instanceof ChangedEntity carrier))
            return 0;
        var variant = carrier.getSelfVariant();
        if (variant == null) variant = TransfurVariant.findEntityTransfurVariant(carrier);
        return variant == null ? 0 : variant.getColors().getFirst().toInt() & 0xFFFFFF;
    }

    private boolean valid() {
        return TakeoverClientState.canOpen() && session != null
                && session.equals(TakeoverClientState.current().sessionId());
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public int getCount() { return actions.size(); }

    @Override
    public List<Component> tooltipsFor(int section) {
        if (section < 0 || section >= actions.size()) return null;
        int action = actions.get(section).id();
        if (action == TakeoverActionPacket.REQUEST_CONTROL) {
            return List.of(TakeoverClientState.text("borrow"),
                    TakeoverClientState.cooldownTicks() > 0
                            ? TakeoverClientState.text("cooldown",
                                Math.max(1, (TakeoverClientState.cooldownTicks() + 19) / 20))
                            : TakeoverClientState.text("borrow_hint"));
        }
        if (action == TakeoverActionPacket.START_STRUGGLE) {
            String warning = TakeoverClientState.current().outcome() == 2
                    ? "warning_punitive_fatal"
                    : TakeoverClientState.current().outcome() == 1
                            ? "warning_direct" : "warning";
            return List.of(TakeoverClientState.text(
                            escapeConfirmationPending ? "confirm" : "escape"),
                    TakeoverClientState.text(TakeoverClientState.current().escapeUsed()
                            ? "used" : escapeConfirmationPending
                                    ? "confirm_warning" : warning));
        }
        if (action == TakeoverActionPacket.NEGOTIATE) {
            var state = TakeoverClientState.current();
            int wait = TakeoverClientState.negotiationCooldownTicks();
            String hint = state.negotiationUsed()
                    ? "negotiation_used"
                    : wait > 0
                            ? "negotiation_wait"
                            : state.showReleaseCountdown()
                                    ? "negotiation_hint" : "negotiation_hint_friendly";
            return wait > 0
                    ? List.of(TakeoverClientState.text("negotiate"),
                            TakeoverClientState.text(hint, Math.max(1, (wait + 19) / 20)))
                    : List.of(TakeoverClientState.text("negotiate"),
                            TakeoverClientState.text(hint));
        }
        if (action == TakeoverActionPacket.ATONE) {
            TakeoverStatePacket state = TakeoverClientState.current();
            boolean ready = state.atonementCurrent() >= state.atonementRequired();
            return List.of(TakeoverClientState.text("atone"),
                    TakeoverClientState.text(ready ? "atone_ready" : "atone_hint",
                            state.atonementCurrent(), state.atonementRequired()));
        }
        if (action == TakeoverActionPacket.SURRENDER) {
            boolean pursuit = TakeoverClientState.current().pursuitConfinement();
            return List.of(TakeoverClientState.text(pursuit ? "surrender_pursuit" : "surrender"),
                    TakeoverClientState.text(pursuit ? "surrender_pursuit_hint" : "surrender_hint"));
        }
        return List.of(TakeoverClientState.text("return"));
    }

    @Override
    public void renderSectionBackground(GuiGraphics graphics, int section, double x, double y,
            float partialTick, int mouseX, int mouseY, float red, float green, float blue) {
        boolean selected = getSectionAt(mouseX, mouseY).filter(i -> i == section).isPresent();
        int tile = Math.floorMod(section, 8);
        ResourceLocation texture = Changed.modResource("textures/gui/radial/goo"
                + (selected ? "_hovered.png" : ".png"));
        graphics.setColor(red, green, blue, RadialWheelAnimations.layerAlpha(this));
        RadialWheelAnimations.drawFrame(this, graphics, texture, (int)x - 32 + leftPos - 8, (int)y - 32 + topPos - 8,
                (tile % 4) * 80, (tile / 4) * 80, 80, 80, 320, 160);
        graphics.setColor(1, 1, 1, 1);
    }

    @Override
    public void renderSectionForeground(GuiGraphics graphics, int section, double x, double y,
            float partialTick, int mouseX, int mouseY, float red, float green, float blue, float alpha) {
        if (section < 0 || section >= actions.size()) return;
        int centerX = (int)x + leftPos, centerY = (int)y + topPos;
        ResourceLocation icon = actions.get(section).texture();
        graphics.setColor(0, 0, 0, 0.45F * alpha);
        graphics.blit(icon, centerX - 14, centerY - 14, 0, 0, 28, 28, 32, 32);
        graphics.setColor(red, green, blue, alpha);
        graphics.blit(icon, centerX - 16, centerY - 16, 0, 0, 32, 32, 32, 32);
        graphics.setColor(1, 1, 1, 1);
    }

    @Override
    public boolean handleClicked(int section, SingleRunnable close) {
        if (!valid() || section < 0 || section >= actions.size()) return false;
        int action = actions.get(section).id();
        if (action == TakeoverActionPacket.SURRENDER) {
            if (!TakeoverClientState.request(TakeoverActionPacket.CONFIRM_SURRENDER, session)) return false;
            Minecraft.getInstance().setScreen(new SurrenderConfirmation(this));
            return false;
        }
        if (action == TakeoverActionPacket.NEGOTIATE
                && (TakeoverClientState.current().negotiationUsed()
                        || TakeoverClientState.negotiationCooldownTicks() > 0)) return false;
        if (action == TakeoverActionPacket.START_STRUGGLE
                && !TakeoverClientState.current().escapeUsed()
                && !escapeConfirmationPending) {
            escapeConfirmationPending = true;
            TakeoverClientState.request(TakeoverActionPacket.CONFIRM_STRUGGLE, session);
            return false;
        }
        return TakeoverClientState.request(action, session);
    }

    @Override public void containerTick() {
        super.containerTick();
        if (!valid()) onClose();
        else {
            var next = actions(TakeoverClientState.current());
            if (!actions.equals(next)) { actions = next; escapeConfirmationPending = false; }
        }
    }

    private record Action(int id, ResourceLocation texture) {}

    private static final class SurrenderConfirmation extends ConfirmScreen {
        private final TakeoverScreen parent;
        private int elapsed;

        SurrenderConfirmation(TakeoverScreen parent) {
            super(confirmed -> {
                boolean valid = parent.valid() && TakeoverClientState.current().surrenderAllowed();
                if (confirmed && valid) TakeoverClientState.request(TakeoverActionPacket.SURRENDER, parent.session);
                else TakeoverClientState.request(TakeoverActionPacket.CANCEL_SURRENDER, parent.session);
                Minecraft.getInstance().setScreen(!confirmed && valid ? parent : null);
            }, TakeoverClientState.text(TakeoverClientState.current().pursuitConfinement()
                            ? "surrender_pursuit_confirm_title" : "surrender_confirm_title"),
                    TakeoverClientState.text(TakeoverClientState.current().pursuitConfinement()
                            ? "surrender_pursuit_confirm_warning" : "surrender_confirm_warning"),
                    TakeoverClientState.text(TakeoverClientState.current().pursuitConfinement()
                            ? "surrender_pursuit_confirm" : "surrender_confirm"),
                    Component.translatable("gui.cancel"));
            this.parent = parent;
        }

        @Override protected void init() {
            super.init();
            setDelay(10);
        }

        @Override public void tick() {
            super.tick();
            if (!parent.valid() || !TakeoverClientState.current().surrenderAllowed()
                    || ++elapsed >= net.parkabird.changedsynergy.ai.TakeoverSession.SURRENDER_CONFIRM_TICKS) onClose();
        }

        @Override public boolean isPauseScreen() { return false; }
        @Override public boolean shouldCloseOnEsc() { return true; }
    }

    public static final class TakeoverMenu extends AbstractContainerMenu {
        private TakeoverMenu() { super(null, 0); }
        @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
        @Override public boolean stillValid(Player player) { return TakeoverClientState.canOpen(); }
    }
}
