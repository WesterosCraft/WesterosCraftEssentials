package westeroscraft.mixin;

import net.minecraft.world.entity.vehicle.MinecartTNT;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import westeroscraft.config.WesterosCraftConfig;

@Mixin(MinecartTNT.class)
public abstract class MinecartTNTMixin {
    protected MinecartTNTMixin() {}

    @Inject(method = "explode(Lnet/minecraft/world/damagesource/DamageSource;D)V", at = @At("HEAD"), cancellable=true)
    private void doExplode(CallbackInfo ci) {
        if (WesterosCraftConfig.disableTNTExplode) {
            ci.cancel();
        }
    }
}
