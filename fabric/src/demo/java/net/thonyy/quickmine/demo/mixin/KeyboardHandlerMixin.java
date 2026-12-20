package net.thonyy.quickmine.demo.mixin;

import net.minecraft.client.KeyboardHandler;
import net.thonyy.quickmine.demo.DemoClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Real key presses would open menus or change keys mid-recording. */
@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {
    @Inject(method = {"keyPress", "charTyped"}, at = @At("HEAD"), cancellable = true)
    private void quickmineDemo$ignoreKeyboard(CallbackInfo ci) {
        if (DemoClock.session()) {
            ci.cancel();
        }
    }
}
