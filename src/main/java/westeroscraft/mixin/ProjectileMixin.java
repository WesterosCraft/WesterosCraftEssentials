package westeroscraft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.adventure.AdventureProtection;

/**
 * Stops things an adventure-mode player shoots or throws from breaking decorated pots and chorus
 * flowers, lighting campfires and candles, or setting off TNT. Buttons, bells and targets still react.
 */
@Mixin(Projectile.class)
public abstract class ProjectileMixin {
    @Inject(method = "mayInteract", at = @At("HEAD"), cancellable = true)
    private void wce$protectBlocks(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (AdventureProtection.isRestricted(((Projectile) (Object) this).getOwner())) {
            cir.setReturnValue(false);
        }
    }
}
