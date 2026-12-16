package cpw.mods.inventorysorter;

import com.google.common.collect.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.items.SlotItemHandler;

import java.util.*;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;

class ContainerContext
{
    final Slot slot;
    final InventoryHandler.InventoryMapping slotMapping;
    final ServerPlayer player;
    final ImmutableBiMap<Object, InventoryHandler.InventoryMapping> mapping;
    private InventoryHandler.InventoryMapping slotTarget;

    static final Container PLAYER_HOTBAR = new SimpleContainer(0);
    static final Container PLAYER_MAIN = new SimpleContainer(0);
    static final Container PLAYER_OFFHAND = new SimpleContainer(0);

    static boolean validSlot(Slot slot) {
        
        return slot != null && slot.container != null
                
                
                && (slot instanceof SlotItemHandler || slot.container.getContainerSize() > 0)
                
                && !InventorySorter.INSTANCE.isSlotBlacklisted(slot);
    }

    public ContainerContext(Slot slot, ServerPlayer playerEntity)
    {
        this.slot = slot;
        this.player = playerEntity;
        Map<Object, InventoryHandler.InventoryMapping> mapping = new HashMap<>();
        final AbstractContainerMenu openContainer = playerEntity.containerMenu;

        
        if (!openContainer.slots.isEmpty()) {
            String firstSlotType = openContainer.slots.get(0).getClass().getSimpleName();
            if (Config.ServerConfig.CONFIG.abortOnFirstSlotTypes.get().contains(firstSlotType)) {
                this.slotMapping = null;
                this.mapping = ImmutableBiMap.of();
                return;
            }
        }

        for (final Slot sl : openContainer.slots) {
            if (!validSlot(sl)) continue;
            final Object key = sl instanceof SlotItemHandler handler ? handler.getItemHandler() : sl.container;
            final InventoryHandler.InventoryMapping inventoryMapping = mapping.computeIfAbsent(key, k -> new InventoryHandler.InventoryMapping(k, openContainer, sl.container, sl));
            inventoryMapping.addSlot(sl);
            if (sl == slot) {
                slotTarget = inventoryMapping;
            }
        }

        if (mapping.containsKey(playerEntity.getInventory())) {
            final InventoryHandler.InventoryMapping playerMapping = mapping.remove(playerEntity.getInventory());
            if (slotTarget == playerMapping) slotTarget = null;
            final int mainStart = 9;
            final int mainEnd = 36;
            final int offhandStart = 40;

            InventoryHandler.InventoryMapping hotbarMapping = null;
            InventoryHandler.InventoryMapping mainMapping = null;
            InventoryHandler.InventoryMapping offhandMapping = null;

            
            
            
            
            for (int i = playerMapping.begin; i <= playerMapping.end; i++) {
                final Slot s = openContainer.getSlot(i);
                if (s.container != playerEntity.getInventory()) continue;

                final InventoryHandler.InventoryMapping target;
                final int slotIndex = s.getSlotIndex();
                if (slotIndex < mainStart) {
                    if (hotbarMapping == null) {
                        hotbarMapping = new InventoryHandler.InventoryMapping(PLAYER_HOTBAR, openContainer, playerEntity.getInventory(), s);
                        mapping.put(PLAYER_HOTBAR, hotbarMapping);
                    }
                    target = hotbarMapping;
                } else if (slotIndex < mainEnd) {
                    if (mainMapping == null) {
                        mainMapping = new InventoryHandler.InventoryMapping(PLAYER_MAIN, openContainer, playerEntity.getInventory(), s);
                        mapping.put(PLAYER_MAIN, mainMapping);
                    }
                    target = mainMapping;
                } else if (slotIndex >= offhandStart) {
                    if (offhandMapping == null) {
                        offhandMapping = new InventoryHandler.InventoryMapping(PLAYER_OFFHAND, openContainer, playerEntity.getInventory(), s);
                        mapping.put(PLAYER_OFFHAND, offhandMapping);
                    }
                    target = offhandMapping;
                } else {
                    
                    if (s == slot) slotTarget = null;
                    continue;
                }

                target.begin = Math.min(s.index, target.begin);
                target.end = Math.max(s.index, target.end);
                if (s == slot) slotTarget = target;
            }
        }
        final Iterator<Map.Entry<Object, InventoryHandler.InventoryMapping>> iterator = mapping.entrySet().iterator();
        while (iterator.hasNext()) {
            final Map.Entry<Object, InventoryHandler.InventoryMapping> entry = iterator.next();
            if (entry.getValue().markForRemoval) {
                iterator.remove();
                if (slotTarget == entry.getValue()) slotTarget = null;
            }
        }
        this.slotMapping = slotTarget;
        this.mapping = ImmutableBiMap.copyOf(mapping);
    }
}
