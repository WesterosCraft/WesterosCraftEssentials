package westeroscraft.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import westeroscraft.restriction.MenuGuard;

import java.util.OptionalInt;

/** Enforces container_menu rules at the point where the menu would open. */
@Mixin(ServerPlayer.class)
public abstract class MenuOpenMixin {

    @Inject(method = "openMenu", at = @At("HEAD"), cancellable = true)
    private void wce$checkMenuOpen(MenuProvider provider, CallbackInfoReturnable<OptionalInt> cir) {
        if (provider != null && MenuGuard.denies((ServerPlayer) (Object) this)) {
            cir.setReturnValue(OptionalInt.empty());
        }
    }
}
