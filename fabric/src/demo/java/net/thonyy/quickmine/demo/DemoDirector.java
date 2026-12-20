package net.thonyy.quickmine.demo;

import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.Window;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.thonyy.quickmine.client.KeyBindings;
import net.thonyy.quickmine.client.QuickMineHud;
import net.thonyy.quickmine.config.QuickMineClientConfig;
import net.thonyy.quickmine.demo.mixin.MultiPlayerGameModeAccessor;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Builds each scene, records it frame by frame and closes the game when every scene is done. */
public final class DemoDirector {
    static final Logger LOGGER = LoggerFactory.getLogger("QuickMine Demo");
    static final int WIDTH = 1280;
    static final int HEIGHT = 720;
    private static final int SETTLE_TICKS = 40;
    private static final int MAX_SETTLE_TICKS = 400;

    private enum Phase { WAITING, SETTLING, RECORDING, FLUSHING, STOPPING }

    private record Run(DemoScene scene, String variant) {
        String dirName() {
            return variant == null ? scene.name : scene.name + "-" + variant;
        }

        boolean has(DemoScene.Action action) {
            return action.variant == null || action.variant.equals(variant);
        }
    }

    private static final FrameWriter WRITER = new FrameWriter();
    private static final Set<String> HELD = new HashSet<>();

    private static Path outRoot;
    private static int framesPerTick;
    private static List<Run> runs;
    private static int runIndex;
    private static Run current;
    private static Path frameDir;
    private static Phase phase = Phase.WAITING;
    private static int waitTicks;
    private static boolean optionsApplied;

    private static int frame;
    private static int ticksDone;
    private static boolean captureThisFrame;
    private static long baseMillis;
    private static BlockPos attackTarget;
    private static int brokenAtTick;

    static void init() throws IOException {
        String sceneArg = System.getProperty("quickmine.demo.scene", "hero");
        Path scenesDir = Path.of(System.getProperty("quickmine.demo.scenes"));
        outRoot = Path.of(System.getProperty("quickmine.demo.out"));
        framesPerTick = Math.clamp(Integer.getInteger("quickmine.demo.framesPerTick", 1), 1, 6);

        List<Path> files = new ArrayList<>();
        if (sceneArg.equals("all")) {
            try (Stream<Path> list = Files.list(scenesDir)) {
                list.filter(p -> p.toString().endsWith(".json")).sorted().forEach(files::add);
            }
        } else {
            for (String name : sceneArg.split(",")) {
                files.add(scenesDir.resolve(name.trim() + ".json"));
            }
        }
        runs = new ArrayList<>();
        for (Path file : files) {
            DemoScene scene = DemoScene.load(file);
            if (scene.variants.isEmpty()) {
                runs.add(new Run(scene, null));
            } else {
                scene.variants.forEach(variant -> runs.add(new Run(scene, variant)));
            }
        }
        Files.createDirectories(outRoot);
        Files.deleteIfExists(outRoot.resolve("status.txt"));
        LOGGER.info("[demo] {} run(s): {} at {} frame(s) per tick", runs.size(),
                runs.stream().map(Run::dirName).toList(), framesPerTick);

        DemoClock.session = true;
        DemoHud.register();
        ClientTickEvents.START_CLIENT_TICK.register(DemoDirector::startTick);
        ClientTickEvents.END_CLIENT_TICK.register(DemoDirector::endTick);
    }

    // ---- client ticks ----

    private static void startTick(Minecraft minecraft) {
        if (phase != Phase.RECORDING || minecraft.player == null) {
            return;
        }
        for (DemoScene.Action action : current.scene.script) {
            if (action.tick == ticksDone && current.has(action)) {
                apply(minecraft, action);
            }
        }
        holdKeys(minecraft);
        float[] rotation = current.scene.cameraAt(ticksDone);
        rotate(minecraft.player, rotation[0], rotation[1]);
    }

