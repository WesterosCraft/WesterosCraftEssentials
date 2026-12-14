package westeroscraft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FrogspawnBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import westeroscraft.config.WesterosCraftConfig;

// Only hatching is cancelled; tick still breaks frogspawn that is no longer on water
@Mixin(FrogspawnBlock.class)
public abstract class FrogspawnBlockMixin {
    @Inject(method = "hatchFrogspawn", at = @At("HEAD"), cancellable = true)
    private void onHatch(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (WesterosCraftConfig.disableEggHatching) {
            ci.cancel();
        }
    }
}
