package westeroscraft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import westeroscraft.adventure.AdventureProtection;

/** Stops water bottles thrown by adventure-mode players putting out fires, candles and campfires. */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionMixin {
    @Inject(method = "dowseFire", at = @At("HEAD"), cancellable = true)
    private void wce$protectFires(BlockPos pos, CallbackInfo ci) {
        if (AdventureProtection.isRestricted(((ThrownPotion) (Object) this).getOwner())) {
            ci.cancel();
        }
    }
}
