package overgame.locks.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PistonBaseBlock.class)
public abstract class PistonBaseBlockMixin {

    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private static void makeTrapDoorUnpushable(BlockState blockState, Level level, BlockPos pos, Direction direction, boolean allowDestroy, Direction pushDirection, CallbackInfoReturnable<Boolean> cir) {
        Block block = blockState.getBlock();
        if (block instanceof net.minecraft.world.level.block.TrapDoorBlock ||
                block instanceof net.minecraft.world.level.block.DoorBlock ||
                block instanceof net.minecraft.world.level.block.FenceGateBlock) {
            cir.setReturnValue(false);
        }
    }
}