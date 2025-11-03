package overgame.locks.container;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.IContainerFactory;
import net.minecraftforge.network.PacketDistributor;
import overgame.locks.OvergameLocks;
import overgame.locks.client.gui.LockPickingScreen;
import overgame.locks.init.*;
import overgame.locks.item.LockPickItem;
import overgame.locks.lock.LockData;
import overgame.locks.lock.LockManager;
import overgame.locks.network.toclient.LockpickPinResponsePacket;

import java.util.Arrays;
import java.util.function.Consumer;

public class LockPickingContainer extends AbstractContainerMenu {

    public static final Component TITLE = Component.translatable(OvergameLocks.MODID + ".gui.lockpicking.title");

    public final Player player;
    public final InteractionHand hand;
    public final BlockPos lockPos;
    public final LockData lockData;

    // Параметры сложности
    public final float pickStrength;
    public final float lockComplexity;
    public final boolean hasSturdy;
    public final boolean hasShocking;
    public final int sturdyLevel;
    public final int shockingLevel;
    protected final boolean[] unlockedPins;
    protected final int pinCount;
    protected final int[] pinPositions;
    // Состояние взлома
    public int currentPinIndex = 0;

    public static final IContainerFactory<LockPickingContainer> FACTORY = (id, inv, buf) -> {
        InteractionHand hand = buf.readEnum(InteractionHand.class);
        BlockPos lockPos = buf.readBlockPos();
        CompoundTag lockDataTag = buf.readNbt();

        LockData lockData = new LockData(lockDataTag);
        return new LockPickingContainer(id, inv.player, hand, lockPos, lockData);
    };

    public LockPickingContainer(int id, Player player, InteractionHand hand, BlockPos lockPos, LockData lockData) {
        super(ModContainerTypes.LOCKPICKING.get(), id);

        System.out.println("=== CONTAINER CREATION DEBUG ===");
        System.out.println("Container ID: " + id);
        System.out.println("Player: " + player.getName().getString());
        System.out.println("Lock position: " + lockPos);
        System.out.println("Lock data: " + (lockData != null ? "present" : "null"));

        this.player = player;
        this.hand = hand;
        this.lockPos = lockPos;
        this.lockData = lockData;



        // Получаем параметры сложности
        this.pickStrength = LockPickItem.getOrSetStrength(player.getItemInHand(hand));
        this.lockComplexity = lockData.getComplexity();
        this.hasSturdy = lockData.hasSturdyEnchantment();
        this.hasShocking = lockData.hasShockingEnchantment();
        this.sturdyLevel = lockData.getSturdyLevel();
        this.shockingLevel = lockData.getShockingLevel();

        // Данные пинов
        this.pinCount = lockData.getPinCount();
        this.pinPositions = lockData.getPinPositions();
        this.unlockedPins = new boolean[pinCount];


        if (lockData == null) {
            System.out.println("ERROR: LockData is null!");
            return;
        }

        System.out.println("PIN DATA FROM LOCKDATA:");
        System.out.println("Pin count: " + pinCount);
        System.out.println("Pin positions: " + Arrays.toString(pinPositions));

        // Добавляем слоты инвентаря (скрытые)
        addPlayerInventory(player.getInventory());
        System.out.println("Container created successfully");
    }

    private void addPlayerInventory(Inventory playerInventory) {
        // Player inventory (скрытые слоты)
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new HiddenSlot(playerInventory, col + row * 9 + 9, 0, 0));
            }
        }

        // Hotbar (скрытые слоты)
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new HiddenSlot(playerInventory, col, 0, 0));
        }
    }

    public boolean isValidPick(ItemStack stack) {
        return stack.is(ModItems.LOCKPICK.get()) && LockPickItem.canPick(lockPos, stack, LockManager.get((ServerLevel) player.level()));
    }

    @Override
    public boolean stillValid(Player player) {
//        System.out.println("=== STILL VALID CHECK ===");
//        System.out.println("Player: " + player.getName().getString());
//        System.out.println("Lock data: " + (lockData != null));
//        System.out.println("Pick in hand: " + player.getItemInHand(hand).getItem().toString());

        // Упрощенная проверка для теста
        boolean isValid = lockData != null &&
                player.getItemInHand(hand).is(ModItemsTag.LOCKPICKS) &&
                lockData.canBePicked(pickStrength);

        //System.out.println("Still valid result: " + isValid);
        return isValid;
    }
