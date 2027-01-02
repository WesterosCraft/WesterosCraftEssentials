package westeroscraft.adventure;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import westeroscraft.config.WesterosCraftConfig;

/** Decides who the protectFromAdventurePlayers setting applies to, and which blocks they can't click. */
public class AdventureProtection {

    /** True if this is an adventure-mode player who must not change the world. */
    public static boolean isRestricted(Entity entity) {
        return WesterosCraftConfig.protectFromAdventurePlayers
            && entity instanceof ServerPlayer player
            && player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE;
    }

    /**
     * Blocks that a right-click with an empty hand changes for good, which vanilla allows in adventure mode.
     * Doors, levers and other blocks that a second click puts back are left out.
     */
    public static boolean isChangedByClick(Block block) {
        return block instanceof FlowerPotBlock
            || block instanceof SweetBerryBushBlock
            || block instanceof CaveVines
            || block instanceof AbstractCandleBlock
            || block instanceof CakeBlock
            || block instanceof DragonEggBlock
            || block instanceof NoteBlock
            || block instanceof ComposterBlock
            || block instanceof JukeboxBlock
            || block instanceof ChiseledBookShelfBlock
            || block instanceof RespawnAnchorBlock;
    }

    /**
     * Items that put something in the world when used, without Minecraft checking for adventure mode.
     * It checks the others, such as buckets and spawn eggs, itself.
     */
    public static boolean placesWhenUsed(Item item) {
        return item instanceof BoatItem || item instanceof PlaceOnWaterBlockItem || item instanceof EggItem;
    }
}
