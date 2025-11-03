package overgame.locks.command;


import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkHooks;
import overgame.locks.OvergameLocks;
import overgame.locks.container.LockPickingContainer;
import overgame.locks.lock.LockData;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = OvergameLocks.MODID)
public class ScreenTestCommand {

    @SubscribeEvent
    public static void onCommandRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("testscreen")
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    BlockPos pos = player.blockPosition();

                    System.out.println("=== TEST SCREEN COMMAND ===");

                    // Создаем тестовые данные
                    LockData testLockData = new LockData(UUID.randomUUID(), "test");

                    // Открываем экран
                    MenuProvider menuProvider = new LockPickingContainer.Provider(
                            InteractionHand.MAIN_HAND, pos, testLockData
                    );

                    try {
                        NetworkHooks.openScreen(player, menuProvider, buf -> {
                            buf.writeEnum(InteractionHand.MAIN_HAND);
                            buf.writeBlockPos(pos);
                            buf.writeNbt(testLockData.save());
                        });
                        System.out.println("Screen opening attempted");
                        player.sendSystemMessage(Component.literal("Screen opening attempted - check console"));
                    } catch (Exception e) {
                        System.out.println("ERROR: " + e.getMessage());
                        e.printStackTrace();
                        player.sendSystemMessage(Component.literal("Error: " + e.getMessage()));
                    }

                    return 1;
                }));

        event.getDispatcher().register(Commands.literal("stabilitytest")
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    BlockPos pos = player.blockPosition();

                    System.out.println("=== STABILITY TEST ===");

                    // Создаем тестовый замок
                    LockData testLock = new LockData(UUID.randomUUID(), "test");
                    testLock.setLockStrength(0.5f); // Простой замок

                    // Открываем экран
                    MenuProvider provider = new LockPickingContainer.Provider(
                            InteractionHand.MAIN_HAND, pos, testLock
                    );

                    NetworkHooks.openScreen(player, provider, buf -> {
                        buf.writeEnum(InteractionHand.MAIN_HAND);
                        buf.writeBlockPos(pos);
                        buf.writeNbt(testLock.save());
                    });

                    player.sendSystemMessage(Component.literal("Stability test started - check console"));

                    return 1;
                }));

    }



}