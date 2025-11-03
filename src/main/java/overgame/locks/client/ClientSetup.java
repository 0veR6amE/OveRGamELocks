package overgame.locks.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import overgame.locks.client.gui.LockPickingScreen;
import overgame.locks.init.ModContainerTypes;
import overgame.locks.init.ModItems;
import overgame.locks.init.ModMenuTypes;
import net.minecraft.client.gui.screens.MenuScreens;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD, value = {Dist.CLIENT})
public class ClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenuTypes.KEYMAKER_TABLE_MENU.get(), overgame.locks.client.gui.KeymakerTableScreen::new);

            ItemProperties.register(ModItems.KEYRING.get(), new ResourceLocation("keys"),
                    (stack, level, entity, seed) -> {
                        if (stack.hasTag() && stack.getTag().contains("Keys")) {
                            return stack.getTag().getList("Keys", 10).size();
                        }
                        return 0;
                    });
        });
        event.enqueueWork(() -> {
            try {
                // Регистрируем экран для контейнера взлома
                MenuScreens.register(ModContainerTypes.LOCKPICKING.get(), LockPickingScreen::new);
                System.out.println("LockPickingScreen registered successfully!");
            } catch (Exception e) {
                System.out.println("ERROR registering LockPickingScreen: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
}