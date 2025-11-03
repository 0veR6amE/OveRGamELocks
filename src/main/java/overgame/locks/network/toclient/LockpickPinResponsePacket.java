package overgame.locks.network.toclient;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import overgame.locks.client.gui.LockPickingScreen;

import java.util.function.Supplier;

public class LockpickPinResponsePacket {
    private final int pinIndex;
    private final boolean correct;
    private final boolean reset;
    private final boolean pickBroken;
    private final int currentPinIndex;

    public LockpickPinResponsePacket(int pinIndex, boolean correct, boolean reset, boolean pickBroken, int currentPinIndex) {
        this.pinIndex = pinIndex;
        this.correct = correct;
        this.reset = reset;
        this.pickBroken = pickBroken;
        this.currentPinIndex = currentPinIndex;
    }

    public static LockpickPinResponsePacket decode(FriendlyByteBuf buf) {
        return new LockpickPinResponsePacket(
                buf.readInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readInt()
        );
    }

    public static void encode(LockpickPinResponsePacket pkt, FriendlyByteBuf buf) {
        buf.writeInt(pkt.pinIndex);
        buf.writeBoolean(pkt.correct);
        buf.writeBoolean(pkt.reset);
        buf.writeBoolean(pkt.pickBroken);
        buf.writeInt(pkt.currentPinIndex);
    }

    public static void handle(LockpickPinResponsePacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();

            // Проверяем, что открыт нужный экран
            if (mc.screen instanceof LockPickingScreen) {
                LockPickingScreen screen = (LockPickingScreen) mc.screen;
                screen.handlePinResult(pkt.pinIndex, pkt.correct, pkt.reset, pkt.pickBroken, pkt.currentPinIndex);
                System.out.println("Pin result handled in screen");
            } else {
                System.out.println("WARNING: LockPickingScreen not found when handling pin result");
            }
        });
        ctx.get().setPacketHandled(true);
    }
}