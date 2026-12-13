package westeroscraft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import westeroscraft.config.WesterosCraftConfig;

// Chunks random-tick the fluid separately from the block, so LiquidBlockMixin alone
// doesn't stop lava from starting fires
@Mixin(LavaFluid.class)
public abstract class LavaFluidMixin {

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void onRandomTick(Level level, BlockPos pos, FluidState state, RandomSource random, CallbackInfo ci) {
        if (WesterosCraftConfig.disableFluidTicking) {
            ci.cancel();
        }
    }
}
