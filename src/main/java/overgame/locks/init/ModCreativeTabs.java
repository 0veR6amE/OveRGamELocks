package overgame.locks.init;

import overgame.locks.OvergameLocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, OvergameLocks.MODID);

    public static final RegistryObject<CreativeModeTab> GRAPESLOCK_TAB = CREATIVE_TABS.register("overgamelocks_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.overgamelocks_tab"))
                    .icon(() -> new ItemStack(ModItems.LOCK.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.MASTER_KEY.get());
                        output.accept(ModItems.KEY.get());
                        output.accept(ModItems.LOCK.get());
                        output.accept(ModItems.KEY_BLANK.get());
                        output.accept(ModItems.LOCK_BLANK.get());
                        output.accept(ModItems.LOCKPICK.get());
                        output.accept(ModItems.KEYRING.get());
                        output.accept(ModBlocks.KEYMAKER_TABLE.get());
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_TABS.register(eventBus);
    }
}