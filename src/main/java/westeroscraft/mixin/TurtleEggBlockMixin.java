package westeroscraft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TurtleEggBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.adventure.AdventureProtection;
import westeroscraft.config.WesterosCraftConfig;

/** Stops turtle eggs hatching, and adventure-mode players trampling them on foot or riding. */
@Mixin(TurtleEggBlock.class)
public abstract class TurtleEggBlockMixin {

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void wce$stopHatching(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (WesterosCraftConfig.disableEggHatching) {
            ci.cancel();
        }
    }

    @Inject(method = "canDestroyEgg", at = @At("HEAD"), cancellable = true)
    private void wce$protectEggs(Level level, Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (AdventureProtection.isRestricted(entity) || AdventureProtection.isRestricted(entity.getFirstPassenger())) {
            cir.setReturnValue(false);
        }
    }
}