//
//    @Override
//    public boolean stillValid(Player player) {
//        ItemStack pickStack = player.getItemInHand(hand);
//        return lockData != null &&
//                !lockData.isJammed() &&
//                lockData.canBePicked(pickStrength) &&
//                isValidPick(pickStack);
//    }


    public boolean isOpen() {
        return currentPinIndex >= pinCount;
    }

    protected void resetProgress() {
        // Сбрасываем все пины
        for (int i = 0; i < pinCount; i++) {
            unlockedPins[i] = false;
        }
        // Начинаем с первого пина
        currentPinIndex = 0;
        lockData.incrementAttempts();
        System.out.println("Progress reset - starting from pin 0");
    }

    // SERVER ONLY - обработка попытки взлома пина
//    public void tryPin(int pinIndex, int attemptedPosition) {
//        if (this.isOpen() || pinIndex != currentPinIndex) {
//            return;
//        }
//
//        boolean correct = false;
//        boolean reset = false;
//        boolean pickBroken = false;
//
//        // Проверяем правильность позиции
//        if (pinPositions[pinIndex] == attemptedPosition) {
//            // Правильный пин
//            unlockedPins[pinIndex] = true;
//            currentPinIndex++;
//            correct = true;
//
//            player.level().playSound(null, lockPos.getX() + 0.5, lockPos.getY() + 0.5, lockPos.getZ() + 0.5,
//                    ModSounds.SUCCESS.get(), SoundSource.BLOCKS, 0.8f, 1.2f);
//
//            // Если все пины открыты
//            if (isOpen()) {
//                lockData.markAsPicked();
//                player.level().playSound(null, lockPos.getX() + 0.5, lockPos.getY() + 0.5, lockPos.getZ() + 0.5,
//                        ModSounds.SUCCESS.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
//            }
//        } else {
//            // Неправильный пин - проверяем поломку отмычки
//            pickBroken = tryBreakPick(attemptedPosition);
//            if (pickBroken) {
//                reset = true;
//                resetProgress();
//
//                // Эффект шокового зачарования
//                if (hasShocking) {
//                    float damage = shockingLevel * 1.5f;
//                    player.hurt(player.damageSources().magic(), damage);
//                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
//                            ModSounds.FAIL.get(), SoundSource.BLOCKS, 1.0f, 0.8f);
//                }
//            }
//
//            player.level().playSound(null, lockPos.getX() + 0.5, lockPos.getY() + 0.5, lockPos.getZ() + 0.5,
//                    ModSounds.FAIL.get(), SoundSource.BLOCKS, 0.8f, 0.9f);
//        }
//
//        // Отправляем результат клиенту
//
//        if (player instanceof ServerPlayer serverPlayer) {
//            ModNetwork.MAIN.send(
//                    PacketDistributor.PLAYER.with(() -> serverPlayer),
//                    new LockpickPinResponsePacket(pinIndex, correct, reset, pickBroken, currentPinIndex)
//            );
//        }
//    }
//    // SERVER ONLY - обработка попытки взлома пина
//    public void tryPin(int pinIndex, int attemptedPosition) {
//        System.out.println("=== SERVER TRY PIN ===");
//        System.out.println("Pin index: " + pinIndex + ", Current: " + currentPinIndex);
//        System.out.println("Attempted: " + attemptedPosition + ", Correct: " + pinPositions[pinIndex]);
//
//        if (this.isOpen() || pinIndex >= pinCount || unlockedPins[pinIndex]) {
//            System.out.println("Invalid pin attempt - pin already unlocked or out of bounds");
//            return;
//        }
//
//        boolean correct = false;
//        boolean reset = false;
//        boolean pickBroken = false;
//
//        // ПРОВЕРКА С УМНОЙ ЛОГИКОЙ
//        int correctPosition = pinPositions[pinIndex];
//        int positionDiff = Math.abs(correctPosition - attemptedPosition);
//
//        // Чем ближе к правильной позиции, тем выше шанс успеха
//        if (positionDiff == 0) {
//            // Идеальное попадание
//            correct = true;
//            System.out.println("PERFECT! Pin " + pinIndex + " unlocked");
//        } else if (positionDiff == 1) {
//            // Близко - 50% шанс успеха
//            correct = player.level().getRandom().nextBoolean();
//            System.out.println("CLOSE! " + (correct ? "Success" : "Failed"));
//        } else {
//            // Далеко - всегда провал
//            correct = false;
//            System.out.println("TOO FAR! Failed");
//
//            // Проверяем поломку отмычки только при больших ошибках
//            if (positionDiff >= 3) {
//                pickBroken = tryBreakPick(attemptedPosition);
//            }
//        }
//
//        if (correct) {
//            // Успешный взлом пина
//            unlockedPins[pinIndex] = true;
//            currentPinIndex++;
//
//            player.level().playSound(null, lockPos.getX() + 0.5, lockPos.getY() + 0.5, lockPos.getZ() + 0.5,
//                    ModSounds.SUCCESS.get(), SoundSource.BLOCKS, 0.8f, 1.2f);
//
//            System.out.println("Pin " + pinIndex + " SUCCESS! Moving to pin: " + currentPinIndex);
//
//            // Если все пины открыты
//            if (isOpen()) {
//                lockData.markAsPicked();
//                player.level().playSound(null, lockPos.getX() + 0.5, lockPos.getY() + 0.5, lockPos.getZ() + 0.5,
//                        ModSounds.SUCCESS.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
//                System.out.println("=== LOCK FULLY PICKED! ===");
//            }
//        } else {
//            // Неудачная попытка
//            if (pickBroken) {
//                reset = true;
//                resetProgress();
//                System.out.println("Pick broken! Resetting progress.");
//
//                // Эффект шокового зачарования
//                if (hasShocking) {
//                    float damage = shockingLevel * 1.5f;
//                    player.hurt(player.damageSources().magic(), damage);
//                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
//                            ModSounds.FAIL.get(), SoundSource.BLOCKS, 1.0f, 0.8f);
//                }
//            }
//
//            player.level().playSound(null, lockPos.getX() + 0.5, lockPos.getY() + 0.5, lockPos.getZ() + 0.5,
//                    ModSounds.FAIL.get(), SoundSource.BLOCKS, 0.8f, 0.9f);
//        }
//
//        // Отправляем результат клиенту
//        if (player instanceof ServerPlayer serverPlayer) {
//            ModNetwork.MAIN.send(
//                    PacketDistributor.PLAYER.with(() -> serverPlayer),
//                    new LockpickPinResponsePacket(pinIndex, correct, reset, pickBroken, currentPinIndex)
//            );
//        }
//    }

    // SERVER ONLY - обработка попытки взлома пина
    public void tryPin(int pinIndex, int attemptedPosition) {
        System.out.println("=== SERVER TRY PIN ===");
        System.out.println("Pin index: " + pinIndex + ", Current progress: " + currentPinIndex);
        System.out.println("Attempted: " + attemptedPosition + ", Correct: " + pinPositions[pinIndex]);

        // УБИРАЕМ ПРОВЕРКУ ПОРЯДКА - разрешаем пробовать любой пин
        if (this.isOpen() || pinIndex >= pinCount || unlockedPins[pinIndex]) {
            System.out.println("Invalid pin attempt - pin already unlocked or out of bounds");
            return;
        }

        boolean correct = false;
        boolean reset = false;
        boolean pickBroken = false;

        // ПРОВЕРКА С УМНОЙ ЛОГИКОЙ (без ограничения по порядку)
        int correctPosition = pinPositions[pinIndex];
        int positionDiff = Math.abs(correctPosition - attemptedPosition);

        // Чем ближе к правильной позиции, тем выше шанс успеха
        if (positionDiff == 0) {
            // Идеальное попадание
            correct = true;
            unlockedPins[pinIndex] = true;

            // Обновляем currentPinIndex до следующего незаблокированного пина
            updateCurrentPinIndex();

            System.out.println("PERFECT! Pin " + pinIndex + " unlocked");
        } else if (positionDiff == 1) {
            // Близко - 50% шанс успеха
            correct = player.level().getRandom().nextBoolean();
            if (correct) {
                unlockedPins[pinIndex] = true;
                updateCurrentPinIndex();
                System.out.println("CLOSE! Pin " + pinIndex + " unlocked");
            } else {
                System.out.println("CLOSE! But failed to unlock pin " + pinIndex);
            }
        } else {
            // Далеко - всегда провал
            correct = false;
            System.out.println("TOO FAR! Failed to unlock pin " + pinIndex);

            // Проверяем поломку отмычки только при больших ошибках
            if (positionDiff >= 3) {
                pickBroken = tryBreakPick(attemptedPosition);
            }
        }

        if (correct) {
            player.level().playSound(null, lockPos.getX() + 0.5, lockPos.getY() + 0.5, lockPos.getZ() + 0.5,
                    ModSounds.SUCCESS.get(), SoundSource.BLOCKS, 0.8f, 1.2f);

            System.out.println("Pin " + pinIndex + " SUCCESS! Next available pin: " + currentPinIndex);

            // Если все пины открыты
            if (isOpen()) {
                lockData.markAsPicked();
                player.level().playSound(null, lockPos.getX() + 0.5, lockPos.getY() + 0.5, lockPos.getZ() + 0.5,
                        ModSounds.SUCCESS.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
                System.out.println("=== LOCK FULLY PICKED! ===");
            }
        } else {
            // Неудачная попытка
            if (pickBroken) {
                reset = true;
                resetProgress();
                System.out.println("Pick broken! Resetting all progress.");

                // Эффект шокового зачарования
                if (hasShocking) {
                    float damage = shockingLevel * 1.5f;
                    player.hurt(player.damageSources().magic(), damage);
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            ModSounds.FAIL.get(), SoundSource.BLOCKS, 1.0f, 0.8f);
                }
            }

            player.level().playSound(null, lockPos.getX() + 0.5, lockPos.getY() + 0.5, lockPos.getZ() + 0.5,
                    ModSounds.FAIL.get(), SoundSource.BLOCKS, 0.8f, 0.9f);
        }

        // Отправляем результат клиенту
        if (player instanceof ServerPlayer serverPlayer) {
            ModNetwork.MAIN.send(
                    PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new LockpickPinResponsePacket(pinIndex, correct, reset, pickBroken, currentPinIndex)
            );
        }
    }

    // Новый метод для обновления currentPinIndex
    private void updateCurrentPinIndex() {
        // Находим первый еще не взломанный пин
        for (int i = 0; i < pinCount; i++) {
            if (!unlockedPins[i]) {
                currentPinIndex = i;
                System.out.println("Next pin to pick: " + currentPinIndex);
                return;
            }
        }
        // Если все пины взломаны
        currentPinIndex = pinCount;
    }

    @OnlyIn(Dist.CLIENT)
    public void handlePinResult(int pinIndex, boolean correct, boolean reset, boolean pickBroken, int newPinIndex) {
        // Обработка результата на клиенте
        this.currentPinIndex = newPinIndex;

        if (correct) {
            unlockedPins[pinIndex] = true;
        }

        if (reset) {
            resetProgress();
        }

        // Уведомляем экран
        if (player.level().isClientSide()) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.screen instanceof LockPickingScreen screen) {
                System.out.println("Calling screen.handlePinResult");
                screen.handlePinResult(pinIndex, correct, reset, pickBroken, newPinIndex);
            } else {
                System.out.println("ERROR: Screen is not LockPickingScreen! Actual: " +
                        (mc.screen != null ? mc.screen.getClass().getSimpleName() : "null"));
            }
        }
    }

