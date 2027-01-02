package westeroscraft.restore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import westeroscraft.LuckPermsIntegration;
import westeroscraft.config.WesterosCraftConfig;
import westeroscraft.mixin.FenceGateBlockAccessor;
import westeroscraft.mixin.TrapDoorBlockInvoker;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;

public class AutoRestoreManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("westeroscraft-essentials");

    private static int tickCount = 0;
    private static long secondCount = 0;

    public enum BlockType {
        DOOR, GATE, TRAPDOOR
    }

    private static class PendingRestore {
        final Level level;
        final BlockPos pos;

        PendingRestore(Level level, BlockPos pos) {
            this.level = level;
            this.pos = pos;
        }

        @Override
        public int hashCode() {
            return Objects.hash(level, pos);
        }

        @Override
        public boolean equals(Object obj) {
            if (obj instanceof PendingRestore other) {
                return this.level == other.level && this.pos.equals(other.pos);
            }
            return false;
        }
    }

    private static class RestoreInfo {
        final long restoreAtSecond;
        final boolean originalOpen;

        RestoreInfo(long restoreAtSecond, boolean originalOpen) {
            this.restoreAtSecond = restoreAtSecond;
            this.originalOpen = originalOpen;
        }
    }

    private static final Map<PendingRestore, RestoreInfo> pendingDoors = new HashMap<>();
    private static final Map<PendingRestore, RestoreInfo> pendingGates = new HashMap<>();
    private static final Map<PendingRestore, RestoreInfo> pendingTrapDoors = new HashMap<>();

    public static boolean isAutoRestoreBlock(Block block, BlockType type) {
        if (!WesterosCraftConfig.autoRestore.enabled) {
            return false;
        }

        String blockId = BuiltInRegistries.BLOCK.getKey(block).toString();

        return switch (type) {
            case DOOR -> WesterosCraftConfig.autoRestore.allDoors ||
                    WesterosCraftConfig.autoRestore.doors.contains(blockId);
            case GATE -> WesterosCraftConfig.autoRestore.allGates ||
                    WesterosCraftConfig.autoRestore.gates.contains(blockId);
            case TRAPDOOR -> WesterosCraftConfig.autoRestore.allTrapDoors ||
                    WesterosCraftConfig.autoRestore.trapDoors.contains(blockId);
        };
    }

    /** After a player clicked a door that isn't a {@link DoorBlock}: the same rules as in DoorBlockMixin. */
    public static void afterWesterosDoorClick(ServerPlayer player, Level level, BlockPos pos, BlockState before) {
        if (!isAutoRestoreBlock(before.getBlock(), BlockType.DOOR)) return;
        if (player.isCreative()) {
            cancelRestore(level, pos, BlockType.DOOR);
        } else if (LuckPermsIntegration.hasPermissionStrict(player, WesterosCraftConfig.autoRestore.permission)) {
            scheduleRestore(level, pos, before.getValue(DoorBlock.OPEN), BlockType.DOOR);
        }
    }

    /** Both halves of a door share one key (the lower half), so clicking either half updates the same restore. */
    private static PendingRestore keyFor(Level level, BlockPos pos, BlockType type) {
        if (type == BlockType.DOOR) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
                pos = pos.below();
            } else if (WesterosDoors.isDoor(state)) {
                pos = WesterosDoors.origin(pos, state);
            }
        }
        return new PendingRestore(level, pos);
    }

    public static void scheduleRestore(Level level, BlockPos pos, boolean originalOpen, BlockType type) {
        PendingRestore key = keyFor(level, pos, type);
        Map<PendingRestore, RestoreInfo> map = getMapForType(type);

        RestoreInfo existing = map.get(key);
        if (existing == null) {
            // New restore - schedule it
            long restoreAt = secondCount + WesterosCraftConfig.autoRestore.delaySeconds;
            map.put(key, new RestoreInfo(restoreAt, originalOpen));
            LOGGER.debug("Scheduled {} restore at {} for {} (original={})", type, pos, restoreAt, originalOpen);
        } else {
            // Already pending - just reset the timer, keep original state
            long restoreAt = secondCount + WesterosCraftConfig.autoRestore.delaySeconds;
            map.put(key, new RestoreInfo(restoreAt, existing.originalOpen));
            LOGGER.debug("Reset {} restore timer at {} to {}", type, pos, restoreAt);
        }
    }

    public static void cancelRestore(Level level, BlockPos pos, BlockType type) {
        PendingRestore key = keyFor(level, pos, type);
        Map<PendingRestore, RestoreInfo> map = getMapForType(type);

        if (map.remove(key) != null) {
            LOGGER.debug("Cancelled {} restore at {}", type, pos);
        }
    }

    private static Map<PendingRestore, RestoreInfo> getMapForType(BlockType type) {
        return switch (type) {
            case DOOR -> pendingDoors;
            case GATE -> pendingGates;
            case TRAPDOOR -> pendingTrapDoors;
        };
    }

    public static void tick() {
        tickCount++;
        if (tickCount >= 20) {
            tickCount = 0;
            secondCount++;
            processRestores(false);
        }
    }

    public static void forceAllRestores() {
        LOGGER.info("Forcing all pending restores on server shutdown");
        processRestores(true);
    }

    private static void processRestores(boolean force) {
        processDoorRestores(force);
        processGateRestores(force);
        processTrapDoorRestores(force);
    }

    private static void processDoorRestores(boolean force) {
        Iterator<Map.Entry<PendingRestore, RestoreInfo>> iter = pendingDoors.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<PendingRestore, RestoreInfo> entry = iter.next();
            PendingRestore pending = entry.getKey();
            RestoreInfo info = entry.getValue();

            if (force || info.restoreAtSecond <= secondCount) {
                BlockState state = pending.level.getBlockState(pending.pos);
                Block block = state.getBlock();

                if (block instanceof DoorBlock doorBlock && isAutoRestoreBlock(block, BlockType.DOOR)) {
                    boolean currentOpen = state.getValue(DoorBlock.OPEN);
                    if (currentOpen != info.originalOpen) {
                        doorBlock.setOpen(null, pending.level, state, pending.pos, info.originalOpen);
                        String blockId = BuiltInRegistries.BLOCK.getKey(block).toString();
                        LOGGER.info("Auto-restored door {} at {} to open={}", blockId, pending.pos, info.originalOpen);
                    }
                } else if (WesterosDoors.isDoor(state) && isAutoRestoreBlock(block, BlockType.DOOR)
                        && state.getValue(DoorBlock.OPEN) != info.originalOpen) {
                    // A click moves every part together, with the door's own sound and animation
                    InteractionResult result = state.useWithoutItem(pending.level, null,
                        new BlockHitResult(Vec3.atCenterOf(pending.pos), Direction.UP, pending.pos, false));
                    if (result.consumesAction()) {
                        LOGGER.info("Auto-restored door {} at {} to open={}", BuiltInRegistries.BLOCK.getKey(block), pending.pos, info.originalOpen);
                    }
                }
                iter.remove();
            }
        }
    }

    private static void processGateRestores(boolean force) {
        Iterator<Map.Entry<PendingRestore, RestoreInfo>> iter = pendingGates.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<PendingRestore, RestoreInfo> entry = iter.next();
            PendingRestore pending = entry.getKey();
            RestoreInfo info = entry.getValue();

            if (force || info.restoreAtSecond <= secondCount) {
                BlockState state = pending.level.getBlockState(pending.pos);
                Block block = state.getBlock();

                if (block instanceof FenceGateBlock && isAutoRestoreBlock(block, BlockType.GATE)) {
                    boolean currentOpen = state.getValue(FenceGateBlock.OPEN);
                    if (currentOpen != info.originalOpen) {
                        state = state.setValue(FenceGateBlock.OPEN, info.originalOpen);
                        pending.level.setBlock(pending.pos, state, 10);
                        WoodType woodType = ((FenceGateBlockAccessor) block).wce$getType();
                        pending.level.playSound(null, pending.pos,
                            info.originalOpen ? woodType.fenceGateOpen() : woodType.fenceGateClose(),
                            SoundSource.BLOCKS, 1.0F, pending.level.getRandom().nextFloat() * 0.1F + 0.9F);
                        pending.level.gameEvent(null, info.originalOpen ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pending.pos);
                        String blockId = BuiltInRegistries.BLOCK.getKey(block).toString();
                        LOGGER.info("Auto-restored fence gate {} at {} to open={}", blockId, pending.pos, info.originalOpen);
                    }
                }
                iter.remove();
            }
        }
    }

    private static void processTrapDoorRestores(boolean force) {
        Iterator<Map.Entry<PendingRestore, RestoreInfo>> iter = pendingTrapDoors.entrySet().iterator();

        while (iter.hasNext()) {
            Map.Entry<PendingRestore, RestoreInfo> entry = iter.next();
            PendingRestore pending = entry.getKey();
            RestoreInfo info = entry.getValue();

            if (force || info.restoreAtSecond <= secondCount) {
                BlockState state = pending.level.getBlockState(pending.pos);
                Block block = state.getBlock();

                if (block instanceof TrapDoorBlock && isAutoRestoreBlock(block, BlockType.TRAPDOOR)) {
                    boolean currentOpen = state.getValue(TrapDoorBlock.OPEN);
                    if (currentOpen != info.originalOpen) {
                        state = state.setValue(TrapDoorBlock.OPEN, info.originalOpen);
                        pending.level.setBlock(pending.pos, state, 10);
                        // Plays the sound for this trapdoor's material and sends the open/close game event
                        ((TrapDoorBlockInvoker) block).wce$playSound(null, pending.level, pending.pos, info.originalOpen);
                        if (state.getValue(TrapDoorBlock.WATERLOGGED)) {
                            pending.level.scheduleTick(pending.pos, Fluids.WATER, Fluids.WATER.getTickDelay(pending.level));
                        }
                        String blockId = BuiltInRegistries.BLOCK.getKey(block).toString();
                        LOGGER.info("Auto-restored trapdoor {} at {} to open={}", blockId, pending.pos, info.originalOpen);
                    }
                }
                iter.remove();
            }
        }
    }
}
