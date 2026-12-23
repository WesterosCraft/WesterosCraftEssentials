package westeroscraft.mixin;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops a stray chunk appearing when a player changes world. Minecraft remembers the block a player
 * stands on, keeps it through the change, and reads it on the first tick in the new world. That
 * generates and saves a chunk there, often far outside the border. The next move finds the block
 * underfoot again, so forgetting the old one changes nothing else.
 */
@Mixin(Entity.class)
public abstract class SupportingBlockMixin {
    @Shadow
    public Optional<BlockPos> mainSupportingBlockPos;

    @Inject(method = "setLevel", at = @At("TAIL"))
    private void wce$forgetSupportingBlock(Level level, CallbackInfo ci) {
        this.mainSupportingBlockPos = Optional.empty();
    }
}
