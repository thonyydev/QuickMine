package net.thonyy.quickmine.demo.mixin;

import net.minecraft.client.gui.components.toasts.ToastManager;
import net.thonyy.quickmine.demo.DemoClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Recipe and tutorial toasts would pop up over the scene. */
@Mixin(ToastManager.class)
abstract class ToastManagerMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void quickmineDemo$hideToasts(CallbackInfo ci) {
        if (DemoClock.session()) {
            ci.cancel();
        }
    }
}
