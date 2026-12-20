package net.thonyy.quickmine.demo;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * One demo scene, loaded from {@code demo/scenes/<name>.json}. Ticks are game ticks (20 per second)
 * counted from the start of the recording.
 */
public final class DemoScene {
    static final String DEFAULT_TOOL =
            "minecraft:netherite_pickaxe[enchantments={\"minecraft:efficiency\":5}]";

    public String name;
    /** Total recorded ticks. */
    public int duration = 60;
    /** HUD parts to keep: "crosshair", "hotbar", "bars", "actionbar", "quickmine". Everything else is hidden. */
    public List<String> hud = new ArrayList<>();
    /** Whether the first-person hand (with the tool) is drawn. */
    public boolean hand = true;
    /** Server commands run in creative after the scene area is cleared. */
    public List<String> setup = new ArrayList<>();
    /** Item put in hotbar slot 1 (item argument of /item). */
    public String tool = DEFAULT_TOOL;
    public Position player = new Position();
    /** Yaw/pitch keyframes, eased between ticks. */
    public List<CameraKey> camera = new ArrayList<>();
    public List<Action> script = new ArrayList<>();
    /** Recorded once per variant (e.g. "vanilla", "quickmine"); empty records the scene once. */
    public List<String> variants = new ArrayList<>();
    /** Optional captions, used by tools/demo/record.ps1 -Captions. */
    public List<Caption> captions = new ArrayList<>();

    public static final class Position {
        public double x = 0.5;
        public double y = -63;
        public double z = 0.5;
    }

    public static final class CameraKey {
        public int tick;
        public float yaw;
        public float pitch;
    }

    /** One step of the input script: press or release a key, or run a server command. */
    public static final class Action {
        public int tick;
        /** "quickmine" (the QuickMine key) or "attack" (the attack/mine key). */
        public String press;
        public String release;
        public String command;
        /** Only in this variant, when the scene has variants. */
        public String variant;
    }

    public static final class Caption {
        public int from;
        public int to;
        public String text;
    }

    static DemoScene load(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file)) {
            DemoScene scene = new Gson().fromJson(reader, DemoScene.class);
            if (scene == null) {
                throw new IOException("Empty scene file " + file);
            }
            if (scene.name == null) {
                String fileName = file.getFileName().toString();
                scene.name = fileName.substring(0, fileName.length() - ".json".length());
            }
            if (scene.camera.isEmpty()) {
                scene.camera.add(new CameraKey());
            }
            scene.camera.sort((a, b) -> Integer.compare(a.tick, b.tick));
            return scene;
        }
    }

    /** Camera rotation at a fractional tick, eased (smoothstep) between keyframes. */
    float[] cameraAt(double tick) {
        CameraKey first = camera.getFirst();
        if (tick <= first.tick) {
            return new float[]{first.yaw, first.pitch};
        }
        for (int i = 1; i < camera.size(); i++) {
            CameraKey a = camera.get(i - 1);
            CameraKey b = camera.get(i);
            if (tick <= b.tick) {
                double t = (tick - a.tick) / Math.max(1, b.tick - a.tick);
                double eased = t * t * (3 - 2 * t);
                return new float[]{
                        (float) (a.yaw + (b.yaw - a.yaw) * eased),
                        (float) (a.pitch + (b.pitch - a.pitch) * eased)};
            }
        }
        CameraKey last = camera.getLast();
        return new float[]{last.yaw, last.pitch};
    }
}
