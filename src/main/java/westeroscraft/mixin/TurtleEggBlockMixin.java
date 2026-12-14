package westeroscraft.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TurtleEggBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.adventure.AdventureProtection;

/** Stops adventure-mode players trampling turtle eggs, on foot or riding. */
@Mixin(TurtleEggBlock.class)
public abstract class TurtleEggBlockMixin {

    @Inject(method = "canDestroyEgg", at = @At("HEAD"), cancellable = true)
    private void wce$protectEggs(Level level, Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (AdventureProtection.isRestricted(entity) || AdventureProtection.isRestricted(entity.getFirstPassenger())) {
            cir.setReturnValue(false);
        }
    }
}
