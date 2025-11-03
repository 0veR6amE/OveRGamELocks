package overgame.locks.init;

import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import overgame.locks.OvergameLocks;
import overgame.locks.container.LockPickingContainer;

public final class ModContainerTypes
{
    public static final DeferredRegister<MenuType<?>>
            CONTAINER_TYPES = DeferredRegister.create(ForgeRegistries.MENU_TYPES, OvergameLocks.MODID);

    public static final RegistryObject<MenuType<LockPickingContainer>>
            LOCKPICKING = add("lockpicking", new MenuType<>(LockPickingContainer.FACTORY, FeatureFlags.DEFAULT_FLAGS));

    private ModContainerTypes() {}

    public static void register()
    {
        CONTAINER_TYPES.register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static <T extends AbstractContainerMenu> RegistryObject<MenuType<T>> add(String name, MenuType<T> type)
    {
        return CONTAINER_TYPES.register(name, () -> type);
    }
}
