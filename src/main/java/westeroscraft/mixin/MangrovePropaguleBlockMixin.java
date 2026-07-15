package westeroscraft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import westeroscraft.config.WesterosCraftConfig;

// MangrovePropaguleBlock overrides SaplingBlock.randomTick without calling super
// (hanging propagules age their own way), so SaplingBlockMixin doesn't cover it
@Mixin(MangrovePropaguleBlock.class)
public abstract class MangrovePropaguleBlockMixin {
    protected MangrovePropaguleBlockMixin() {}

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void onRandomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (WesterosCraftConfig.disableSaplingGrowth) {
            ci.cancel();
        }
    }
}
