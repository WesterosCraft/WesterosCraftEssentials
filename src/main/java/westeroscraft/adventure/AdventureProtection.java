package westeroscraft.adventure;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import westeroscraft.config.WesterosCraftConfig;

/** Decides who the protectFromAdventurePlayers setting applies to. */
public class AdventureProtection {

    /** True if this is an adventure-mode player who must not change the world. */
    public static boolean isRestricted(Entity entity) {
        return WesterosCraftConfig.protectFromAdventurePlayers
            && entity instanceof ServerPlayer player
            && player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE;
    }
}
