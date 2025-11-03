package overgame.locks.lock;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LockManager extends SavedData {
    private final Map<BlockPos, LockData> locks = new HashMap<>();
    private static final String DATA_NAME = "overgamelocks_locks";

    public LockManager() {
        // Конструктор по умолчанию
    }

    public static LockManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                LockManager::load,
                LockManager::new,
                DATA_NAME
        );
    }

    public static LockManager load(CompoundTag tag) {
        LockManager manager = new LockManager();
        ListTag locksList = tag.getList("locks", 10);

        for (int i = 0; i < locksList.size(); i++) {
            CompoundTag lockTag = locksList.getCompound(i);
            BlockPos pos = NbtUtils.readBlockPos(lockTag.getCompound("pos"));
            UUID lockId = lockTag.getUUID("lock_id");
            String lockType = lockTag.getString("lock_type");
            manager.locks.put(pos, new LockData(lockId, lockType));
        }
        return manager;
    }

    @NotNull
    @Override
    public CompoundTag save(@NotNull CompoundTag tag) {
        ListTag list = new ListTag();

        for (Map.Entry<BlockPos, LockData> entry : this.locks.entrySet()) {
            CompoundTag lockTag = new CompoundTag();
            lockTag.put("pos", NbtUtils.writeBlockPos(entry.getKey()));

            // ВАЖНО: Сохраняем ВСЕ данные замка, а не только ID и тип
            LockData lockData = entry.getValue();
            CompoundTag lockDataTag = lockData.save();

            // Копируем все поля из lockData в lockTag
            lockTag.putUUID("lock_id", lockDataTag.getUUID("lock_id"));
            lockTag.putString("lock_type", lockDataTag.getString("lock_type"));
            lockTag.putFloat("lock_strength", lockDataTag.getFloat("lock_strength"));
            lockTag.putBoolean("is_jammed", lockDataTag.getBoolean("is_jammed"));
            lockTag.putBoolean("was_picked", lockDataTag.getBoolean("was_picked"));
            lockTag.putInt("pick_attempts", lockDataTag.getInt("pick_attempts"));
            lockTag.putInt("pin_count", lockDataTag.getInt("pin_count"));
            lockTag.putIntArray("pin_positions", lockDataTag.getIntArray("pin_positions"));

            if (lockDataTag.contains("enchantments")) {
                lockTag.put("enchantments", lockDataTag.get("enchantments"));
            }

            list.add(lockTag);

            System.out.println("=== LOCK MANAGER SAVE ===");
            System.out.println("Saved lock at: " + entry.getKey());
            System.out.println("Pin count: " + lockData.getPinCount());
            System.out.println("Pin positions: " + Arrays.toString(lockData.getPinPositions()));
        }

        tag.put("locks", list);
        return tag;
    }

    public void addLock(BlockPos pos, UUID lockId, String lockType) {
        LockData lockData = new LockData(lockId, lockType);
        this.locks.put(pos, lockData);
        setDirty();

        System.out.println("=== LOCK MANAGER ADD ===");
        System.out.println("Added lock at: " + pos);
        System.out.println("Pin count: " + lockData.getPinCount());
        System.out.println("Pin positions: " + Arrays.toString(lockData.getPinPositions()));
    }

    public void removeLock(BlockPos pos) {
        this.locks.remove(pos);
        setDirty();
    }

    public LockData getLock(BlockPos pos) {
        return this.locks.get(pos);
    }

    public boolean isLocked(BlockPos pos) {
        return this.locks.containsKey(pos);
    }

    public Map<BlockPos, LockData> getAllLocks() {
        return new HashMap<>(this.locks);
    }

    public boolean hasLockAt(BlockPos pos) {
        return locks.containsKey(pos);
    }

    public void clearAllLocks() {
        this.locks.clear();
        setDirty();
    }
}