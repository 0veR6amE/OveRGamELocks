package overgame.locks;

import overgame.locks.init.*;
import overgame.locks.lock.LockEventHandler;
import overgame.locks.lock.PlacementRestrictionHandler;
import overgame.locks.init.ModMenuTypes;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("overgamelocks")
public class OvergameLocks {
    public static final String MODID = "overgamelocks";

    public OvergameLocks() {
        IEventBus eventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModItems.register(eventBus);
        ModBlocks.register(eventBus);
        ModMenuTypes.register(eventBus);
        ModSounds.register(eventBus);
        ModCreativeTabs.register(eventBus);

        ModContainerTypes.register();
        ModNetwork.register();

        MinecraftForge.EVENT_BUS.register(LockEventHandler.class);
        MinecraftForge.EVENT_BUS.register(PlacementRestrictionHandler.class);
    }
}