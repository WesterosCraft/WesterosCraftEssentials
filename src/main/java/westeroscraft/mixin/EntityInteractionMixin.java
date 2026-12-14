package westeroscraft.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import westeroscraft.adventure.AdventureProtection;
import westeroscraft.restriction.ItemRestrictionManager;
import westeroscraft.restriction.MenuGuard;

/**
 * Right-click on an entity: "use" mode for the held item, and container_menu rules for
 * entities that hold items, like chest minecarts.
 * Armor stands take items through a separate method, see {@link ArmorStandMixin}.
 */
@Mixin(Player.class)
public abstract class EntityInteractionMixin {

    @WrapMethod(method = "interactOn")
    private InteractionResult wce$checkEntityInteract(Entity target, InteractionHand hand,
                                                      Operation<InteractionResult> original) {
        if (!((Object) this instanceof ServerPlayer player)) return original.call(target, hand);
        // Right-clicking a knot removes it and the lead
        if (target instanceof LeashFenceKnotEntity && AdventureProtection.isRestricted(player)) return InteractionResult.FAIL;
        if (!(target instanceof ContainerEntity)) return wce$interact(player, target, hand, original);
        String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        return MenuGuard.whileClicking(player, entityId, () -> wce$interact(player, target, hand, original));
    }

    /**
     * If the held item is denied, the click is made as if empty-handed, so that mounting a horse
     * or trading still works. The player is only told when that does nothing.
     */
    @Unique
    private static InteractionResult wce$interact(ServerPlayer player, Entity target, InteractionHand hand,
                                                  Operation<InteractionResult> original) {
        ItemStack held = player.getItemInHand(hand);
        if (!ItemRestrictionManager.isItemDenied(player, held, ItemRestrictionManager.MODE_USE)) {
            return original.call(target, hand);
        }

        InteractionResult result;
        player.setItemInHand(hand, ItemStack.EMPTY);
        try {
            result = original.call(target, hand);
        } finally {
            ItemStack received = player.getItemInHand(hand);
            player.setItemInHand(hand, held);
            if (!received.isEmpty()) player.getInventory().placeItemBackInInventory(received);
        }
        if (!result.consumesAction()) {
            ItemRestrictionManager.checkAndDenyItem(player, held, ItemRestrictionManager.MODE_USE);
            return InteractionResult.FAIL;
        }
        return result;
    }
}
