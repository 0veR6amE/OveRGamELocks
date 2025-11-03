package overgame.locks.init;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import overgame.locks.OvergameLocks;
import overgame.locks.block.KeymakerTableBlock;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, OvergameLocks.MODID);

    public static final RegistryObject<Block> KEYMAKER_TABLE = BLOCKS.register("keymaker_table",
            () -> new KeymakerTableBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS)));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}