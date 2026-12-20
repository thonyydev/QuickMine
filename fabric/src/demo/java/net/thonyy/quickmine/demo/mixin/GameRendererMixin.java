package net.thonyy.quickmine.demo.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.thonyy.quickmine.demo.DemoClock;
import net.thonyy.quickmine.demo.DemoDirector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sets the camera before each frame, captures the finished frame (world + HUD) and hides the hand. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "render", at = @At("HEAD"))
    private void quickmineDemo$beforeFrame(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        DemoDirector.beforeRender(minecraft);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void quickmineDemo$captureFrame(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        DemoDirector.afterRender(minecraft);
    }

    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void quickmineDemo$hideHand(CallbackInfo ci) {
        if (DemoClock.session() && !DemoDirector.showHand()) {
            ci.cancel();
        }
    }
}
