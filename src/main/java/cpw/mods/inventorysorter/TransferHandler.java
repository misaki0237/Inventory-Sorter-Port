package cpw.mods.inventorysorter;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

final class TransferHandler {
    private TransferHandler() {}

    static void move(ContainerContext context, int mode) {
        final AbstractContainerMenu menu = context.player.containerMenu;
        final boolean sophisticated = isSophisticatedMenu(menu);
        if (!sophisticated && !(menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu
                || menu instanceof HopperMenu || menu instanceof DispenserMenu)) {
            return;
        }

        InventoryHandler.InventoryMapping main = null;
        for (final InventoryHandler.InventoryMapping mapping : context.mapping.values()) {
            if (mapping.inv == ContainerContext.PLAYER_MAIN) {
                main = mapping;
                break;
            }
        }
        if (main == null) return;

        final Inventory playerInventory = context.player.getInventory();
        final List<Slot> containerSlots = new ArrayList<>();
        for (final Slot slot : menu.slots) {
            if (slot.container == playerInventory) continue;
            if (!ContainerContext.validSlot(slot)) continue;
            if (sophisticated && !slot.getClass().getName().contains("StorageInventorySlot")) continue;
            containerSlots.add(slot);
        }
        if (containerSlots.isEmpty()) return;

        if (mode == 2) {
            final List<Slot> playerSlots = new ArrayList<>();
            for (int i = main.begin; i <= main.end; i++) {
                playerSlots.add(menu.getSlot(i));
            }
            for (final Slot from : containerSlots) {
                moveStack(from, playerSlots);
            }
        } else {
            for (int i = main.begin; i <= main.end; i++) {
                moveStack(menu.getSlot(i), containerSlots);
            }
        }
    }

    private static void moveStack(Slot from, List<Slot> targets) {
        final ItemStack stack = from.getItem();
        if (stack.isEmpty()) return;

        for (final Slot to : targets) {
            final ItemStack dest = to.getItem();
            if (dest.isEmpty() || !ItemStack.isSameItemSameTags(dest, stack) || !to.mayPlace(stack)) continue;
            final int room = to.getMaxStackSize(stack) - dest.getCount();
            if (room <= 0) continue;
            final int moved = Math.min(stack.getCount(), room);
            final ItemStack merged = dest.copy();
            merged.setCount(dest.getCount() + moved);
            to.set(merged);
            stack.shrink(moved);
            if (stack.isEmpty()) break;
        }

        if (!stack.isEmpty()) {
            for (final Slot to : targets) {
                if (!to.hasItem() && to.mayPlace(stack)) {
                    final int moved = Math.min(stack.getCount(), to.getMaxStackSize(stack));
                    final ItemStack placed = stack.copy();
                    placed.setCount(moved);
                    to.set(placed);
                    stack.shrink(moved);
                    if (stack.isEmpty()) break;
                }
            }
        }

        from.set(stack.isEmpty() ? ItemStack.EMPTY : stack);
    }

    private static boolean isSophisticatedMenu(AbstractContainerMenu menu) {
        final String name = menu.getClass().getName();
        return name.startsWith("net.p3pp3rf1y.sophisticated") || name.startsWith("com.p3pp3rf1y.sophisticated");
    }
}
