/*
 *     Copyright © 2016 cpw
 *     This file is part of Inventorysorter.
 *
 *     Inventorysorter is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Inventorysorter is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with Inventorysorter.  If not, see <http://www.gnu.org/licenses/>.
 */

package cpw.mods.inventorysorter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.GameType;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiPredicate;

public class KeyHandler
{
    private final Map<KeyMapping, Action> keyBindingMap;

    KeyHandler() {
        keyBindingMap = new HashMap<>();
        for (final Action action : Action.values()) {
            keyBindingMap.put(new KeyMapping(action.getKeyBindingName(), KeyConflictContext.GUI,
                    InputConstants.Type.MOUSE, action.getDefaultKeyCode(), "keygroup.inventorysorter"), action);
        }

        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::onKeyMappingEvent);

        final ScreenEventHandler eh = new ScreenEventHandler();
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, eh::onKey);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, eh::onMouse);
    }

    static void init() {
        new KeyHandler();
    }

    public void onKeyMappingEvent(RegisterKeyMappingsEvent evt) {
        keyBindingMap.keySet().forEach(evt::register);
    }

    private class ScreenEventHandler {
        private void onKey(ScreenEvent.KeyPressed.Pre evt) {
            onInputEvent(evt, KeyHandler.this::keyEvaluate);
        }

        private void onMouse(ScreenEvent.MouseButtonPressed.Pre evt) {
            onInputEvent(evt, KeyHandler.this::mouseClickEvaluate);
        }
    }

    private boolean keyEvaluate(final KeyMapping kb, final ScreenEvent.KeyPressed.Pre evt) {
        return kb.matches(evt.getKeyCode(), evt.getScanCode());
    }

    private boolean mouseClickEvaluate(final KeyMapping kb, final ScreenEvent.MouseButtonPressed.Pre evt) {
        return kb.matchesMouse(evt.getButton());
    }

    private <T extends ScreenEvent> void onInputEvent(T evt, BiPredicate<KeyMapping, T> kbTest) {
        final MultiPlayerGameMode gameMode = Minecraft.getInstance().gameMode;
        if (gameMode != null && gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return;
        }

        final Screen gui = evt.getScreen();
        if (!(gui instanceof final AbstractContainerScreen<?> guiContainer && !(gui instanceof CreativeModeInventoryScreen))) {
            return;
        }

        final Slot slot = guiContainer.getSlotUnderMouse();
        if (!ContainerContext.validSlot(slot)) {
            return;
        }

        Action triggeredAction = null;
        for (final Map.Entry<KeyMapping, Action> entry : keyBindingMap.entrySet()) {
            if (kbTest.test(entry.getKey(), evt)) {
                triggeredAction = entry.getValue();
                break;
            }
        }
        if (triggeredAction == null) return;

        if (triggeredAction.isActive()) {
            if (guiContainer.getMenu() != null && guiContainer.getMenu().slots != null && guiContainer.getMenu().slots.contains(slot)) {
                Network.channel.sendToServer(triggeredAction.message(slot));
                evt.setCanceled(true);
            }
        }
    }
}
