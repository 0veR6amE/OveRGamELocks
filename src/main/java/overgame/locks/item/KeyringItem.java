package overgame.locks.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import overgame.locks.init.ModItems;

import java.util.List;

public class KeyringItem extends Item {
    private static final int MAX_KEYS = 4;

    public KeyringItem(Item.Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack keyringStack, Slot slot, ClickAction action, Player player) {
        if (action == ClickAction.SECONDARY) {
            if (player.level().isClientSide) {
                return true;
            }

            ItemStack cursorStack = slot.getItem();
            if (cursorStack.isEmpty()) {
                return removeKey(keyringStack, player, slot);
            } else if (cursorStack.is(ModItems.KEY.get())) {
                return addKey(keyringStack, cursorStack, player, slot);
            }
        }
        return super.overrideStackedOnOther(keyringStack, slot, action, player);
    }

    private boolean addKey(ItemStack keyringStack, ItemStack keyStack, Player player, Slot slot) {
        CompoundTag tag = keyringStack.getOrCreateTag();
        ListTag keyList = tag.getList("Keys", 10);

        if (keyList.size() < MAX_KEYS) {
            CompoundTag keyTag = new CompoundTag();
            keyStack.save(keyTag);
            keyList.add(keyTag);
            tag.put("Keys", keyList);

            keyStack.shrink(1);
            player.displayClientMessage(Component.translatable("message.overgamelocks.key_added"), true);
            return true;
        }
        player.displayClientMessage(Component.translatable("message.overgamelocks.keyring_full"), true);
        return true;
    }

    private boolean removeKey(ItemStack keyringStack, Player player, Slot slot) {
        CompoundTag tag = keyringStack.getOrCreateTag();
        ListTag keyList = tag.getList("Keys", 10);

        if (!keyList.isEmpty()) {
            CompoundTag keyTag = keyList.getCompound(keyList.size() - 1);
            ItemStack keyStack = ItemStack.of(keyTag);

            // Пробуем создать копию ключа для проверки
            ItemStack keyCopy = keyStack.copy();

            // safeInsert возвращает ItemStack, а не boolean
            ItemStack remainingStack = slot.safeInsert(keyCopy);

            if (remainingStack.isEmpty()) {
                // Ключ успешно помещен в слот
                keyList.remove(keyList.size() - 1);

                // Если список стал пустым, можно удалить тег "Keys"
                if (keyList.isEmpty()) {
                    tag.remove("Keys");
                } else {
                    tag.put("Keys", keyList);
                }

                player.displayClientMessage(Component.translatable("message.overgamelocks.key_removed"), true);
                return true;
            } else {
                // Ключ не поместился в слот
                player.displayClientMessage(Component.translatable("message.overgamelocks.cannot_remove_key"), true);
                return true;
            }
        }
        player.displayClientMessage(Component.translatable("message.overgamelocks.keyring_empty"), true);
        return true;
    }

    @NotNull
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack keyringStack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            CompoundTag tag = keyringStack.getOrCreateTag();
            ListTag keyList = tag.getList("Keys", 10);

            if (!keyList.isEmpty()) {
                for (int i = 0; i < keyList.size(); i++) {
                    CompoundTag keyTag = keyList.getCompound(i);
                    ItemStack keyStack = ItemStack.of(keyTag);

                    InteractionResultHolder<ItemStack> result = keyStack.use(level, player, hand);

                    if (result.getResult() == InteractionResult.SUCCESS) {
                        keyList.set(i, keyStack.save(new CompoundTag()));
                        tag.put("Keys", keyList);
                        return InteractionResultHolder.success(keyringStack);
                    }
                }
                return InteractionResultHolder.pass(keyringStack);
            }
        }

        return InteractionResultHolder.pass(keyringStack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        CompoundTag tag = stack.getTag();

        int keyCount = 0;
        if (tag != null && tag.contains("Keys")) {
            ListTag keyList = tag.getList("Keys", 10);
            keyCount = keyList.size();
        }

        tooltip.add(Component.translatable("item.overgamelocks.keychain.keys", keyCount).withStyle(ChatFormatting.GRAY));

        super.appendHoverText(stack, level, tooltip, flag);
    }
}