package westeroscraft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.config.WesterosCraftConfig;

@Mixin(VineBlock.class) 
public abstract class VineBlockMixin {
	protected VineBlockMixin() {}

	@Inject(method = "randomTick", at = @At("HEAD"), cancellable=true)
    private void doRandomTick(BlockState blockState, ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource, CallbackInfo ci) {
		if (WesterosCraftConfig.disableVineGrowFade) {
			ci.cancel();
		}
	}

	@Inject(method = "canSurvive(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable=true)	
    private void doCanSurvive(BlockState bs, LevelReader lvl, BlockPos pos, CallbackInfoReturnable<Boolean> ci) {
		if (WesterosCraftConfig.vineSurviveAny) {
			ci.setReturnValue(true);
		}
	}

    // Vines drop unsupported faces on neighbour updates without consulting canSurvive
    @Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
    private void onUpdateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos, CallbackInfoReturnable<BlockState> cir) {
        if (WesterosCraftConfig.vineSurviveAny) {
            cir.setReturnValue(state);
        }
    }

    // With no supporting face vanilla refuses to place, so use the face the player is looking at
    @Inject(method = "getStateForPlacement", at = @At("RETURN"), cancellable = true)
    private void onGetStateForPlacement(BlockPlaceContext context, CallbackInfoReturnable<BlockState> cir) {
        if (!WesterosCraftConfig.vineSurviveAny) return;
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        BlockState result = cir.getReturnValue();
        if (result != null && result != existing) return;

        BlockState base = result != null ? result : ((VineBlock) (Object) this).defaultBlockState();
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction == Direction.DOWN) continue;
            BooleanProperty face = VineBlock.getPropertyForFace(direction);
            if (!base.getValue(face)) {
                cir.setReturnValue(base.setValue(face, true));
                return;
            }
        }
    }
}
