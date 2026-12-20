package net.thonyy.quickmine.demo.mixin;

import net.minecraft.client.server.IntegratedServer;
import net.thonyy.quickmine.demo.DemoClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/** Parks the server before each tick while recording, so it ticks once per recorder step. */
@Mixin(IntegratedServer.class)
abstract class IntegratedServerMixin {
    @Inject(method = "tickServer", at = @At("HEAD"))
    private void quickmineDemo$waitForStep(BooleanSupplier haveTime, CallbackInfo ci) {
        DemoClock.beforeServerTick((IntegratedServer) (Object) this);
    }
}
