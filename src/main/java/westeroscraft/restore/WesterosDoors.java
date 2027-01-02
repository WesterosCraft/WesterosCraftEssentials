package westeroscraft.restore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Set;

/**
 * The WesterosBlocks doors that aren't Minecraft doors underneath: half doors, tall doors (1x3) and big doors (3x3).
 * They are found by class name, so WesterosBlocks stays optional.
 */
public final class WesterosDoors {
    private static final String PACKAGE = "com.westerosblocks.block.custom.";
    private static final Set<String> CLASSES = Set.of(
        PACKAGE + "WCHalfDoorBlock", PACKAGE + "WCTallDoorBlock", PACKAGE + "WCBigDoorBlock");

    private WesterosDoors() {}

    public static boolean isDoor(BlockState state) {
        return CLASSES.contains(state.getBlock().getClass().getName()) && state.hasProperty(BlockStateProperties.OPEN);
    }

    /**
     * The one block that stands for the whole door, so clicks on different parts count as the same door.
     * Parts are named "bottom", "middle" and "top" on tall doors, and "bottom_left" to "top_right" on big ones.
     */
    public static BlockPos origin(BlockPos pos, BlockState state) {
        String part = partName(state);
        if (part == null) return pos;
        int row = part.startsWith("top") ? 2 : part.startsWith("middle") ? 1 : 0;
        BlockPos origin = pos.below(row);
        Direction left = state.getValue(BlockStateProperties.HORIZONTAL_FACING).getCounterClockWise();
        if (part.endsWith("_left")) return origin.relative(left.getOpposite());
        if (part.endsWith("_right")) return origin.relative(left);
        return origin;
    }

    private static String partName(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals("part") && state.getValue(property) instanceof StringRepresentable part) {
                return part.getSerializedName();
            }
        }
        return null;
    }
}
