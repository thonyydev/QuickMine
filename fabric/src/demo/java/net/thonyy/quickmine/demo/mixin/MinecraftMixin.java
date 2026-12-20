package net.thonyy.quickmine.demo.mixin;

import net.minecraft.client.Minecraft;
import net.thonyy.quickmine.demo.DemoClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Activation and preview need an active window; the recording must work while another window has focus. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "isWindowActive", at = @At("HEAD"), cancellable = true)
    private void quickmineDemo$alwaysActive(CallbackInfoReturnable<Boolean> cir) {
        if (DemoClock.session()) {
            cir.setReturnValue(true);
        }
    }
}
