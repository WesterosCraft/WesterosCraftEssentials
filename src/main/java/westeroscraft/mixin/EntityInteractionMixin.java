package westeroscraft.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.restriction.ItemRestrictionManager;

/**
 * Right-click on an entity with a held item — "use" mode.
 * Armor stands take items through a separate method, see {@link ArmorStandMixin}.
 */
@Mixin(Player.class)
public abstract class EntityInteractionMixin {

    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void wce$checkEntityInteract(Entity target, InteractionHand hand,
                                         CallbackInfoReturnable<InteractionResult> cir) {
        if (!((Object) this instanceof ServerPlayer player)) return;
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) return;
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (ItemRestrictionManager.checkAndDeny(player, itemId, "use")) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
