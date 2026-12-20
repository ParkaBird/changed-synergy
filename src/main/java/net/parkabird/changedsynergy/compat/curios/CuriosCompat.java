package net.parkabird.changedsynergy.compat.curios;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.parkabird.changedsynergy.ChangedSynergyMod;

/** Optional Curios bridge whose public surface has no Curios class references. */
public final class CuriosCompat {
    private static final ResourceLocation EMPTY_ICON =
            ResourceLocation.fromNamespaceAndPath("curios", "slot/empty_curio_slot");
    private static final String REAL_CURIOS_HANDLER =
            "top.theillusivec4.curios.common.inventory.CurioStacksHandler";
    private static volatile Boolean cachedRealCurios;

    private CuriosCompat() {
    }

    /**
     * True only when genuine Curios (not Accessories' cclayer compat shim, which spoofs the
     * "curios" mod ID without shipping Curios's internal CurioStacksHandler) is present.
     */
    public static boolean isLoaded() {
        Boolean cached = cachedRealCurios;
        if (cached != null) {
            return cached;
        }
        boolean resolved = ModList.get().isLoaded("curios")
                && !ModList.get().isLoaded("cclayer")
                && hasClass(REAL_CURIOS_HANDLER);
        cachedRealCurios = resolved;
        return resolved;
    }

    public static boolean isGenuineCurios(
            boolean curiosModLoaded, boolean cclayerLoaded, boolean handlerClassPresent) {
        return curiosModLoaded && !cclayerLoaded && handlerClassPresent;
    }

    private static boolean hasClass(String className) {
        String resource = className.replace('.', '/') + ".class";
        ClassLoader loader = CuriosCompat.class.getClassLoader();
        return loader != null && loader.getResource(resource) != null;
    }
    public static void registerClothing(){if(isLoaded())CuriosClothingIntegration.register();}
    public static net.ltxprogrammer.changed.data.AccessorySlotType clothingType(String identifier){return isLoaded()?NativeClothingInventory.type(identifier):null;}
    public static boolean isEquipmentMenu(net.minecraft.world.inventory.AbstractContainerMenu menu){return isLoaded()&&CuriosApiBridge.isEquipmentMenu(menu);}
    public static boolean clothingVisible(LivingEntity entity,net.ltxprogrammer.changed.data.AccessorySlotType type) {
        return !isLoaded() || CuriosApiBridge.clothingVisible(entity,type);
    }
    public static boolean openClothing(net.minecraft.server.level.ServerPlayer player,net.minecraft.world.item.ItemStack request) {
        if(!isLoaded())return false;
        return CuriosApiBridge.openClothing(player,request);
    }

    public static List<SlotDescriptor> slotDescriptors(
            @Nullable Player player,
            @Nullable LivingEntity entity) {
        if (player == null || entity == null || !isLoaded()) {
            return List.of();
        }
        try {
            return CuriosApiBridge.slotsMatchingPlayer(player, entity).stream()
                    .map(SlotAccess::descriptor)
                    .toList();
        } catch (LinkageError | RuntimeException error) {
            ChangedSynergyMod.LOGGER.warn(
                    "Could not read Curios slots for {}",
                    entity.getType(),
                    error);
            return List.of();
        }
    }

    public static List<SlotAccess> resolveSlots(
            @Nullable LivingEntity entity,
            List<SlotDescriptor> descriptors) {
        List<SlotAccess> resolved = new ArrayList<>(descriptors.size());
        if (entity == null || !isLoaded()) {
            for (int index = 0; index < descriptors.size(); index++) {
                resolved.add(null);
            }
            return resolved;
        }
        try {
            Map<SlotDescriptor, SlotAccess> available = new HashMap<>();
            for (SlotAccess slot : CuriosApiBridge.slots(entity)) {
                available.put(slot.descriptor(), slot);
            }
            for (SlotDescriptor descriptor : descriptors) {
                resolved.add(available.get(descriptor));
            }
        } catch (LinkageError | RuntimeException error) {
            ChangedSynergyMod.LOGGER.warn(
                    "Could not resolve Curios slots for {}",
                    entity.getType(),
                    error);
            for (int index = resolved.size(); index < descriptors.size(); index++) {
                resolved.add(null);
            }
        }
        return resolved;
    }

    public static ResourceLocation slotIcon(String identifier) {
        if (!isLoaded()) {
            return EMPTY_ICON;
        }
        try {
            return CuriosApiBridge.slotIcon(identifier);
        } catch (LinkageError | RuntimeException ignored) {
            return EMPTY_ICON;
        }
    }

    public static Map<net.ltxprogrammer.changed.data.AccessorySlotType, net.minecraft.world.item.ItemStack> wrapInventory(
            LivingEntity owner,
            Map<net.ltxprogrammer.changed.data.AccessorySlotType, net.minecraft.world.item.ItemStack> previous) {
        return owner != null && isLoaded() ? new NativeClothingInventory(owner, previous) : previous;
    }

    public static void reconcileInventory(
            Map<net.ltxprogrammer.changed.data.AccessorySlotType, net.minecraft.world.item.ItemStack> items) {
        if (isLoaded() && items instanceof NativeClothingInventory inventory) {
            inventory.reconcile();
        }
    }

    public static void markSaveInventory(
            Map<net.ltxprogrammer.changed.data.AccessorySlotType, net.minecraft.world.item.ItemStack> items,
            net.minecraft.nbt.CompoundTag tag) {
        if (isLoaded() && items instanceof NativeClothingInventory inventory) {
            inventory.markSave(tag);
        }
    }

    public static boolean loadInventory(
            Map<net.ltxprogrammer.changed.data.AccessorySlotType, net.minecraft.world.item.ItemStack> items,
            net.minecraft.nbt.CompoundTag tag) {
        if (isLoaded() && items instanceof NativeClothingInventory inventory) {
            inventory.load(tag);
            return true;
        }
        return false;
    }

    public record SlotDescriptor(String identifier, int index) {
    }

    public record SlotAccess(
            SlotDescriptor descriptor,
            IItemHandlerModifiable handler,
            int handlerIndex) {
    }
}
