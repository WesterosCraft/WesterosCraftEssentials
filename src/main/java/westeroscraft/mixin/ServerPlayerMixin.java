package westeroscraft.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import westeroscraft.adventure.GameModeEnforcer;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    @WrapMethod(method = "changeDimension")
    private Entity onDimensionChange(DimensionTransition transition, Operation<Entity> original) {
        Level before = ((ServerPlayer) (Object) this).level();
        Entity result = original.call(transition);
        // Minecraft also uses this method for some teleports within one world
        if (result instanceof ServerPlayer returnedPlayer && returnedPlayer.level() != before) {
            // Enforce game mode after successful dimension change
            GameModeEnforcer.enforceGameMode(returnedPlayer, "DIMENSION_CHANGE");
        }
        return result;
    }
}
