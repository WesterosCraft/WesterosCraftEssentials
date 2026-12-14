package westeroscraft.mixin;

import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import westeroscraft.config.WesterosCraftConfig;

/**
 * Treats the randomTickSpeed game rule as 0 in every world, whatever it is set to. That stops
 * everything driven by random ticks, for every block including ones from other mods, and the
 * weather changes made in the same loop: water freezing, snow building up and cauldrons filling.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @ModifyVariable(method = "tickChunk", at = @At("HEAD"), argsOnly = true)
    private int wce$stopRandomTicks(int randomTickSpeed) {
        return WesterosCraftConfig.disableRandomTicks ? 0 : randomTickSpeed;
    }
}
