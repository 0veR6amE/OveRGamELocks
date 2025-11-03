package overgame.locks.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.NotNull;
import overgame.locks.OvergameLocks;
import overgame.locks.container.LockPickingContainer;
import overgame.locks.init.ModEnchantments;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkHooks;
import overgame.locks.lock.LockData;
import overgame.locks.lock.LockEventHandler;
import overgame.locks.lock.LockManager;

import java.util.List;
import java.util.stream.Collectors;

public class LockPickItem extends Item
{
    public static final Component TOO_COMPLEX_MESSAGE = Component.translatable(OvergameLocks.MODID + ".status.too_complex");

    public final float strength;

    public LockPickItem(float strength, Properties props)
    {
        super(props);
        this.strength = strength;
    }

    public static final String KEY_STRENGTH = "Strength";

    public static float getOrSetStrength(ItemStack stack) {
        CompoundTag nbt = stack.getOrCreateTag();

        // Проверяем, является ли предмет отмычкой
        if (!(stack.getItem() instanceof LockPickItem)) {
            System.out.println("WARNING: getOrSetStrength called on non-lockpick item: " + stack.getItem());
            return 0.0f; // Возвращаем 0 для не-отмычек
        }

        if (!nbt.contains(KEY_STRENGTH)) {
            float strength = ((LockPickItem) stack.getItem()).strength;
            nbt.putFloat(KEY_STRENGTH, strength);
            System.out.println("Set strength for lockpick: " + strength);
            return strength;
        }

        float strength = nbt.getFloat(KEY_STRENGTH);
        System.out.println("Retrieved strength: " + strength);
        return strength;
    }

    public static boolean canPick(ItemStack stack, int cmp)
    {
        return getOrSetStrength(stack) > cmp * 0.25f;
    }


    public static boolean canPick(BlockPos pos, ItemStack stack, LockManager lockManager) {
        // Сначала проверяем, что это отмычка
        if (!(stack.getItem() instanceof LockPickItem)) {
            System.out.println("canPick: Item is not a lockpick");
            return false;
        }

        LockData lockData = lockManager.getLock(pos);
        if (lockData == null) {
            System.out.println("canPick: No lock data at position " + pos);
            return false;
        }

        float pickStrength = getOrSetStrength(stack);
        float lockComplexity = lockData.getComplexity();

        System.out.println("canPick: strength=" + pickStrength + ", complexity=" + lockComplexity);

        // Отмычка может взломать замок, если ее прочность больше сложности замка
        boolean canPick = pickStrength >= lockComplexity * 0.5f;
        System.out.println("canPick result: " + canPick);

        return canPick;
    }


    @Override
    public InteractionResult useOn(UseOnContext ctx)
    {
        Level world = ctx.getLevel();
        Player player = ctx.getPlayer();
        BlockPos pos = ctx.getClickedPos();

        // Проверяем, заблокирован ли блок
        if (!(world instanceof ServerLevel serverLevel)) {
            return world.isClientSide ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }

        LockManager lockManager = LockManager.get(serverLevel);

        // Получаем данные замка
        LockData lockData = LockEventHandler.getLockData(pos, world, lockManager);
        if (lockData == null) {
            return InteractionResult.PASS;
        }

        ItemStack pickStack = ctx.getItemInHand();

        // Проверяем, может ли отмычка взломать этот замок
        if (!canPick(pos, pickStack, lockManager)) {
            if (world.isClientSide) {
                player.displayClientMessage(TOO_COMPLEX_MESSAGE, true);
            }
            return InteractionResult.PASS;
        }

        // Проверяем, не заклинил ли замок
        if (lockData.isJammed()) {
            if (world.isClientSide) {
                player.displayClientMessage(Component.translatable(OvergameLocks.MODID + ".status.jammed"), true);
            }
            return InteractionResult.FAIL;
        }

        // Проверяем, можно ли вообще взломать этот замок
        float pickStrength = getOrSetStrength(pickStack);
        if (!lockData.canBePicked(pickStrength)) {
            if (world.isClientSide) {
                player.displayClientMessage(Component.translatable(OvergameLocks.MODID + ".status.too_strong"), true);
            }
            return InteractionResult.FAIL;
        }

        if (world.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        InteractionHand hand = ctx.getHand();

        MenuProvider menuProvider = new LockPickingContainer.Provider(hand, pos, lockData);
        NetworkHooks.openScreen((ServerPlayer) player, menuProvider, buf -> {
            buf.writeEnum(hand);
            buf.writeBlockPos(pos);
            buf.writeNbt(lockData.save());
        });
        return InteractionResult.SUCCESS;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, Level world, List<Component> lines, TooltipFlag flag)
    {
        super.appendHoverText(stack, world, lines, flag);
        lines.add(Component.translatable(OvergameLocks.MODID + ".tooltip.strength", ItemStack.ATTRIBUTE_MODIFIER_FORMAT.format(stack.hasTag() && stack.getTag().contains(KEY_STRENGTH) ? stack.getTag().getFloat(KEY_STRENGTH) : this.strength)).withStyle(ChatFormatting.DARK_GREEN));
    }
}
