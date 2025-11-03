package overgame.locks.menu;

import overgame.locks.container.KeymakerTableContainer;
import overgame.locks.init.ModItems;
import overgame.locks.init.ModMenuTypes;
import overgame.locks.init.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class KeymakerTableMenu extends AbstractContainerMenu {
    private final Container container;
    private boolean isUpdating = false;

    public KeymakerTableMenu(int containerId, Inventory playerInventory, FriendlyByteBuf data) {
        this(containerId, playerInventory, new KeymakerTableContainer(null, 4));
    }

    public KeymakerTableMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new KeymakerTableContainer(null, 4));
    }

    public KeymakerTableMenu(int id, Inventory playerInventory, Container container) {
        super(ModMenuTypes.KEYMAKER_TABLE_MENU.get(), id);

        if (container instanceof KeymakerTableContainer) {
            ((KeymakerTableContainer)container).menu = this;
        }

        this.container = container;

        checkContainerSize(container, 4);
        container.startOpen(playerInventory.player);

        // Input slot 1 - для ключей/замков
        this.addSlot(new Slot(container, 0, 21, 17) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(ModItems.KEY_BLANK.get()) || stack.is(ModItems.KEY.get()) || stack.is(ModItems.LOCK.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Input slot 2 - для заготовок
        this.addSlot(new Slot(container, 1, 21, 54) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(ModItems.LOCK_BLANK.get()) || stack.is(ModItems.KEY_BLANK.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Output slots
        this.addSlot(new ResultSlot(playerInventory.player, container, 2, 101, 35));
        this.addSlot(new ResultSlot(playerInventory.player, container, 3, 131, 35));

        addPlayerInventory(playerInventory);
        slotsChanged(container);
    }

    private void addPlayerInventory(Inventory playerInventory) {
        // Player inventory
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < 9; i++) {
                this.addSlot(new Slot(playerInventory, i + row * 9 + 9, 8 + i * 18, 84 + row * 18));
            }
        }

        // Hotbar
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return container.stillValid(player);
    }

    @Override
    public void slotsChanged(@NotNull Container container) {
        super.slotsChanged(container);
        updateCraftingResult();
    }

    private void updateCraftingResult() {
        if (this.isUpdating) return;

        this.isUpdating = true;

        try {
            if (container instanceof KeymakerTableContainer) {
                ((KeymakerTableContainer)container).setSuppressUpdates(true);
            }

            ItemStack input0 = container.getItem(0);
            ItemStack input1 = container.getItem(1);
            ItemStack resultSlot2 = container.getItem(2);
            ItemStack resultSlot3 = container.getItem(3);

            if (resultSlot2.isEmpty() && resultSlot3.isEmpty()) {
                if (!input0.isEmpty() && !input1.isEmpty()) {
                    // Создание нового набора ключ+замок
                    if (input0.is(ModItems.KEY_BLANK.get()) && input1.is(ModItems.LOCK_BLANK.get())) {
                        ItemStack key = new ItemStack(ModItems.KEY.get());
                        ItemStack lock = new ItemStack(ModItems.LOCK.get());
                        String uniqueID = UUID.randomUUID().toString();

                        key.getOrCreateTag().putString("lock_id", uniqueID);
                        key.getOrCreateTag().putString("key_type", "original");
                        lock.getOrCreateTag().putString("lock_id", uniqueID);

                        container.setItem(2, key);
                        container.setItem(3, lock);
                    }
                    // Копирование ключа
                    else if (input0.is(ModItems.KEY.get()) && input0.hasTag() && input1.is(ModItems.KEY_BLANK.get())) {
                        String lockId = input0.getTag().getString("lock_id");

                        ItemStack originalKey = input0.copy();
                        ItemStack copyKey = new ItemStack(ModItems.KEY.get());

                        originalKey.getOrCreateTag().putString("key_type", "original");
                        copyKey.getOrCreateTag().putString("lock_id", lockId);
                        copyKey.getOrCreateTag().putString("key_type", "copy");

                        container.setItem(2, originalKey);
                        container.setItem(3, copyKey);
                    }
                    // Копирование замка
                    else if (input0.is(ModItems.LOCK.get()) && input0.hasTag() && input1.is(ModItems.LOCK_BLANK.get())) {
                        String lockId = input0.getTag().getString("lock_id");
                        String lockType = input0.getTag().getString("lock_type");
                        if (lockType.isEmpty()) lockType = "original";

                        ItemStack originalLock = input0.copy();
                        ItemStack copyLock = new ItemStack(ModItems.LOCK.get());

                        originalLock.getOrCreateTag().putString("lock_id", lockId);
                        originalLock.getOrCreateTag().putString("lock_type", lockType);
                        copyLock.getOrCreateTag().putString("lock_id", lockId);
                        copyLock.getOrCreateTag().putString("lock_type", "copy");

                        container.setItem(2, originalLock);
                        container.setItem(3, copyLock);
                    }
                }
            }
            broadcastChanges();
        } finally {
            if (container instanceof KeymakerTableContainer) {
                ((KeymakerTableContainer)container).setSuppressUpdates(false);
            }
            this.isUpdating = false;
        }
    }

    @NotNull
    @Override
    public ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack stackInSlot = slot.getItem();
            itemstack = stackInSlot.copy();

            if (index < 4) {
                if (!this.moveItemStackTo(stackInSlot, 4, 40, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stackInSlot, itemstack);
            } else if (stackInSlot.is(ModItems.KEY_BLANK.get()) || stackInSlot.is(ModItems.KEY.get()) || stackInSlot.is(ModItems.LOCK.get())) {
                if (!this.moveItemStackTo(stackInSlot, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (stackInSlot.is(ModItems.LOCK_BLANK.get())) {
                if (!this.moveItemStackTo(stackInSlot, 1, 2, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index < 31) {
                if (!this.moveItemStackTo(stackInSlot, 31, 40, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stackInSlot, 4, 31, false)) {
                return ItemStack.EMPTY;
            }

            if (stackInSlot.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (stackInSlot.getCount() == itemstack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, stackInSlot);
        }

        return itemstack;
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);

        // Возвращаем предметы из входных слотов
        for (int i = 0; i < 2; i++) {
            ItemStack itemstack = container.getItem(i);
            if (!itemstack.isEmpty()) {
                player.getInventory().placeItemBackInInventory(itemstack);
            }
        }

        // Возвращаем предметы из выходных слотов, если входы не использованы
        boolean inputsConsumed = (container.getItem(0).isEmpty() && container.getItem(1).isEmpty());

        if (inputsConsumed) {
            for (int j = 2; j < 4; j++) {
                ItemStack itemstack = container.getItem(j);
                if (!itemstack.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(itemstack);
                }
            }
        } else {
            for (int j = 2; j < 4; j++) {
                container.removeItemNoUpdate(j);
            }
        }
    }

    private static class ResultSlot extends Slot {
        public ResultSlot(Player player, Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            return false;
        }

        @Override
        public void onTake(@NotNull Player player, @NotNull ItemStack stack) {
            super.onTake(player, stack);

            ItemStack input1 = this.container.getItem(0);
            ItemStack input2 = this.container.getItem(1);

            if (!input1.isEmpty() && !input2.isEmpty()) {
                input1.shrink(1);
                input2.shrink(1);
                this.container.setChanged();
            }
            player.level().playSound(null, player.blockPosition(), ModSounds.TAKE_RESULT.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }
}