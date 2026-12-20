package net.thonyy.quickmine.demo.mixin;

import net.minecraft.client.MouseHandler;
import net.thonyy.quickmine.demo.DemoClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The real mouse is ignored during the demo; the script drives the camera and the keys. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Inject(method = {"onButton", "onScroll", "onMove", "handleAccumulatedMovement", "grabMouse"},
            at = @At("HEAD"), cancellable = true)
    private void quickmineDemo$ignoreMouse(CallbackInfo ci) {
        if (DemoClock.session()) {
            ci.cancel();
        }
    }

    /** Vanilla only continues an attack while the mouse is grabbed. */
    @Inject(method = "isMouseGrabbed", at = @At("HEAD"), cancellable = true)
    private void quickmineDemo$grabbed(CallbackInfoReturnable<Boolean> cir) {
        if (DemoClock.session()) {
            cir.setReturnValue(true);
        }
    }
}
