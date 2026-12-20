package net.thonyy.quickmine.demo.mixin;

import com.mojang.realmsclient.client.RealmsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.main.GameConfig;
import net.minecraft.client.quickplay.QuickPlay;
import net.thonyy.quickmine.demo.DemoClock;
import net.thonyy.quickmine.demo.DemoDirector;
import net.thonyy.quickmine.demo.DemoWorlds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** --quickPlaySingleplayer only opens existing worlds; create the demo world the first time. */
@Mixin(QuickPlay.class)
abstract class QuickPlayMixin {
    @Inject(method = "connect", at = @At("HEAD"), cancellable = true)
    private static void quickmineDemo$createWorld(Minecraft minecraft, GameConfig.QuickPlayVariant variant,
                                                  RealmsClient realms, CallbackInfo ci) {
        if (!DemoClock.session()) {
            return;
        }
        DemoDirector.applyOptions(minecraft);
        if (variant instanceof GameConfig.QuickPlaySinglePlayerData singleplayer && singleplayer.worldId() != null
                && !minecraft.getLevelSource().levelExists(singleplayer.worldId())) {
            DemoWorlds.create(minecraft, singleplayer.worldId());
            ci.cancel();
        }
    }
}