//    protected boolean tryBreakPick(int attemptedPosition) {
//        ItemStack pickStack = player.getItemInHand(hand);
//        if (!isValidPick(pickStack)) {
//            return true; // Отмычка уже сломана
//        }
//
//        // Расчет шанса поломки
//        float breakChance = lockData.getBreakChance(pickStrength, currentPinIndex, attemptedPosition);
//
//        if (player.level().getRandom().nextFloat() < breakChance) {
//            // Ломаем отмычку
//            player.broadcastBreakEvent(hand);
//            pickStack.shrink(1);
//
//            // Ищем замену в инвентаре
//            if (pickStack.isEmpty()) {
//                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
//                    ItemStack stack = player.getInventory().getItem(i);
//                    if (isValidPick(stack)) {
//                        player.setItemInHand(hand, stack);
//                        player.getInventory().removeItemNoUpdate(i);
//                        break;
//                    }
//                }
//            }
//            return true;
//        }
//        return false;
//    }

//    protected boolean tryBreakPick(int attemptedPosition) {
//        ItemStack pickStack = player.getItemInHand(hand);
//        if (!isValidPick(pickStack)) {
//            return true; // Отмычка уже сломана
//        }
//
//        // УПРОЩЕННЫЙ РАСЧЕТ ШАНСА ПОЛОМКИ ДЛЯ ТЕСТИРОВАНИЯ
//        float baseBreakChance = 0.1f; // 10% базовый шанс вместо сложных расчетов
//
//        // Увеличиваем шанс если далеко от правильной позиции
//        int correctPosition = pinPositions[currentPinIndex];
//        int positionDiff = Math.abs(correctPosition - attemptedPosition);
//        float positionPenalty = positionDiff * 0.1f; // +10% за каждую позицию разницы
//
//        float finalBreakChance = Math.min(baseBreakChance + positionPenalty, 0.5f); // Максимум 50%
//
//        System.out.println("Break chance calculation:");
//        System.out.println("Correct position: " + correctPosition + ", Attempted: " + attemptedPosition);
//        System.out.println("Position diff: " + positionDiff);
//        System.out.println("Final break chance: " + finalBreakChance);
//
//        if (player.level().getRandom().nextFloat() < finalBreakChance) {
//            System.out.println("Pick broken!");
//            // Ломаем отмычку
//            player.broadcastBreakEvent(hand);
//            pickStack.shrink(1);
//            return true;
//        }
//
//        System.out.println("Pick survived");
//        return false;
//    }

    protected boolean tryBreakPick(int attemptedPosition) {
        ItemStack pickStack = player.getItemInHand(hand);
        if (!isValidPick(pickStack)) {
            return true;
        }

        // Более справедливый расчет шанса поломки
        float baseChance = 0.05f; // 5% базовый шанс
        float strengthPenalty = (1.0f - pickStrength) * 0.3f;
        float complexityPenalty = lockComplexity * 0.2f;

        float finalBreakChance = Math.min(baseChance + strengthPenalty + complexityPenalty, 0.3f);

        System.out.println("Break chance: " + finalBreakChance);
        return player.level().getRandom().nextFloat() < finalBreakChance;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY; // Запрещаем перемещение предметов
    }

    @Override
    public void removed(Player player) {
        super.removed(player);

        // Если замок успешно взломан, разблокируем его
        if (isOpen() && !player.level().isClientSide()) {
            LockManager lockManager = LockManager.get((ServerLevel) player.level());
            lockManager.removeLock(lockPos);

            player.displayClientMessage(Component.translatable("message.overgamelocks.lock_picked"), true);
            player.level().playSound(null, lockPos.getX() + 0.5, lockPos.getY() + 0.5, lockPos.getZ() + 0.5,
                    ModSounds.SUCCESS.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        }
    }

    // Скрытые слоты инвентаря
    private static class HiddenSlot extends Slot {
        public HiddenSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @OnlyIn(Dist.CLIENT)
        @Override
        public boolean isActive() {
            return false;
        }
    }

    // Сетевые компоненты
    public record Writer(InteractionHand hand, BlockPos lockPos,
                         LockData lockData) implements Consumer<FriendlyByteBuf> {

        @Override
        public void accept(FriendlyByteBuf buf) {
            buf.writeEnum(hand);
            buf.writeBlockPos(lockPos);
            // Сериализуем LockData
            buf.writeNbt(lockData.save());
        }
    }

    public record Provider(InteractionHand hand, BlockPos lockPos,
                           LockData lockData) implements MenuProvider {

        @Override
        public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
            return new LockPickingContainer(id, player, hand, lockPos, lockData);
        }

        @Override
        public Component getDisplayName() {
            return TITLE;
        }
    }
}