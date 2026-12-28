package net.parkabird.changedsynergy.block;

import net.ltxprogrammer.changed.block.Pillow;
import net.ltxprogrammer.changed.block.entity.PillowBlockEntity;
import net.ltxprogrammer.changed.init.ChangedBlocks;
import net.ltxprogrammer.changed.init.ChangedItems;
import net.ltxprogrammer.changed.init.ChangedParticles;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import net.parkabird.changedsynergy.init.ChangedSynergyBlocks;
import net.parkabird.changedsynergy.recipe.TrappedLilyPadRecipe;

/** In-world flask use. Both traps consume the flask only after the payload is installed. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class TrapInfusion {
    private TrapInfusion() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void soak(PlayerInteractEvent.RightClickBlock event) {
        var held = event.getItemStack();
        var player = event.getEntity();
        if (!held.is(ChangedItems.LATEX_FLASK.get()) || player.isSpectator()
                || event.getUseBlock() == Event.Result.DENY || event.getUseItem() == Event.Result.DENY) return;

        var level = event.getLevel();
        var pos = event.getPos();
        var state = level.getBlockState(pos);
        boolean lily = state.is(Blocks.LILY_PAD);
        if (!lily && !TrappedPillowBlock.isSafePillow(state.getBlock())) return;
        if (!level.mayInteract(player, pos) || event.getFace() == null
                || !player.mayUseItemAt(pos, event.getFace(), held)) return;
        var payload = TrappedPillowData.extractFlaskEntityTag(held);
        if (payload == null) return;

        BlockState next;
        if (lily) {
            var color = TrappedLilyPadRecipe.resolveColor(TrappedPillowData.readFormId(payload));
            if (color == null) return;
            next = ChangedSynergyBlocks.TRAPPED_LILY_PAD.get().defaultBlockState()
                    .setValue(TrappedLilyPadBlock.PINK, color == TrappedLilyPadRecipe.LilyPadColor.PINK);
        } else {
            if (state.hasProperty(Pillow.OCCUPIED) && state.getValue(Pillow.OCCUPIED)
                    || !(level.getBlockEntity(pos) instanceof PillowBlockEntity pillow)
                    || pillow.getSeatedEntity() != null) return;
            var block = ChangedSynergyBlocks.TRAPPED_PILLOWS.get(((Pillow) state.getBlock()).getColor());
            if (block == null) return;
            next = TrappedPillowBlock.copyPillowProperties(state, block.get().defaultBlockState());
        }

        if (level instanceof ServerLevel server) {
            var revival = TrappedPillowTagRules.copyRevivalRoot(payload);
            if (revival != null && !BondedRevivalService.isRevivalActive(server.getServer(), revival)) {
                player.sendSystemMessage(Component.translatable("message.changed_synergy.revival.mask_spent",
                        BondedRevivalService.bondName(revival)));
                TrappedPillowTagRules.stripRevivalRoot(payload);
                revival = null;
            }
            if (!server.setBlock(pos, next, Block.UPDATE_ALL)) return;
            Color3 color;
            var entity = server.getBlockEntity(pos);
            if (entity instanceof TrappedLilyPadBlockEntity pad) {
                boolean pink = next.getValue(TrappedLilyPadBlock.PINK);
                pad.configure(pink, revival);
                color = TrappedLilyPadBlock.variantFor(pink).getColors().getFirst();
            } else if (entity instanceof TrappedPillowBlockEntity pillow) {
                pillow.applyItemTag(payload);
                pillow.setChanged();
                color = pillow.getPrimaryLatexColor();
            } else {
                if (server.getBlockState(pos) == next) server.setBlock(pos, state, Block.UPDATE_ALL);
                return;
            }
            server.sendBlockUpdated(pos, next, next, Block.UPDATE_ALL);
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(held, player,
                        new ItemStack(ChangedBlocks.ERLENMEYER_FLASK.get())));
            }
            server.playSound(null, pos, ChangedSounds.LATEX_DRIP.get(), SoundSource.BLOCKS, .8F, 1.05F);
            server.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, .7F, .95F);
            double y = pos.getY() + (lily ? .12 : .34);
            server.sendParticles(ChangedParticles.drippingLatex(color),
                    pos.getX() + .5, y, pos.getZ() + .5, 12, .26, .08, .26, .02);
            if (revival != null) server.sendParticles(ParticleTypes.GLOW,
                    pos.getX() + .5, y + .02, pos.getZ() + .5, 6, .22, .1, .22, .01);
            server.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, next));
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }
}
