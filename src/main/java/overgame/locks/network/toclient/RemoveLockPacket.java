package overgame.locks.network.toclient;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import overgame.locks.lock.LockManager;

import java.util.function.Supplier;

public class RemoveLockPacket {
    private final BlockPos pos;

    public RemoveLockPacket(BlockPos pos) {
        this.pos = pos;
    }

    public static RemoveLockPacket decode(FriendlyByteBuf buf) {
        return new RemoveLockPacket(buf.readBlockPos());
    }

    public static void encode(RemoveLockPacket pkt, FriendlyByteBuf buf) {
        buf.writeBlockPos(pkt.pos);
    }

    public static void handle(RemoveLockPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                LockManager lockManager = LockManager.get(mc.level.getServer().overworld());
                lockManager.removeLock(pkt.pos);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}