package net.thonyy.quickmine.demo;

import net.minecraft.server.MinecraftServer;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Lockstep between the client and the integrated server while a scene records. With the world
 * frozen by {@code /tick freeze}, each step runs {@code /tick step 1} and exactly one server tick,
 * then exactly one client tick, then {@code framesPerTick} frames with a fixed partial tick.
 */
public final class DemoClock {
    /** Input and window overrides are on for the whole demo session. */
    static volatile boolean session;
    /** Lockstep is on (only while a scene records). */
    static volatile boolean locked;

    private static final Semaphore SERVER_STEP = new Semaphore(0);
    private static final Semaphore SERVER_IDLE = new Semaphore(0);
    private static volatile MinecraftServer server;

    /** Client ticks the current frame runs (returned by DeltaTracker.Timer#advanceTime). */
    static int ticksThisFrame;
    static float partialTick;
    /** Milliseconds of recorded time, for animations that read the wall clock. */
    static volatile long recordedMillis = -1;

    static int serverTicks;

    public static boolean session() {
        return session;
    }

    public static boolean locked() {
        return locked;
    }

    public static int ticksThisFrame() {
        return ticksThisFrame;
    }

    public static float partialTick() {
        return partialTick;
    }

    public static long millis() {
        long recorded = recordedMillis;
        return recorded >= 0 ? recorded : System.currentTimeMillis();
    }

    /** Called on the server thread at the start of every integrated server tick. */
    public static void beforeServerTick(MinecraftServer current) {
        if (!locked) {
            return;
        }
        server = current;
        SERVER_IDLE.release();
        try {
            while (locked) {
                if (SERVER_STEP.tryAcquire(20, TimeUnit.MILLISECONDS)) {
                    run(current, "tick step 1");
                    serverTicks++;
                    return;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Freezes the world and parks the server before its next tick. */
    static void lock(MinecraftServer current) throws InterruptedException {
        current.executeBlocking(() -> run(current, "tick freeze"));
        SERVER_STEP.drainPermits();
        SERVER_IDLE.drainPermits();
        serverTicks = 0;
        locked = true;
        awaitIdle();
    }

    /** Runs one server tick and waits until it, and the packets it handled, are done. */
    static void stepServer() throws InterruptedException {
        // Give the local connection a moment to hand this tick's client packets to the server.
        Thread.sleep(2);
        SERVER_STEP.release();
        awaitIdle();
        // ...and the server's answer to the client.
        Thread.sleep(2);
    }

    private static void awaitIdle() throws InterruptedException {
        if (!SERVER_IDLE.tryAcquire(30, TimeUnit.SECONDS)) {
            throw new IllegalStateException("The integrated server did not finish a tick in 30 s");
        }
    }

    static void unlock() {
        // The parked server sees this within 20 ms and carries on without another step.
        locked = false;
        MinecraftServer current = server;
        if (current != null) {
            current.execute(() -> run(current, "tick unfreeze"));
        }
    }

    static void run(MinecraftServer current, String command) {
        current.getCommands().performPrefixedCommand(
                current.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private DemoClock() {
    }
}
