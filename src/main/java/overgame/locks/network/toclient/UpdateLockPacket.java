package overgame.locks.network.toclient;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import overgame.locks.lock.LockData;
import overgame.locks.lock.LockManager;

import java.util.function.Supplier;

public record UpdateLockPacket(BlockPos pos, CompoundTag lockDataTag) {
    public UpdateLockPacket(BlockPos pos, LockData lockData) {
        this(pos, lockData.save());
    }

    // Добавляем конструктор для CompoundTag

    public static UpdateLockPacket decode(FriendlyByteBuf buf) {
        return new UpdateLockPacket(
                buf.readBlockPos(),
                buf.readNbt()
        );
    }

    public static void encode(UpdateLockPacket pkt, FriendlyByteBuf buf) {
        buf.writeBlockPos(pkt.pos);
        buf.writeNbt(pkt.lockDataTag);
    }

    public static void handle(UpdateLockPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.getServer() != null) {
                LockManager lockManager = LockManager.get(mc.level.getServer().overworld());
                LockData newLockData = new LockData(pkt.lockDataTag);
                // Обновляем данные замка
                LockData existingLock = lockManager.getLock(pkt.pos);
                if (existingLock != null) {
                    // Копируем важные поля из нового LockData в существующий
                    existingLock.setLockStrength(newLockData.getLockStrength());
                    existingLock.setJammed(newLockData.isJammed());
                    // ... другие поля
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}