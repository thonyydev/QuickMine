package net.thonyy.quickmine.demo.mixin;

import net.thonyy.quickmine.demo.DemoClock;
import net.thonyy.quickmine.demo.DemoDirector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** While recording, the client runs exactly the ticks the recorder asks for, at a fixed partial tick. */
@Mixin(targets = "net.minecraft.client.DeltaTracker$Timer")
abstract class TimerMixin {
    @Inject(method = "advanceTime", at = @At("RETURN"), cancellable = true)
    private void quickmineDemo$lockstep(long time, boolean advanceGameTime, CallbackInfoReturnable<Integer> cir) {
        if (DemoClock.locked()) {
            cir.setReturnValue(DemoDirector.onAdvanceTime());
        }
    }

    @Inject(method = "getGameTimeDeltaPartialTick", at = @At("HEAD"), cancellable = true)
    private void quickmineDemo$fixedPartial(boolean runsNormally, CallbackInfoReturnable<Float> cir) {
        if (DemoClock.locked()) {
            cir.setReturnValue(DemoClock.partialTick());
        }
    }
}
