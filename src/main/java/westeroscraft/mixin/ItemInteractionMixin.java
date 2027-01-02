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
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.adventure.AdventureProtection;
import westeroscraft.restore.AutoRestoreManager;
import westeroscraft.restore.WesterosDoors;
import westeroscraft.restriction.ItemRestrictionManager;
import westeroscraft.restriction.MenuGuard;

/**
 * Intercepts item use and block interaction on the server side.
 * Delegates to ItemRestrictionManager for group-aware permission checks.
 */
@Mixin(ServerPlayerGameMode.class)
public class ItemInteractionMixin {

    /** Set when the current click ignored a denied item and carried on as if empty-handed. */
    @Unique
    private boolean wce$skippedItem;

    /** Set when the current click ignored the held item because the player is in adventure mode. */
    @Unique
    private boolean wce$protectedBlock;

    /**
     * Right-click in air — "use" mode.
     */
    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void wce$checkItemUse(ServerPlayer player, Level level, ItemStack stack,
                                   InteractionHand hand,
                                   CallbackInfoReturnable<InteractionResult> cir) {
        if (ItemRestrictionManager.checkAndDenyItem(player, stack, ItemRestrictionManager.MODE_USE)) {
            cir.setReturnValue(InteractionResult.FAIL);
        } else if (AdventureProtection.isRestricted(player) && AdventureProtection.placesWhenUsed(stack.getItem())) {
            // The client may already have used up the item
            player.containerMenu.sendAllDataToRemote();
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
        BlockState before = level.getBlockState(hitResult.getBlockPos());
        if (!skipsBlock && AdventureProtection.isRestricted(player) && AdventureProtection.isChangedByClick(before.getBlock())) {
            // The client may already show the plant or berries in the player's hand
            player.containerMenu.sendAllDataToRemote();
            return InteractionResult.FAIL;
        }
        AbstractContainerMenu menuBefore = player.containerMenu;
        wce$skippedItem = false;
        wce$protectedBlock = false;
        InteractionResult result = MenuGuard.whileClicking(player, blockId, () -> original.call(player, level, stack, hand, hitResult));
        if (wce$protectedBlock) {
            // The client may have assumed the item was used up
            player.containerMenu.sendAllDataToRemote();
        }
        if (wce$skippedItem && result.consumesAction()) {
            boolean blockReacted = level.getBlockState(hitResult.getBlockPos()) != before
                || player.containerMenu != menuBefore
                || before.getMenuProvider(level, hitResult.getBlockPos()) != null
                || before.getBlock() instanceof BellBlock || before.getBlock() instanceof BedBlock;
            if (blockReacted) {
                // The client may have assumed the item was used up
                player.containerMenu.sendAllDataToRemote();
            } else {
                // Some blocks, like an empty flower pot, accept an empty-handed click but do nothing
                ItemRestrictionManager.checkAndDenyItem(player, stack, ItemRestrictionManager.MODE_INTERACT);
            }
        }
        return result;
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
        // Adventure-mode players can't fill, empty, plant, shear or light anything with the item they hold
        if (!stack.isEmpty() && AdventureProtection.isRestricted(player)) {
            wce$protectedBlock = true;
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer serverPlayer
                && ItemRestrictionManager.isItemDenied(serverPlayer, stack, ItemRestrictionManager.MODE_INTERACT)) {
            wce$skippedItem = true;
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return original.call(state, stack, level, player, hand, hitResult);
    }

    /** WesterosBlocks' half, tall and big doors, for auto-restore. Minecraft's own doors have their own mixin. */
    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;useWithoutItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult wce$restoreWesterosDoors(BlockState state, Level level, Player player, BlockHitResult hitResult,
                                                       Operation<InteractionResult> original) {
        InteractionResult result = original.call(state, level, player, hitResult);
        if (result.consumesAction() && player instanceof ServerPlayer serverPlayer && WesterosDoors.isDoor(state)) {
            AutoRestoreManager.afterWesterosDoorClick(serverPlayer, level, hitResult.getBlockPos(), state);
        }
        return result;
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
