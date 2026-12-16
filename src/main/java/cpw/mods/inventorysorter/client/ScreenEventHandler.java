package cpw.mods.inventorysorter.client;

import com.mojang.blaze3d.platform.InputConstants;
import cpw.mods.inventorysorter.Action;
import cpw.mods.inventorysorter.Config;
import cpw.mods.inventorysorter.InventorySorter;
import cpw.mods.inventorysorter.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;














@Mod.EventBusSubscriber(modid = InventorySorter.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ScreenEventHandler {

    




    private static final int RECIPE_BOOK_BUTTON_Y = 61;
    private static final int RECIPE_BOOK_BUTTON_HEIGHT = 16;

    
    private static SortButton inventorySortButton;
    private static InventoryScreen inventoryScreen;
    private static int lastButtonX = Integer.MIN_VALUE;
    private static int lastButtonY = Integer.MIN_VALUE;

    public static void init() {}

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        final Screen screen = event.getScreen();
        inventorySortButton = null;
        inventoryScreen = null;
        lastButtonX = Integer.MIN_VALUE;
        lastButtonY = Integer.MIN_VALUE;

        if (!Config.ClientConfig.CONFIG.showSortButton.get()) return;
        
        
        if (isSophisticatedScreen(screen)) return;
        
        
        if (screen instanceof CreativeModeInventoryScreen) return;
        if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) return;

        if (screen instanceof InventoryScreen) {
            final Slot playerSlot = findFirstPlayerSlot(containerScreen);
            if (playerSlot != null) {
                
                
                
                
                inventorySortButton = addSortButton(event, containerScreen, buttonX(containerScreen),
                        inventoryButtonY(containerScreen), playerSlot.index);
                inventoryScreen = (InventoryScreen) containerScreen;
            }
        } else {
            
            
            
            
            if (isSortableStorage(containerScreen)) {
                final int containerSlot = findFirstContainerSlotIndex(containerScreen);
                if (containerSlot >= 0) {
                    addSortButton(event, containerScreen, buttonX(containerScreen),
                            containerButtonY(containerScreen), containerSlot);
                }
            }

            final Slot playerSlot = findFirstPlayerSlot(containerScreen);
            if (playerSlot != null) {
                addSortButton(event, containerScreen, buttonX(containerScreen),
                        playerButtonY(containerScreen, playerSlot), playerSlot.index);
            }
        }
    }

    





    private static int buttonX(AbstractContainerScreen<?> screen) {
        return screen.getGuiLeft() + screen.getXSize() - 18;
    }

    
    private static int containerButtonY(AbstractContainerScreen<?> screen) {
        return screen.getGuiTop() + 5;
    }

    




    private static int inventoryButtonY(AbstractContainerScreen<?> screen) {
        return screen.getGuiTop() + RECIPE_BOOK_BUTTON_Y + RECIPE_BOOK_BUTTON_HEIGHT - SortButton.SIZE + 3;
    }

    




    private static int playerButtonY(AbstractContainerScreen<?> screen, Slot playerSlot) {
        return screen.getGuiTop() + playerSlot.y - 13;
    }

    




    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Pre event) {
        if (inventorySortButton == null || inventoryScreen == null) return;
        if (event.getScreen() != inventoryScreen) return;
        if (!Config.ClientConfig.CONFIG.showSortButton.get()) return;

        final int x = Mth.clamp(buttonX(inventoryScreen), 0,
                Math.max(0, inventoryScreen.width - SortButton.SIZE));
        final int y = Mth.clamp(inventoryButtonY(inventoryScreen), 0,
                Math.max(0, inventoryScreen.height - SortButton.SIZE));
        if (x != lastButtonX || y != lastButtonY) {
            lastButtonX = x;
            lastButtonY = y;
            inventorySortButton.setX(x);
            inventorySortButton.setY(y);
        }
    }

    @SubscribeEvent
    public static void onMouseInputPre(ScreenEvent.MouseButtonPressed.Pre event) {
        final int button = event.getButton();
        if (button != 0 && button != 1) return;
        if (!isSpaceDown()) return;

        final Screen screen = event.getScreen();
        if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) return;
        if (screen instanceof CreativeModeInventoryScreen || screen instanceof InventoryScreen) return;
        if (!isSophisticatedScreen(screen) && !isSortableStorage(containerScreen)) return;

        final int containerSlot = findFirstContainerSlotIndex(containerScreen);
        if (containerSlot < 0) return;

        final Slot hovered = slotAtMouse(containerScreen);
        final int mode = hovered != null && !(hovered.container instanceof Inventory) ? 2 : 1;

        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        Network.channel.sendToServer(Network.ActionMessage.fromActionAndSlot(Action.SORT, containerSlot, mode));
        event.setCanceled(true);
    }

    private static Slot slotAtMouse(AbstractContainerScreen<?> screen) {
        final Slot hovered = screen.getSlotUnderMouse();
        if (hovered != null) return hovered;
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.mouseHandler == null) return null;
        final double mouseX = minecraft.mouseHandler.xpos() * (double) screen.width / (double) minecraft.getWindow().getScreenWidth();
        final double mouseY = minecraft.mouseHandler.ypos() * (double) screen.height / (double) minecraft.getWindow().getScreenHeight();
        for (final Slot slot : screen.getMenu().slots) {
            final int sx = screen.getGuiLeft() + slot.x;
            final int sy = screen.getGuiTop() + slot.y;
            if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16) {
                return slot;
            }
        }
        return null;
    }

    private static boolean isSpaceDown() {
        final Minecraft minecraft = Minecraft.getInstance();
        return InputConstants.isKeyDown(minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_SPACE);
    }

    private static SortButton addSortButton(ScreenEvent.Init.Post event, AbstractContainerScreen<?> screen,
                                            int x, int y, int slotIndex) {
        final Minecraft minecraft = Minecraft.getInstance();
        final int clampedX = Mth.clamp(x, 0, Math.max(0, screen.width - SortButton.SIZE));
        final int clampedY = Mth.clamp(y, 0, Math.max(0, screen.height - SortButton.SIZE));

        final SortButton button = new SortButton(clampedX, clampedY, b -> {
            if (minecraft.player != null) {
                Network.channel.sendToServer(Network.ActionMessage.fromActionAndSlot(Action.SORT, slotIndex));
            }
        });
        event.addListener(button);
        return button;
    }

    private static Slot findFirstPlayerSlot(AbstractContainerScreen<?> screen) {
        for (final Slot slot : screen.getMenu().slots) {
            
            
            
            
            
            if (slot.container instanceof Inventory
                    && slot.getSlotIndex() >= 9 && slot.getSlotIndex() < 36) {
                return slot;
            }
        }
        return null;
    }

    




    private static boolean isSophisticatedScreen(Screen screen) {
        final String name = screen.getClass().getName();
        return name.startsWith("net.p3pp3rf1y.sophisticated") || name.startsWith("com.p3pp3rf1y.sophisticated");
    }

    




    private static boolean isSortableStorage(AbstractContainerScreen<?> screen) {
        return screen.getMenu() instanceof ChestMenu
                || screen.getMenu() instanceof ShulkerBoxMenu
                || screen.getMenu() instanceof HopperMenu
                || screen.getMenu() instanceof DispenserMenu;
    }

    
    private static int findFirstContainerSlotIndex(AbstractContainerScreen<?> screen) {
        for (final Slot slot : screen.getMenu().slots) {
            if (!(slot.container instanceof Inventory)) {
                return slot.index;
            }
        }
        return -1;
    }
}
