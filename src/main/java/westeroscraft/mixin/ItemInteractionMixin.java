package westeroscraft.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.restriction.ItemRestrictionManager;
import westeroscraft.restriction.MenuGuard;

/**
 * Intercepts item use and block interaction on the server side.
 * Delegates to ItemRestrictionManager for group-aware permission checks.
 */
@Mixin(ServerPlayerGameMode.class)
public class ItemInteractionMixin {

    /**
     * Right-click in air — "use" mode.
     */
    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void wce$checkItemUse(ServerPlayer player, Level level, ItemStack stack,
                                   InteractionHand hand,
                                   CallbackInfoReturnable<InteractionResult> cir) {
        if (ItemRestrictionManager.checkAndDenyItem(player, stack, ItemRestrictionManager.MODE_USE)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    /**
     * Right-click on a block: "blocks" rules, and the target for container_menu rules.
     * Sneaking with an item skips the block and goes straight to the item, so block rules don't apply.
     */
    @WrapMethod(method = "useItemOn")
    private InteractionResult wce$checkBlockInteract(ServerPlayer player, Level level, ItemStack stack,
                                                     InteractionHand hand, BlockHitResult hitResult,
                                                     Operation<InteractionResult> original) {
        String blockId = BuiltInRegistries.BLOCK.getKey(level.getBlockState(hitResult.getBlockPos()).getBlock()).toString();
        boolean skipsBlock = player.isSecondaryUseActive()
            && !(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty());
        if (!skipsBlock && ItemRestrictionManager.checkAndDenyBlock(player, blockId)) {
            return InteractionResult.FAIL;
        }
        return MenuGuard.whileClicking(player, blockId, () -> original.call(player, level, stack, hand, hitResult));
    }

    /**
     * Using the held item on a block that reacts to it, like a bucket on a cauldron — "interact" mode.
     * If the item is denied the click carries on as if empty-handed, so doors and buttons still work.
     */
    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;"))
    private ItemInteractionResult wce$checkItemOnReactiveBlock(BlockState state, ItemStack stack, Level level, Player player,
                                                               InteractionHand hand, BlockHitResult hitResult,
                                                               Operation<ItemInteractionResult> original) {
        if (player instanceof ServerPlayer serverPlayer
                && ItemRestrictionManager.isItemDenied(serverPlayer, stack, ItemRestrictionManager.MODE_INTERACT)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return original.call(state, stack, level, player, hand, hitResult);
    }

    /**
     * The item's own action on a block, like placing it — "interact" mode.
     */
    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult wce$checkItemInteract(ItemStack stack, UseOnContext context,
                                                    Operation<InteractionResult> original) {
        if (context.getPlayer() instanceof ServerPlayer player
                && ItemRestrictionManager.checkAndDenyItem(player, stack, ItemRestrictionManager.MODE_INTERACT)) {
            return InteractionResult.FAIL;
        }
        return original.call(stack, context);
    }
}
