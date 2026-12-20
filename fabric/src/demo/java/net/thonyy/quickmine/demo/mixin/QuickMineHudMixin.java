package net.thonyy.quickmine.demo.mixin;

import net.thonyy.quickmine.client.QuickMineHud;
import net.thonyy.quickmine.demo.DemoClock;
import net.thonyy.quickmine.demo.DemoDirector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Per scene, shows or hides the QuickMine HUD (preview count, result message), and runs its fade on
 * recorded time instead of the wall clock, so it lasts the same number of frames however slow the capture is.
 */
@Mixin(value = QuickMineHud.class, remap = false)
abstract class QuickMineHudMixin {
    @Inject(method = "lambda$register$0", at = @At("HEAD"), cancellable = true)
    private static void quickmineDemo$hide(CallbackInfo ci) {
        if (DemoClock.session() && !DemoDirector.showQuickMineHud()) {
            ci.cancel();
        }
    }

    @Redirect(method = {"lambda$register$0", "show"},
            at = @At(value = "INVOKE", target = "Ljava/lang/System;currentTimeMillis()J"))
    private static long quickmineDemo$recordedTime() {
        return DemoClock.millis();
    }
}
