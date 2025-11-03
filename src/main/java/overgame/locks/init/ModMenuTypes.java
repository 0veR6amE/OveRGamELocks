package overgame.locks.init;

import overgame.locks.menu.KeymakerTableMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, "overgamelocks");

    public static final RegistryObject<MenuType<KeymakerTableMenu>> KEYMAKER_TABLE_MENU = MENU_TYPES
            .register("keymaker_table_menu", () -> IForgeMenuType.create(KeymakerTableMenu::new));

    public static void register(IEventBus eventBus) {
        MENU_TYPES.register(eventBus);
    }
}