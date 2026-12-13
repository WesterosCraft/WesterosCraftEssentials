package westeroscraft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import westeroscraft.config.WesterosCraftConfig;

// LiquidBlockMixin stops most fluid ticks from being scheduled, but neighbour updates and
// waterlogged blocks still schedule them. All spreading and draining goes through this method.
@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void onTick(Level level, BlockPos pos, FluidState state, CallbackInfo ci) {
        if (WesterosCraftConfig.disableFluidTicking) {
            ci.cancel();
        }
    }
}
