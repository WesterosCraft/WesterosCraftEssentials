package westeroscraft.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.adventure.AdventureProtection;

/**
 * Stops adventure-mode players hurting mobs or breaking vehicles, armor stands, leads and end
 * crystals, directly or with a projectile. Every vanilla entity checks this before taking damage.
 * Fighting other players is unaffected.
 */
@Mixin(Entity.class)
public abstract class EntityProtectionMixin {

    @Inject(method = "isInvulnerableTo", at = @At("HEAD"), cancellable = true)
    private void wce$protectFromAdventurePlayers(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof Player) && AdventureProtection.isRestricted(source.getEntity())) {
            cir.setReturnValue(true);
        }
    }
}
