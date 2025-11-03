package overgame.locks.network.toclient;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import overgame.locks.lock.LockData;
import overgame.locks.lock.LockManager;

import java.util.function.Supplier;

public record AddLockPacket(BlockPos pos, CompoundTag lockDataTag) {
    public AddLockPacket(BlockPos pos, LockData lockData) {
        this(pos, lockData.save());
    }

    // Добавляем конструктор для CompoundTag

    public static AddLockPacket decode(FriendlyByteBuf buf) {
        return new AddLockPacket(
                buf.readBlockPos(),
                buf.readNbt()
        );
    }

    public static void encode(AddLockPacket pkt, FriendlyByteBuf buf) {
        buf.writeBlockPos(pkt.pos);
        buf.writeNbt(pkt.lockDataTag);
    }

    public static void handle(AddLockPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.getServer() != null) {
                LockManager lockManager = LockManager.get(mc.level.getServer().overworld());
                LockData lockData = new LockData(pkt.lockDataTag);
                // Здесь можно добавить логику для клиентской стороны
            }
        });
        ctx.get().setPacketHandled(true);
    }
}