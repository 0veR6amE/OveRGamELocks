package overgame.locks.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class LockItem extends Item {
    public LockItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        if (stack.hasTag()) {
            String lockId = stack.getTag().getString("lock_id");
            String lockType = stack.getTag().getString("lock_type");

            if ("copy".equals(lockType)) {
                tooltip.add(Component.translatable("tooltip.overgamelocks.copy").withStyle(ChatFormatting.GRAY));
            } else {
                tooltip.add(Component.translatable("tooltip.overgamelocks.original").withStyle(ChatFormatting.GRAY));
            }

            if (!lockId.isEmpty() && flag.isAdvanced()) {
                tooltip.add(Component.translatable("tooltip.overgamelocks.lockid").append(lockId).withStyle(ChatFormatting.DARK_GRAY));
            }
        } else {
            tooltip.add(Component.translatable("tooltip.overgamelocks.uncodedlock").withStyle(ChatFormatting.RED));
        }

        super.appendHoverText(stack, level, tooltip, flag);
    }
}