    private static void endTick(Minecraft minecraft) {
        try {
            switch (phase) {
                case WAITING -> waitForWorld(minecraft);
                case SETTLING -> settle(minecraft);
                case RECORDING -> {
                    ticksDone++;
                    if (attackTarget != null && brokenAtTick < 0 && minecraft.level != null
                            && minecraft.level.getBlockState(attackTarget).isAir()) {
                        brokenAtTick = ticksDone - 1;
                        LOGGER.info("[demo] Target {} broken on the client at tick {}", attackTarget.toShortString(),
                                brokenAtTick);
                    }
                    LOGGER.info("[demo] tick {}: client ticks {}, server ticks {}", ticksDone - 1, ticksDone,
                            DemoClock.serverTicks);
                }
                case FLUSHING -> flush(minecraft);
                case STOPPING -> {
                    if (WRITER.idle()) {
                        WRITER.shutdown();
                        LOGGER.info("[demo] Done, closing the game");
                        minecraft.stop();
                    }
                }
            }
        } catch (Exception e) {
            fail(e.toString());
            LOGGER.error("[demo] Recording failed", e);
        }
    }

    private static void waitForWorld(Minecraft minecraft) throws Exception {
        applyOptions(minecraft);
        if (minecraft.level == null || minecraft.player == null || minecraft.getSingleplayerServer() == null) {
            return;
        }
        if (minecraft.screen != null) {
            minecraft.setScreen(null);
        }
        if (!windowReady(minecraft)) {
            return;
        }
        setUp(minecraft, runs.getFirst());
    }

    private static void settle(Minecraft minecraft) throws Exception {
        waitTicks++;
        releaseKeys(minecraft);
        float[] rotation = current.scene.cameraAt(0);
        rotate(minecraft.player, rotation[0], rotation[1]);
        boolean sectionsReady = minecraft.levelRenderer.hasRenderedAllSections();
        if (waitTicks >= SETTLE_TICKS && windowReady(minecraft) && minecraft.player.onGround()
                && (sectionsReady || waitTicks >= MAX_SETTLE_TICKS)) {
            if (!sectionsReady) {
                LOGGER.warn("[demo] Recording before every chunk section finished compiling");
            }
            startRecording(minecraft);
        }
    }

    private static void flush(Minecraft minecraft) throws Exception {
        if (!WRITER.idle()) {
            return;
        }
        if (WRITER.error() != null) {
            throw new IllegalStateException(WRITER.error());
        }
        int duration = current.scene.duration;
        boolean exact = ticksDone == duration && DemoClock.serverTicks == duration
                && frame == duration * framesPerTick;
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("scene", current.scene.name);
        meta.put("variant", current.variant);
        meta.put("frames", frame);
        meta.put("fps", 20 * framesPerTick);
        meta.put("framesPerTick", framesPerTick);
        meta.put("width", WIDTH);
        meta.put("height", HEIGHT);
        meta.put("clientTicks", ticksDone);
        meta.put("serverTicks", DemoClock.serverTicks);
        meta.put("targetBrokenAtTick", brokenAtTick);
        Files.writeString(frameDir.resolve("meta.json"), new GsonBuilder().setPrettyPrinting().create().toJson(meta));
        if (exact) {
            LOGGER.info("[demo] {}: {} frames, {} client ticks, {} server ticks", current.dirName(), frame,
                    ticksDone, DemoClock.serverTicks);
        } else {
            throw new IllegalStateException("Tick mismatch in " + current.dirName() + ": " + frame + " frames, "
                    + ticksDone + " client ticks, " + DemoClock.serverTicks + " server ticks, expected "
                    + duration);
        }
        runIndex++;
        if (runIndex < runs.size()) {
            setUp(minecraft, runs.get(runIndex));
        } else {
            Files.writeString(outRoot.resolve("status.txt"), "ok\n");
            phase = Phase.STOPPING;
        }
    }

    // ---- scene setup ----

