package overgame.locks.lock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkHooks;
import overgame.locks.OvergameLocks;
import overgame.locks.init.ModItems;
import overgame.locks.init.ModItemsTag;
import overgame.locks.item.LockPickItem;
import overgame.locks.item.MasterKeyItem;
import overgame.locks.container.LockPickingContainer;
import overgame.locks.init.ModSounds;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = OvergameLocks.MODID)
public class LockEventHandler {

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }

        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        Player player = event.getEntity();
        BlockPos pos = event.getPos();
        InteractionHand hand = event.getHand();
        ItemStack heldItem = player.getItemInHand(hand);

        LockManager lockManager = LockManager.get(serverLevel);
        BlockState blockState = level.getBlockState(pos);
        Block block = blockState.getBlock();
        
        //debug
        player.sendSystemMessage(Component.literal(("=== RIGHT CLICK DEBUG ===")));
        player.sendSystemMessage(Component.literal(("Block: " + level.getBlockState(pos).getBlock())));
        player.sendSystemMessage(Component.literal(("Held item: " + heldItem.getItem())));
        player.sendSystemMessage(Component.literal(("Is crouching: " + player.isCrouching())));
        player.sendSystemMessage(Component.literal(("Is lock item: " + heldItem.is(ModItemsTag.LOCKS))));
        player.sendSystemMessage(Component.literal(("Is lockpicks item: " + heldItem.is(ModItemsTag.LOCKPICKS))));


        // Установка замка (при Shift+ПКМ с замком в руке)
        if (player.isCrouching() && heldItem.is(ModItemsTag.LOCKS)) {
            
            player.sendSystemMessage(Component.literal(("=== ATTEMPTING TO PLACE LOCK ===")));
            
            if (isLocked(pos, level, lockManager)) {
                player.sendSystemMessage(Component.literal(("BLOCK ALREADY LOCKED!")));
                level.playSound(null, pos, ModSounds.FAIL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                return;
            }
            
            player.sendSystemMessage(Component.literal(("Checking if block is lockable...")));
            
            if (isLockableBlock(level, pos)) {
                
                player.sendSystemMessage(Component.literal(("Block is lockable - placing lock")));
                
                UUID lockId;
                String lockIdStr = "";

                if (heldItem.hasTag() && heldItem.getTag().contains("lock_id")) {
                    lockIdStr = heldItem.getTag().getString("lock_id");
                }

                if (!lockIdStr.isEmpty()) {
                    try {
                        lockId = UUID.fromString(lockIdStr);
                        
                        player.sendSystemMessage(Component.literal(("Using existing lock ID: " + lockId)));

                    } catch (IllegalArgumentException e) {
                        lockId = UUID.randomUUID();

                        player.sendSystemMessage(Component.literal(("Generating new lock ID: " + lockId)));

                    }
                } else {
                    lockId = UUID.randomUUID();
                }

                String lockType = "original";
                if (heldItem.hasTag() && heldItem.getTag().contains("lock_type")) {
                    lockType = heldItem.getTag().getString("lock_type");
                }

                player.sendSystemMessage(Component.literal(("Lock type: " + lockType)));
                player.sendSystemMessage(Component.literal(("Shrinking item stack...")));
                heldItem.shrink(1);

                List<BlockPos> lockPositions = getAllLockPositions(pos, level);
                player.sendSystemMessage(Component.literal(("Lock positions: " + lockPositions.size())));
                for (BlockPos lockPos : lockPositions) {
                    player.sendSystemMessage(Component.literal(("Adding lock at: " + lockPos)));
                    lockManager.addLock(lockPos, lockId, lockType);
                }

                player.displayClientMessage(Component.translatable("message.overgamelocks.lock_placed"), true);
                level.playSound(null, pos, ModSounds.SET.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                serverLevel.sendParticles(ParticleTypes.SMOKE,
                        pos.getX() + 0.6, pos.getY() + 0.6, pos.getZ() + 0.6,
                        30, 0.3, 0.3, 0.3, 0.0);
                player.sendSystemMessage(Component.literal(("LOCK PLACED SUCCESSFULLY!")));
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            } else {
                player.sendSystemMessage(Component.literal(("BLOCK IS NOT LOCKABLE: " + block)));
            }
        } else {
            // Проверка заблокирован ли блок
            boolean isLocked = isLocked(pos, level, lockManager);

            if (isLocked) {
                // Креативный режим - удаление замка отмычкой
                if (player.isCreative() && heldItem.is(ModItemsTag.LOCKPICKS)) {
                    removeLockWithPick(pos, level, lockManager, player);
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    return;
                }

                // В креативном режиме разрешаем открытие без проверки
                if (player.isCreative()) {
                    return;
                }

                LockData lockData = getLockData(pos, level, lockManager);
                if (lockData == null) {
                    return;
                }

                // Проверяем заклинивание
                if (lockData.isJammed()) {
                    player.displayClientMessage(Component.translatable("message.overgamelocks.lock_jammed"), true);
                    level.playSound(null, pos, ModSounds.FAIL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.FAIL);
                    return;
                }

                UUID lockId = lockData.getLockId();

                // Попытка взлома отмычкой
                if (heldItem.is(ModItemsTag.LOCKPICKS)) {
                    player.sendSystemMessage(Component.literal(("Start hack")));
                    handleLockPicking(player, hand, pos, lockData, serverLevel);
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                }
                // Попытка открытия без ключа (пустой рукой)
                else if (heldItem.isEmpty() && !player.isCrouching()) {
                    player.displayClientMessage(Component.translatable("message.overgamelocks.locked"), true);
                    level.playSound(null, pos, ModSounds.FAIL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                }
                // Проверка ключа или брелока
                else {
                    boolean hasMatchingKey = checkAccess(heldItem, lockId, player);

                    if (hasMatchingKey) {
                        // Shift+ПКМ - снятие замка
                        if (player.isCrouching()) {
                            removeLockWithKey(pos, level, lockManager, lockData, lockId, player);
                            event.setCanceled(true);
                            event.setCancellationResult(InteractionResult.SUCCESS);
                        } else {
                            // Обычное нажатие - разрешить открытие (не отменяем событие)
                            return;
                        }
                    } else {
                        // Неправильный ключ
                        player.displayClientMessage(Component.translatable("message.overgamelocks.incorrect_key"), true);
                        level.playSound(null, pos, ModSounds.FAIL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                        event.setCanceled(true);
                        event.setCancellationResult(InteractionResult.SUCCESS);
                    }
                }
            }
        }
    }

    private static void handleLockPicking(Player player, InteractionHand hand, BlockPos pos, LockData lockData, ServerLevel serverLevel) {
        ItemStack pickStack = player.getItemInHand(hand);

        player.sendSystemMessage(Component.literal(("=== LOCK PICKING DEBUG ===")));
        player.sendSystemMessage(Component.literal(("Pick strength: " + LockPickItem.getOrSetStrength(pickStack))));
        player.sendSystemMessage(Component.literal(("Lock complexity: " + lockData.getComplexity())));
        player.sendSystemMessage(Component.literal(("Can pick: " + LockPickItem.canPick(pos, pickStack, LockManager.get(serverLevel)))));
        player.sendSystemMessage(Component.literal(("Is jammed: " + lockData.isJammed())));

        // Проверяем, может ли отмычка взломать этот замок
        if (!LockPickItem.canPick(pos, pickStack, LockManager.get(serverLevel))) {
            player.displayClientMessage(Component.translatable("message.overgamelocks.too_complex"), true);
            serverLevel.playSound(null, pos, ModSounds.FAIL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            return;
        }

        // Проверяем, не заклинил ли замок
        if (lockData.isJammed()) {
            player.displayClientMessage(Component.translatable("message.overgamelocks.lock_jammed"), true);
            serverLevel.playSound(null, pos, ModSounds.FAIL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            return;
        }

        player.sendSystemMessage(Component.literal(("Opening lock picking screen...")));

        // Открываем экран взлома с системой пинов
        MenuProvider menuProvider = new LockPickingContainer.Provider(hand, pos, lockData);
        NetworkHooks.openScreen((ServerPlayer) player, menuProvider, buf -> {
            buf.writeEnum(hand);
            buf.writeBlockPos(pos);
            buf.writeNbt(lockData.save());
            player.sendSystemMessage(Component.literal(("Sending lock data to client")));
        });

        player.sendSystemMessage(Component.literal(("Screen opened successfully")));
    }

    private static boolean checkAccess(ItemStack heldItem, UUID lockId, Player player) {
        if (MasterKeyItem.isMasterKey(heldItem)) {
            // Мастер-ключ открывает любой замок
            if (player.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ENCHANT,
                        player.getX(), player.getY() + 1, player.getZ(),
                        10, 0.3, 0.3, 0.3, 0.1);
            }
            return true;
        }

        if (heldItem.is(ModItems.KEY.get())) {
            return checkKeyMatchesLock(heldItem, lockId);
        }

        // TODO: Добавить проверку для брелока, когда он будет реализован
        // else if (heldItem.is(ModItems.KEYRING.get())) {
        //     return checkKeyringForMatchingKey(heldItem, lockId);
        // }

        return false;
    }

    private static boolean checkKeyMatchesLock(ItemStack keyStack, UUID lockId) {
        if (!keyStack.hasTag()) return false;

        String keyLockIdStr = keyStack.getTag().getString("lock_id");
        if (!keyLockIdStr.isEmpty()) {
            try {
                UUID keyLockId = UUID.fromString(keyLockIdStr);
                return lockId.equals(keyLockId);
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
        return false;
    }

    private static void removeLockWithPick(BlockPos pos, Level level, LockManager lockManager, Player player) {
        LockData lockData = getLockData(pos, level, lockManager);
        if (lockData != null) {
            UUID lockId = lockData.getLockId();
            String lockType = lockData.getLockType();

            ItemStack lockStack = new ItemStack(ModItems.LOCK.get());
            lockStack.getOrCreateTag().putString("lock_id", lockId.toString());
            lockStack.getOrCreateTag().putString("lock_type", lockType);

            Block.popResource(level, pos, lockStack);
        }

        List<BlockPos> lockPositions = getAllLockPositions(pos, level);
        for (BlockPos lockPos : lockPositions) {
            lockManager.removeLock(lockPos);
        }

        player.displayClientMessage(Component.translatable("message.overgamelocks.lock_removed"), true);
        level.playSound(null, pos, ModSounds.SUCCESS.get(), SoundSource.BLOCKS, 1.0F, 1.0F);

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.6, pos.getY() + 0.6, pos.getZ() + 0.6,
                    30, 0.3, 0.3, 0.3, 0.0);
        }
    }

    private static void removeLockWithKey(BlockPos pos, Level level, LockManager lockManager, LockData lockData, UUID lockId, Player player) {
        List<BlockPos> lockPositions = getAllLockPositions(pos, level);
        for (BlockPos lockPos : lockPositions) {
            lockManager.removeLock(lockPos);
        }

        String lockType = lockData.getLockType();
        ItemStack lockStack = new ItemStack(ModItems.LOCK.get());
        lockStack.getOrCreateTag().putString("lock_id", lockId.toString());
        lockStack.getOrCreateTag().putString("lock_type", lockType);

        Block.popResource(level, pos, lockStack);
        player.displayClientMessage(Component.translatable("message.overgamelocks.lock_removed"), true);
        level.playSound(null, pos, ModSounds.SUCCESS.get(), SoundSource.BLOCKS, 1.0F, 1.0F);

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.6, pos.getY() + 0.6, pos.getZ() + 0.6,
                    30, 0.3, 0.3, 0.3, 0.0);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) return;

        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        Player player = event.getEntity();

        if (player.isCreative()) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        BlockPos pos = event.getPos();
        LockManager lockManager = LockManager.get(serverLevel);

        if (isLocked(pos, level, lockManager)) {
            player.displayClientMessage(Component.translatable("message.overgamelocks.locked"), true);
            serverLevel.sendParticles(ParticleTypes.SMOKE,
                    pos.getX() + 0.6, pos.getY() + 0.6, pos.getZ() + 0.6,
                    30, 0.3, 0.3, 0.3, 0.0);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        Level level = (Level) event.getLevel();
        if (level.isClientSide()) return;

        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        LockManager lockManager = LockManager.get(serverLevel);
        event.getAffectedBlocks().removeIf(pos -> isLocked(pos, level, lockManager));
    }

    private static boolean isLockableBlock(Level level, BlockPos pos) {
        Block block = level.getBlockState(pos).getBlock();
        return (block instanceof ChestBlock ||
                block instanceof BarrelBlock ||
                block instanceof DoorBlock ||
                block instanceof TrapDoorBlock ||
                block instanceof FenceGateBlock);
    }

    public static List<BlockPos> getAllLockPositions(BlockPos pos, Level level) {
        BlockState blockState = level.getBlockState(pos);
        Block block = blockState.getBlock();
        List<BlockPos> positions = new ArrayList<>();
        positions.add(pos);

        if (block instanceof ChestBlock) {
            ChestType chestType = blockState.getValue(ChestBlock.TYPE);
            if (chestType != ChestType.SINGLE) {
                Direction connectedDirection = ChestBlock.getConnectedDirection(blockState);
                BlockPos otherHalfPos = pos.relative(connectedDirection);
                positions.add(otherHalfPos);
            }
        } else if (block instanceof DoorBlock) {
            DoubleBlockHalf half = blockState.getValue(DoorBlock.HALF);
            BlockPos otherHalfPos = (half == DoubleBlockHalf.LOWER) ? pos.above() : pos.below();
            positions.add(otherHalfPos);

            Direction facing = blockState.getValue(DoorBlock.FACING);
            DoorHingeSide hinge = blockState.getValue(DoorBlock.HINGE);
            BlockPos adjacentDoorPos = pos.relative((hinge == DoorHingeSide.LEFT) ?
                    facing.getCounterClockWise() : facing.getClockWise());
            BlockState adjacentState = level.getBlockState(adjacentDoorPos);

            if (adjacentState.getBlock() instanceof DoorBlock &&
                    adjacentState.getValue(DoorBlock.FACING) == facing &&
                    adjacentState.getValue(DoorBlock.HINGE) != hinge) {
                positions.add(adjacentDoorPos);

                DoubleBlockHalf adjacentHalf = adjacentState.getValue(DoorBlock.HALF);
                BlockPos adjacentOtherHalfPos = (adjacentHalf == DoubleBlockHalf.LOWER) ?
                        adjacentDoorPos.above() : adjacentDoorPos.below();
                positions.add(adjacentOtherHalfPos);
            }
        }
        return positions;
    }

    @SubscribeEvent
    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel().isClientSide()) return;

        LevelAccessor levelAccessor = event.getLevel();
        if (!(levelAccessor instanceof ServerLevel serverLevel)) return;

        LockManager lockManager = LockManager.get(serverLevel);
        for (Direction dir : event.getNotifiedSides()) {
            BlockPos neighborPos = event.getPos().relative(dir);
            if (isLocked(neighborPos, (Level) event.getLevel(), lockManager)) {
                revertIfOpened(neighborPos, (Level) event.getLevel());
            }
        }
    }

    private static void revertIfOpened(BlockPos pos, Level level) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();

        if (block instanceof DoorBlock) {
            boolean open = state.getValue(DoorBlock.OPEN);
            if (open) {
                level.setBlock(pos, state.setValue(DoorBlock.OPEN, false), 2);
            }
        } else if (block instanceof TrapDoorBlock) {
            boolean open = state.getValue(TrapDoorBlock.OPEN);
            if (open) {
                level.setBlock(pos, state.setValue(TrapDoorBlock.OPEN, false), 2);
            }
        } else if (block instanceof FenceGateBlock) {
            boolean open = state.getValue(FenceGateBlock.OPEN);
            if (open) {
                level.setBlock(pos, state.setValue(FenceGateBlock.OPEN, false), 2);
            }
        }
    }

    private static boolean isLocked(BlockPos pos, Level level, LockManager lockManager) {
        List<BlockPos> positions = getAllLockPositions(pos, level);
        for (BlockPos lockPos : positions) {
            if (lockManager.isLocked(lockPos)) {
                return true;
            }
        }
        return false;
    }

    public static LockData getLockData(BlockPos pos, Level level, LockManager lockManager) {
        List<BlockPos> positions = getAllLockPositions(pos, level);
        for (BlockPos lockPos : positions) {
            LockData lockData = lockManager.getLock(lockPos);
            if (lockData != null) {
                return lockData;
            }
        }
        return null;
    }
}