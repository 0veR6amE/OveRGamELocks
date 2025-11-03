package overgame.locks.lock;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import overgame.locks.OvergameLocks;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Mod.EventBusSubscriber(modid= OvergameLocks.MODID)
public class PlacementRestrictionHandler {
    private static final Set<ResourceLocation> RESTRICTED_BLOCKS = new HashSet<>();

    static {
        RESTRICTED_BLOCKS.add(new ResourceLocation("minecraft", "hopper"));
        RESTRICTED_BLOCKS.add(new ResourceLocation("create", "chute"));
        RESTRICTED_BLOCKS.add(new ResourceLocation("create", "smart_chute"));
        RESTRICTED_BLOCKS.add(new ResourceLocation("create", "brass_funnel"));
        RESTRICTED_BLOCKS.add(new ResourceLocation("create", "portable_storage_interface"));
    }

    @SubscribeEvent
    public static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        Level level = (Level) event.getLevel();
        if (level.isClientSide()) return;

        BlockState placedBlock = event.getPlacedBlock();
        ResourceLocation blockKey = ForgeRegistries.BLOCKS.getKey(placedBlock.getBlock());
        if (blockKey != null && RESTRICTED_BLOCKS.contains(blockKey)) {
            BlockPos placedPos = event.getPos();

            if (isLockedNearby(level, placedPos)) {
                level.destroyBlock(placedPos, true);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) return;

        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        BlockPos pos = event.getPos();

        if (!stack.isEmpty() && stack.is(Items.ENDER_PEARL) && isLockedNearby(level, pos)) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
            return;
        }
    }

    private static boolean isLockedNearby(Level level, BlockPos pos) {
        MinecraftServer server = level.getServer();
        if (server == null) return false;

        LockManager lockManager = LockManager.get(server.overworld());

        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos checkPos = pos.offset(dx, dy, dz);
                    if (isLocked(checkPos, level, lockManager)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isLocked(BlockPos pos, Level level, LockManager lockManager) {
        return lockManager.isLocked(pos);
    }
}