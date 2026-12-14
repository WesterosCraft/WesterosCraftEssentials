package westeroscraft.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.adventure.AdventureProtection;
import westeroscraft.restriction.ItemRestrictionManager;

/**
 * Right-click on an armor stand: "use" mode for the held item. Adventure-mode players can't swap
 * or take armor at all when protectFromAdventurePlayers is on, even with an empty hand.
 */
@Mixin(ArmorStand.class)
public abstract class ArmorStandMixin {

    @Inject(method = "interactAt", at = @At("HEAD"), cancellable = true)
    private void wce$checkInteractAt(Player player, Vec3 hitPos, InteractionHand hand,
                                     CallbackInfoReturnable<InteractionResult> cir) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        if (ItemRestrictionManager.checkAndDenyItem(serverPlayer, serverPlayer.getItemInHand(hand), ItemRestrictionManager.MODE_USE)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
        if (AdventureProtection.isRestricted(serverPlayer)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
