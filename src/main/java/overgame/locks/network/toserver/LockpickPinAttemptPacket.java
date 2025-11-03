package overgame.locks.network.toserver;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.network.NetworkEvent;
import overgame.locks.container.LockPickingContainer;

import java.util.function.Supplier;

public class LockpickPinAttemptPacket {
    private final int windowId;
    private final int pinIndex;
    private final int attemptedPosition;

    public LockpickPinAttemptPacket(int windowId, int pinIndex, int attemptedPosition) {
        this.windowId = windowId;
        this.pinIndex = pinIndex;
        this.attemptedPosition = attemptedPosition;
    }

    public static LockpickPinAttemptPacket decode(FriendlyByteBuf buf) {
        return new LockpickPinAttemptPacket(
                buf.readInt(),
                buf.readInt(),
                buf.readInt()
        );
    }

    public static void encode(LockpickPinAttemptPacket pkt, FriendlyByteBuf buf) {
        buf.writeInt(pkt.windowId);
        buf.writeInt(pkt.pinIndex);
        buf.writeInt(pkt.attemptedPosition);
    }

    public static void handle(LockpickPinAttemptPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.containerMenu.containerId == pkt.windowId) {
                AbstractContainerMenu container = player.containerMenu;
                if (container instanceof LockPickingContainer lockpickMenu) {
                    lockpickMenu.tryPin(pkt.pinIndex, pkt.attemptedPosition);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}