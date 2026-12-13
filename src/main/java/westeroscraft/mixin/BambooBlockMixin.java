package westeroscraft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.config.WesterosCraftConfig;

@Mixin(BambooStalkBlock.class)
public abstract class BambooBlockMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void onTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (WesterosCraftConfig.disableBambooSpread) {
            ci.cancel();
        }
    }

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void onRandomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (WesterosCraftConfig.disableBambooSpread) {
            ci.cancel();
        }
    }

    @Inject(method = "isRandomlyTicking", at = @At("HEAD"), cancellable = true)
    private void onIsRandomlyTicking(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (WesterosCraftConfig.disableBambooSpread) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void onCanSurvive(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (WesterosCraftConfig.bambooSurviveAny) {
            cir.setReturnValue(true);
        }
    }

    // Vanilla refuses to place bamboo on unsupported blocks before canSurvive is checked
    @Inject(method = "getStateForPlacement", at = @At("RETURN"), cancellable = true)
    private void onGetStateForPlacement(BlockPlaceContext context, CallbackInfoReturnable<BlockState> cir) {
        if (!WesterosCraftConfig.bambooSurviveAny || cir.getReturnValue() != null) return;
        BlockPos pos = context.getClickedPos();
        if (!context.getLevel().getFluidState(pos).isEmpty()) return;
        // Same choice vanilla makes on supported ground
        BlockState above = context.getLevel().getBlockState(pos.above());
        cir.setReturnValue(above.is(Blocks.BAMBOO)
            ? Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.AGE, above.getValue(BambooStalkBlock.AGE))
            : Blocks.BAMBOO_SAPLING.defaultBlockState());
    }
}
