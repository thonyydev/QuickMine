package net.thonyy.quickmine.demo;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/** Reads frames back from the GPU and writes them as PNG files on worker threads. */
final class FrameWriter {
    /** Frames read back or being encoded; the recorder waits when this many are in flight. */
    static final int MAX_IN_FLIGHT = 24;

    private final ExecutorService pool = Executors.newFixedThreadPool(4, runnable -> {
        Thread thread = new Thread(runnable, "QuickMine Demo PNG writer");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicReference<String> error = new AtomicReference<>();

    boolean busy() {
        return inFlight.get() >= MAX_IN_FLIGHT;
    }

    boolean idle() {
        return inFlight.get() == 0;
    }

    String error() {
        return error.get();
    }

    /** Queues a copy of the current frame. Must run on the render thread after the frame is drawn. */
    void capture(Minecraft minecraft, Path file, int expectedWidth, int expectedHeight) {
        inFlight.incrementAndGet();
        Screenshot.takeScreenshot(minecraft.getMainRenderTarget(), image -> {
            if (image.getWidth() != expectedWidth || image.getHeight() != expectedHeight) {
                error.compareAndSet(null, "Frame " + file.getFileName() + " is " + image.getWidth()
                        + "x" + image.getHeight() + ", expected " + expectedWidth + "x" + expectedHeight);
            }
            pool.execute(() -> write(image, file));
        });
    }

    private void write(NativeImage image, Path file) {
        try (image) {
            image.writeToFile(file);
        } catch (IOException e) {
            error.compareAndSet(null, "Could not write " + file + ": " + e.getMessage());
        } finally {
            inFlight.decrementAndGet();
        }
    }

    void shutdown() throws InterruptedException {
        pool.shutdown();
        pool.awaitTermination(1, TimeUnit.MINUTES);
    }
}
