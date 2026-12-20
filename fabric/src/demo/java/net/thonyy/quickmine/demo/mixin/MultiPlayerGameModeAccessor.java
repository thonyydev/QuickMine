package net.thonyy.quickmine.demo.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Each scene starts like a fresh player, without the 5-tick pause left by the previous scene's last break. */
@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeAccessor {
    @Accessor("destroyDelay")
    void quickmineDemo$setDestroyDelay(int delay);
}
