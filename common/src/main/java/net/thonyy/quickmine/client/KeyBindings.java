package net.thonyy.quickmine.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.thonyy.quickmine.QuickMine;
import net.thonyy.quickmine.config.QuickMineConfig;
import net.thonyy.quickmine.network.QuickMineNetworking;
import org.lwjgl.glfw.GLFW;

public final class KeyBindings {
    // Since 1.21.9 key categories are objects; each loader registers this one (label: key.category.quickmine.main).
    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(ResourceLocation.fromNamespaceAndPath(QuickMine.MOD_ID, "main"));
    public static final KeyMapping QUICKMINE_KEY = new KeyMapping(
            "key.quickmine.activate", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping CONFIG_KEY = new KeyMapping(
            "key.quickmine.config", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN, CATEGORY);

    private static final ActivationState ACTIVATION = new ActivationState();
    private static LocalPlayer previousPlayer;
    private static boolean sentState;

    public static void registerTickHandler() {
        ClientTickEvent.CLIENT_POST.register(client -> {
            while (CONFIG_KEY.consumeClick()) {
                if (client.player != null && client.screen == null && client.isWindowActive()) {
                    client.setScreen(new QuickMineConfigScreen(null));
                }
            }
            if (client.player != previousPlayer) {
                ACTIVATION.reset();
                sentState = false;
                previousPlayer = client.player;
                QuickMineHud.clear();
                QuickMineOutlineRenderer.clearServerRules();
            }
            boolean supported = client.player != null && client.getConnection() != null
                    && NetworkManager.canServerReceive(QuickMineNetworking.QUICKMINE_STATE);
            boolean canActivate = supported && client.screen == null
                    && client.isWindowActive() && client.player.isAlive() && !client.player.isSpectator();
            boolean clicked = false;
            while (QUICKMINE_KEY.consumeClick()) {
                clicked = true;
            }
            // Also catch quick taps that start and end between two client ticks.
            boolean currentState = ACTIVATION.update(
                    QUICKMINE_KEY.isDown(), clicked, canActivate, QuickMineConfig.isToggleMode());
            if (currentState != sentState) {
                sentState = currentState;
                if (supported) {
                    QuickMineNetworking.sendState(currentState);
                    client.player.displayClientMessage(Component.translatable(currentState
                            ? "message.quickmine.enabled" : "message.quickmine.disabled"), true);
                }
            }
        });
    }

    public static boolean isActive() {
        return ACTIVATION.isActive();
    }

    private KeyBindings() {
    }
}
