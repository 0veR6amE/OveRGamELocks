package overgame.locks.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class KeyItem extends Item {
    public KeyItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        if (stack.hasTag()) {
            String keyType = stack.getTag().getString("key_type");
            String lockId = stack.getTag().getString("lock_id");

            if ("original".equals(keyType)) {
                tooltip.add(Component.translatable("tooltip.overgamelocks.original").withStyle(ChatFormatting.GRAY));
            } else if ("copy".equals(keyType)) {
                tooltip.add(Component.translatable("tooltip.overgamelocks.copy").withStyle(ChatFormatting.GRAY));
            }

            if (!lockId.isEmpty() && flag.isAdvanced()) {
                tooltip.add(Component.translatable("tooltip.overgamelocks.lockid").append(lockId).withStyle(ChatFormatting.DARK_GRAY));
            }
        } else {
            tooltip.add(Component.translatable("tooltip.overgamelocks.uncodedkey").withStyle(ChatFormatting.RED));
        }

        super.appendHoverText(stack, level, tooltip, flag);
    }
}