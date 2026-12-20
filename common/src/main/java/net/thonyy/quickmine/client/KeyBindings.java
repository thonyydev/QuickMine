package net.thonyy.quickmine.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.client.ClientRawInputEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.thonyy.quickmine.MiningShape;
import net.thonyy.quickmine.QuickMine;
import net.thonyy.quickmine.config.QuickMineClientConfig;
import net.thonyy.quickmine.config.QuickMineConfig;
import net.thonyy.quickmine.network.QuickMineNetworking;
import net.thonyy.quickmine.network.QuickMinePreviewRules;
import org.lwjgl.glfw.GLFW;

public final class KeyBindings {
    // Since 1.21.9 key categories are objects; each loader registers this one (label: key.category.quickmine.main).
    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(QuickMine.MOD_ID, "main"));
    public static final KeyMapping QUICKMINE_KEY = new KeyMapping(
            "key.quickmine.activate", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping CONFIG_KEY = new KeyMapping(
            "key.quickmine.config", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN, CATEGORY);
    /** Unbound by default: scrolling while holding the activation key also cycles shapes. */
    public static final KeyMapping SHAPE_KEY = new KeyMapping(
            "key.quickmine.shape", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN, CATEGORY);

    private static final ActivationState ACTIVATION = new ActivationState();
    private static LocalPlayer previousPlayer;
    private static boolean sentState;
    private static MiningShape sentShape = MiningShape.VEIN;

    private static final int SHAPE_HINT_MILLIS = 8000;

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
            boolean supported = isSupported(client);
            boolean canActivate = supported && client.screen == null
                    && client.isWindowActive() && client.player.isAlive() && !client.player.isSpectator();
            while (SHAPE_KEY.consumeClick()) {
                if (canActivate && shapesAvailable(client)) {
                    cycleShape(client, 1);
                }
            }
            boolean clicked = false;
            while (QUICKMINE_KEY.consumeClick()) {
                clicked = true;
            }
            if (clicked && !supported && client.player != null && client.screen == null) {
                // No QuickMine on the server, or a version with other channels: say why the key does nothing.
                client.player.displayClientMessage(Component.translatable("message.quickmine.unavailable"), true);
            }
            // Also catch quick taps that start and end between two client ticks.
            boolean currentState = ACTIVATION.update(
                    QUICKMINE_KEY.isDown(), clicked, canActivate, QuickMineConfig.isToggleMode());
            MiningShape shape = QuickMineClientConfig.shape();
            // A shape change while active is sent right away, so the next break already uses it.
            if (currentState != sentState || (currentState && shape != sentShape)) {
                boolean activeChanged = currentState != sentState;
                sentState = currentState;
                sentShape = shape;
                if (supported) {
                    QuickMineNetworking.sendState(currentState, shape);
                    String message = ActivationState.messageKey(currentState, QuickMineConfig.isToggleMode());
                    if (activeChanged && message != null) {
                        client.player.displayClientMessage(Component.translatable(message), true);
                    }
                }
            }
            // Once ever, the first time shapes are usable, say how to switch them, as a vanilla tutorial toast.
            if (currentState && !QuickMineClientConfig.shapeHintShown() && shapesAvailable(client)) {
                QuickMineClientConfig.markShapeHintShown();
                client.getToastManager().addToast(new TutorialToast(client.font, TutorialToast.Icons.MOUSE,
                        Component.translatable("message.quickmine.shape_hint.title"),
                        Component.translatable("message.quickmine.shape_hint", QUICKMINE_KEY.getTranslatedKeyMessage()),
                        false, SHAPE_HINT_MILLIS));
            }
        });

        // Scrolling while holding the activation key picks the shape instead of the hotbar slot.
        ClientRawInputEvent.MOUSE_SCROLLED.register((client, amountX, amountY) -> {
            if (amountY == 0 || client.screen != null || !QUICKMINE_KEY.isDown()
                    || !isSupported(client) || !shapesAvailable(client)) {
                return EventResult.pass();
            }
            cycleShape(client, amountY > 0 ? -1 : 1);
            return EventResult.interruptFalse();
        });
    }

    private static boolean isSupported(Minecraft client) {
        return client.player != null && client.getConnection() != null
                && NetworkManager.canServerReceive(QuickMineNetworking.QUICKMINE_STATE);
    }

    /** Shapes need the server's permission; until its rules arrive, only the vein is offered. */
    static boolean shapesAvailable(Minecraft client) {
        QuickMinePreviewRules rules = QuickMineOutlineRenderer.activeRules(client);
        return rules != null && rules.allowShapes();
    }

    private static void cycleShape(Minecraft client, int steps) {
        MiningShape shape = QuickMineClientConfig.shape().cycle(steps);
        QuickMineClientConfig.setShape(shape);
        QuickMineHud.shapeChanged();
        if (!ActivationState.hudShowsShape(isActive(), shape, 0L)) {
            client.player.displayClientMessage(Component.translatable("message.quickmine.shape",
                    Component.translatable(shape.translationKey())), true);
        }
    }

    public static boolean isActive() {
        return ACTIVATION.isActive();
    }

    private KeyBindings() {
    }
}