    private static void setUp(Minecraft minecraft, Run run) {
        current = run;
        DemoScene scene = run.scene;
        LOGGER.info("[demo] Setting up {}", run.dirName());
        DemoHud.show(scene.hud);
        QuickMineHud.clear();
        if (!QuickMineClientConfig.shapeHintShown()) {
            // The one-time shape tip would land in whichever scene records first.
            QuickMineClientConfig.markShapeHintShown();
        }
        DemoClock.recordedMillis = -1;

        float[] start = scene.cameraAt(0);
        List<String> commands = new ArrayList<>(List.of(
                "difficulty peaceful", "time set noon", "weather clear", "setworldspawn 0 -63 0",
                "gamemode creative @a", "kill @e[type=!player]", "fill -16 -63 -8 16 -40 24 air"));
        commands.addAll(scene.setup);
        commands.addAll(List.of("kill @e[type=!player]", "clear @a", "effect clear @a",
                "xp set @a 0 levels", "xp set @a 0 points",
                "item replace entity @a hotbar.0 with " + scene.tool,
                String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f %.2f %.2f", scene.player.x, scene.player.y,
                        scene.player.z, start[0], start[1]),
                "gamemode survival @a"));
        IntegratedServer server = minecraft.getSingleplayerServer();
        server.executeBlocking(() -> {
            GameRules rules = server.overworld().getGameRules();
            rules.set(GameRules.ADVANCE_TIME, false, server);
            rules.set(GameRules.ADVANCE_WEATHER, false, server);
            rules.set(GameRules.SPAWN_MOBS, false, server);
            rules.set(GameRules.SPAWN_MONSTERS, false, server);
            rules.set(GameRules.SPAWN_PHANTOMS, false, server);
            rules.set(GameRules.SPAWN_PATROLS, false, server);
            rules.set(GameRules.SPAWN_WANDERING_TRADERS, false, server);
            rules.set(GameRules.RANDOM_TICK_SPEED, 0, server);
            rules.set(GameRules.SEND_COMMAND_FEEDBACK, false, server);
            rules.set(GameRules.LOG_ADMIN_COMMANDS, false, server);
            rules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, server);
            rules.set(GameRules.LOCATOR_BAR, false, server);
            rules.set(GameRules.FALL_DAMAGE, false, server);
            for (String command : commands) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
            }
        });
        minecraft.player.getInventory().setSelectedSlot(0);
        rotate(minecraft.player, start[0], start[1]);
        waitTicks = 0;
        phase = Phase.SETTLING;
    }

    private static void startRecording(Minecraft minecraft) throws Exception {
        frameDir = outRoot.resolve(current.dirName());
        Files.createDirectories(frameDir);
        try (Stream<Path> old = Files.list(frameDir)) {
            for (Path file : old.toList()) {
                Files.delete(file);
            }
        }
        ((MultiPlayerGameModeAccessor) minecraft.gameMode).quickmineDemo$setDestroyDelay(0);
        frame = 0;
        ticksDone = 0;
        captureThisFrame = false;
        attackTarget = null;
        brokenAtTick = -1;
        HELD.clear();
        baseMillis = System.currentTimeMillis();
        DemoClock.recordedMillis = baseMillis;
        DemoClock.lock(minecraft.getSingleplayerServer());
        phase = Phase.RECORDING;
        LOGGER.info("[demo] Recording {} ({} ticks) to {}", current.dirName(), current.scene.duration, frameDir);
    }

    // ---- frames (render thread, called from mixins) ----

    /** How many client ticks this frame runs; steps the server first when it runs one. */
    public static int onAdvanceTime() {
        if (phase != Phase.RECORDING || WRITER.busy()) {
            captureThisFrame = false;
            return 0;
        }
        captureThisFrame = true;
        int sub = frame % framesPerTick;
        // (sub + 1) / n: the last frame of a tick shows that tick's state, so blocks and entities line up.
        DemoClock.partialTick = (sub + 1f) / framesPerTick;
        if (sub != 0) {
            return 0;
        }
        try {
            DemoClock.stepServer();
        } catch (Exception e) {
            fail(e.toString());
            return 0;
        }
        return 1;
    }

    public static void beforeRender(Minecraft minecraft) {
        if (phase == Phase.RECORDING && captureThisFrame && minecraft.player != null) {
            float[] rotation = current.scene.cameraAt(ticksDone - 1 + DemoClock.partialTick);
            rotate(minecraft.player, rotation[0], rotation[1]);
        }
    }

    public static void afterRender(Minecraft minecraft) {
        if (phase != Phase.RECORDING || !captureThisFrame) {
            return;
        }
        captureThisFrame = false;
        WRITER.capture(minecraft, frameDir.resolve(String.format(Locale.ROOT, "%05d.png", frame)), WIDTH, HEIGHT);
        frame++;
        DemoClock.recordedMillis = baseMillis + frame * 50L / framesPerTick;
        if (frame >= current.scene.duration * framesPerTick) {
            releaseKeys(minecraft);
            DemoClock.unlock();
            phase = Phase.FLUSHING;
        }
    }

    public static boolean showHand() {
        return current == null || current.scene.hand;
    }

    public static boolean showQuickMineHud() {
        return DemoHud.shows("quickmine");
    }

    // ---- input ----

    private static void apply(Minecraft minecraft, DemoScene.Action action) {
        if (action.press != null) {
            KeyMapping key = key(minecraft, action.press);
            HELD.add(action.press);
            // isDown() for holding, plus a click because the handlers also read consumeClick().
            KeyMapping.click(KeyBindingHelper.getBoundKeyOf(key));
            key.setDown(true);
            if (action.press.equals("attack") && minecraft.hitResult != null
                    && minecraft.hitResult.getType() == HitResult.Type.BLOCK) {
                attackTarget = ((BlockHitResult) minecraft.hitResult).getBlockPos();
            }
        }
        if (action.release != null) {
            HELD.remove(action.release);
            key(minecraft, action.release).setDown(false);
        }
        if (action.command != null) {
            IntegratedServer server = minecraft.getSingleplayerServer();
            server.execute(() -> server.getCommands().performPrefixedCommand(
                    server.createCommandSourceStack(), action.command));
        }
        LOGGER.info("[demo] tick {}: {}", ticksDone, action.press != null ? "press " + action.press
                : action.release != null ? "release " + action.release : "command " + action.command);
    }

    private static KeyMapping key(Minecraft minecraft, String name) {
        return switch (name) {
            case "quickmine" -> KeyBindings.QUICKMINE_KEY;
            case "attack" -> minecraft.options.keyAttack;
            case "use" -> minecraft.options.keyUse;
            default -> throw new IllegalArgumentException("Unknown key '" + name + "' in " + current.scene.name);
        };
    }

    /** Re-applies the scripted keys every tick, so focus changes or real keys cannot override them. */
    private static void holdKeys(Minecraft minecraft) {
        for (String name : List.of("quickmine", "attack", "use")) {
            key(minecraft, name).setDown(HELD.contains(name));
        }
    }

    private static void releaseKeys(Minecraft minecraft) {
        HELD.clear();
        holdKeys(minecraft);
    }

    private static void rotate(LocalPlayer player, float yaw, float pitch) {
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
        player.setYHeadRot(yaw);
        player.yBodyRot = yaw;
    }

    // ---- options, window, errors ----

    public static void applyOptions(Minecraft minecraft) {
        if (optionsApplied) {
            return;
        }
        optionsApplied = true;
        Options options = minecraft.options;
        options.fov().set(70);
        options.cloudStatus().set(CloudStatus.OFF);
        options.guiScale().set(3); // the largest scale 1280x720 allows
        options.bobView().set(false);
        options.prioritizeChunkUpdates().set(PrioritizeChunkUpdates.NEARBY);
        options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
        options.framerateLimit().set(260);
        options.enableVsync().set(false);
        options.renderDistance().set(8);
        options.simulationDistance().set(5);
        options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
        options.pauseOnLostFocus = false;
        options.hideGui = false;
        options.tutorialStep = TutorialSteps.NONE;
        options.onboardAccessibility = false;
        options.skipMultiplayerWarning = true;
        options.save();
        minecraft.resizeDisplay();
    }

    /** The framebuffer must be exactly 1280x720; Windows display scaling can change the window size. */
    private static boolean windowReady(Minecraft minecraft) {
        Window window = minecraft.getWindow();
        if (window.getWidth() == WIDTH && window.getHeight() == HEIGHT) {
            return true;
        }
        waitTicks++;
        if (waitTicks > 200) {
            throw new IllegalStateException("Framebuffer is " + window.getWidth() + "x" + window.getHeight()
                    + ", could not resize it to " + WIDTH + "x" + HEIGHT);
        }
        if (waitTicks % 20 == 1) {
            int[] w = new int[1];
            int[] h = new int[1];
            GLFW.glfwGetWindowSize(window.handle(), w, h);
            double scaleX = (double) window.getWidth() / Math.max(1, w[0]);
            double scaleY = (double) window.getHeight() / Math.max(1, h[0]);
            LOGGER.info("[demo] Framebuffer {}x{} (window {}x{}), resizing", window.getWidth(), window.getHeight(),
                    w[0], h[0]);
            GLFW.glfwSetWindowSize(window.handle(), (int) Math.round(WIDTH / scaleX),
                    (int) Math.round(HEIGHT / scaleY));
        }
        return false;
    }

    private static void fail(String message) {
        LOGGER.error("[demo] {}", message);
        DemoClock.unlock();
        try {
            Files.writeString(outRoot.resolve("status.txt"), "error: " + message + "\n");
        } catch (IOException ignored) {
            // The log has the error too.
        }
        phase = Phase.STOPPING;
    }

    private DemoDirector() {
    }
}
