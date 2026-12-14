package westeroscraft.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.config.WesterosCraftConfig;

/**
 * Ignores the can_break and can_place_on item data that lets adventure-mode players build.
 * Anyone with creative can put it on an item and carry that item into another world.
 * Both methods are only used for players who can't build.
 */
@Mixin(ItemStack.class)
public abstract class AdventureItemMixin {

    @Inject(method = {"canBreakBlockInAdventureMode", "canPlaceOnBlockInAdventureMode"}, at = @At("HEAD"), cancellable = true)
    private void wce$ignoreAdventureData(BlockInWorld block, CallbackInfoReturnable<Boolean> cir) {
        if (WesterosCraftConfig.protectFromAdventurePlayers) {
            cir.setReturnValue(false);
        }
    }
}
