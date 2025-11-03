package overgame.locks.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MasterKeyItem extends Item {

    public MasterKeyItem() {
        super(new Properties()
                .stacksTo(1)
                .rarity(Rarity.EPIC) // Делаем эпическим для визуального выделения
        );
    }

    // Метод для проверки, является ли предмет мастер-ключом
    public static boolean isMasterKey(ItemStack stack) {
        return stack.getItem() instanceof MasterKeyItem;
    }

    // Мастер-ключ может открывать любые замки
    public static boolean canOpenAnyLock() {
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.overgame_locks.master_key");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.overgame_locks.master_key.tooltip"));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
