package overgame.locks.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import overgame.locks.OvergameLocks;
import overgame.locks.network.toclient.*;
import overgame.locks.network.toserver.*;

public final class ModNetwork {
    public static final SimpleChannel MAIN = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(OvergameLocks.MODID, "main"),
            () -> "1.0",
            "1.0"::equals,
            "1.0"::equals
    );

    private ModNetwork() {}

    public static void register() {
        int id = 0;
        MAIN.registerMessage(id++, LockpickPinAttemptPacket.class, LockpickPinAttemptPacket::encode, LockpickPinAttemptPacket::decode, LockpickPinAttemptPacket::handle);
        MAIN.registerMessage(id++, LockpickPinResponsePacket.class, LockpickPinResponsePacket::encode, LockpickPinResponsePacket::decode, LockpickPinResponsePacket::handle);
        MAIN.registerMessage(id++, UpdateLockPacket.class, UpdateLockPacket::encode, UpdateLockPacket::decode, UpdateLockPacket::handle);
        MAIN.registerMessage(id++, RemoveLockPacket.class, RemoveLockPacket::encode, RemoveLockPacket::decode, RemoveLockPacket::handle);
        MAIN.registerMessage(id++, AddLockPacket.class, AddLockPacket::encode, AddLockPacket::decode, AddLockPacket::handle);
    }
}
