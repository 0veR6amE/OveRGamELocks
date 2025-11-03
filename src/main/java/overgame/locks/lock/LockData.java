package overgame.locks.lock;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.*;
import java.util.stream.Collectors;

public class LockData {
    private final UUID lockId;
    private final String lockType;

    // Новые поля для системы пинов
    private float lockStrength;           // Прочность замка (0.0-1.0)
    private boolean isJammed;             // Заклинил ли замок
    private boolean wasPicked;            // Был ли взломан
    private int pickAttempts;             // Количество попыток взлома
    private final Map<Enchantment, Integer> enchantments; // Заклинания на замке
    private final int[] pinPositions;     // Позиции пинов для мини-игры
    private int pinCount;                 // Количество пинов

    // Константы для баланса
    private static final float BASE_STRENGTH = 0.7f;
    private static final float JAM_CHANCE_PER_ATTEMPT = 0.15f;
    private static final int MAX_PIN_COUNT = 7;
    private static final int MIN_PIN_COUNT = 3;

    public LockData(UUID lockId, String lockType) {
        this.lockId = lockId;
        this.lockType = lockType;
        this.lockStrength = BASE_STRENGTH;
        this.isJammed = false;
        this.wasPicked = false;
        this.pickAttempts = 0;
        this.enchantments = new HashMap<>();
        this.pinCount = MIN_PIN_COUNT + new Random().nextInt(MAX_PIN_COUNT - MIN_PIN_COUNT + 1);
        this.pinPositions = generatePinPositions();
    }

    public LockData(CompoundTag tag) {
        if (tag.hasUUID("lock_id") && tag.contains("lock_type")) {
            this.lockId = tag.getUUID("lock_id");
            this.lockType = tag.getString("lock_type");
        } else {
            // Создаем случайные значения если данные повреждены
            this.lockId = UUID.randomUUID();
            this.lockType = "original";
        }
        this.lockStrength = tag.getFloat("lock_strength");
        this.isJammed = tag.getBoolean("is_jammed");
        this.wasPicked = tag.getBoolean("was_picked");
        this.pickAttempts = tag.getInt("pick_attempts");
        this.pinCount = tag.getInt("pin_count");

        // Загрузка пинов с проверкой
        int[] loadedPins = tag.getIntArray("pin_positions");
        if (loadedPins.length == pinCount) {
            this.pinPositions = loadedPins;
        } else {
            this.pinPositions = generatePinPositions();
        }

        // Загрузка зачарований
        this.enchantments = new HashMap<>();
        ListTag enchantmentsList = tag.getList("enchantments", Tag.TAG_COMPOUND);
        for (int i = 0; i < enchantmentsList.size(); i++) {
            CompoundTag enchantTag = enchantmentsList.getCompound(i);
            String enchantId = enchantTag.getString("id");
            int level = enchantTag.getInt("level");

            BuiltInRegistries.ENCHANTMENT.getOptional(new net.minecraft.resources.ResourceLocation(enchantId))
                    .ifPresent(enchantment -> this.enchantments.put(enchantment, level));
        }
    }

    public static LockManager load(CompoundTag tag) {
        LockManager manager = new LockManager();
        ListTag locksList = tag.getList("locks", 10);

        for (int i = 0; i < locksList.size(); i++) {
            CompoundTag lockTag = locksList.getCompound(i);
            BlockPos pos = NbtUtils.readBlockPos(lockTag.getCompound("pos"));
            UUID lockId = lockTag.getUUID("lock_id");
            String lockType = lockTag.getString("lock_type");

            // ВАЖНО: Загружаем ВСЕ данные замка из NBT, а не создаем новый
            CompoundTag lockDataTag = new CompoundTag();
            lockDataTag.putUUID("lock_id", lockTag.getUUID("lock_id"));
            lockDataTag.putString("lock_type", lockTag.getString("lock_type"));

            // Если есть дополнительные данные, загружаем их
            if (lockTag.contains("lock_strength")) {
                lockDataTag.putFloat("lock_strength", lockTag.getFloat("lock_strength"));
            }
            if (lockTag.contains("is_jammed")) {
                lockDataTag.putBoolean("is_jammed", lockTag.getBoolean("is_jammed"));
            }
            if (lockTag.contains("was_picked")) {
                lockDataTag.putBoolean("was_picked", lockTag.getBoolean("was_picked"));
            }
            if (lockTag.contains("pick_attempts")) {
                lockDataTag.putInt("pick_attempts", lockTag.getInt("pick_attempts"));
            }
            if (lockTag.contains("pin_count")) {
                lockDataTag.putInt("pin_count", lockTag.getInt("pin_count"));
            }
            if (lockTag.contains("pin_positions")) {
                lockDataTag.putIntArray("pin_positions", lockTag.getIntArray("pin_positions"));
            }
            if (lockTag.contains("enchantments")) {
                lockDataTag.put("enchantments", lockTag.get("enchantments"));
            }

            LockData lockData = new LockData(lockDataTag);
            manager.addLock(pos, lockId, lockType);

            System.out.println("=== LOCK MANAGER LOAD ===");
            System.out.println("Loaded lock at: " + pos);
            System.out.println("Pin count: " + lockData.getPinCount());
            System.out.println("Pin positions: " + Arrays.toString(lockData.getPinPositions()));
        }
        return manager;
    }

    // Генерация случайных позиций пинов
    private int[] generatePinPositions() {
        int[] positions = new int[pinCount];
        Random rand = new Random();

        float complexity = getComplexity();

        for (int i = 0; i < pinCount; i++) {
            if (i == 0) {
                // Первый пин - самый легкий (низкие позиции)
                positions[i] = rand.nextInt(3 + (int)(complexity * 2));
            } else {
                // Последующие пины могут быть сложнее
                int minPos = Math.max(0, positions[i-1] - 1);
                int maxPos = Math.min(9, positions[i-1] + 2 + (int)(complexity * 3));
                positions[i] = minPos + rand.nextInt(maxPos - minPos + 1);
            }
        }
        System.out.println("Generated pin positions: " + Arrays.toString(positions));
        return positions;
    }

    // Сериализация в NBT
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("lock_id", lockId);
        tag.putString("lock_type", lockType);
        tag.putFloat("lock_strength", lockStrength);
        tag.putBoolean("is_jammed", isJammed);
        tag.putBoolean("was_picked", wasPicked);
        tag.putInt("pick_attempts", pickAttempts);
        tag.putInt("pin_count", pinCount);
        tag.putIntArray("pin_positions", pinPositions);

        // Сохранение зачарований
        ListTag enchantmentsList = new ListTag();
        for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
            CompoundTag enchantTag = new CompoundTag();
            enchantTag.putString("id", BuiltInRegistries.ENCHANTMENT.getKey(entry.getKey()).toString());
            enchantTag.putInt("level", entry.getValue());
            enchantmentsList.add(enchantTag);
        }
        tag.put("enchantments", enchantmentsList);

        return tag;
    }

    // Геттеры
    public UUID getLockId() { return lockId; }
    public String getLockType() { return lockType; }
    public float getLockStrength() { return lockStrength; }
    public boolean isJammed() { return isJammed; }
    public boolean wasPicked() { return wasPicked; }
    public int getPickAttempts() { return pickAttempts; }
    public int getPinCount() { return pinCount; }
    public int[] getPinPositions() { return pinPositions; }
    public Map<Enchantment, Integer> getEnchantments() { return new HashMap<>(enchantments); }

    // Сеттеры и методы изменения состояния
    public void setLockStrength(float strength) {
        this.lockStrength = Math.max(0.0f, Math.min(1.0f, strength));
    }

    public void setJammed(boolean jammed) {
        this.isJammed = jammed;
    }

    public void markAsPicked() {
        this.wasPicked = true;
        this.pickAttempts++;
    }

    public void incrementAttempts() {
        this.pickAttempts++;
        // Шанс заклинивания увеличивается с каждой попыткой
        if (!isJammed && new Random().nextFloat() < JAM_CHANCE_PER_ATTEMPT * pickAttempts) {
            //this.isJammed = true; Вернуть
            this.isJammed = false;
        }
    }

    // Методы для работы с зачарованиями
    public void addEnchantment(Enchantment enchantment, int level) {
        this.enchantments.put(enchantment, level);
    }

    public void removeEnchantment(Enchantment enchantment) {
        this.enchantments.remove(enchantment);
    }

    public boolean hasEnchantment(Enchantment enchantment) {
        return this.enchantments.containsKey(enchantment);
    }

    public int getEnchantmentLevel(Enchantment enchantment) {
        return this.enchantments.getOrDefault(enchantment, 0);
    }

    // Вспомогательные методы для системы сложности
    public float getComplexity() {
        // Базовая сложность + бонус от зачарований
        float baseComplexity = lockStrength;
        int complexityLevel = getEnchantmentLevel(getComplexityEnchantment());
        return Math.min(1.0f, baseComplexity + (complexityLevel * 0.1f));
    }

    public boolean hasSturdyEnchantment() {
        return hasEnchantment(getSturdyEnchantment());
    }

    public boolean hasShockingEnchantment() {
        return hasEnchantment(getShockingEnchantment());
    }

    public int getSturdyLevel() {
        return getEnchantmentLevel(getSturdyEnchantment());
    }

    public int getShockingLevel() {
        return getEnchantmentLevel(getShockingEnchantment());
    }

    // Методы для получения конкретных зачарований (нужно определить)
    private Enchantment getComplexityEnchantment() {
        // Вернуть зачарование сложности
        return BuiltInRegistries.ENCHANTMENT.get(new net.minecraft.resources.ResourceLocation("overgamelocks:complexity"));
    }

    private Enchantment getSturdyEnchantment() {
        // Вернуть зачарование прочности
        return BuiltInRegistries.ENCHANTMENT.get(new net.minecraft.resources.ResourceLocation("overgamelocks:sturdy"));
    }

    private Enchantment getShockingEnchantment() {
        // Вернуть шоковое зачарование
        return BuiltInRegistries.ENCHANTMENT.get(new net.minecraft.resources.ResourceLocation("overgamelocks:shocking"));
    }

    // Метод для проверки возможности взлома
    public boolean canBePicked(float pickStrength) {
        return !isJammed && pickStrength >= getComplexity() * 0.5f;
    }

    // Метод для расчета шанса поломки отмычки
    public float getBreakChance(float pickStrength, int pinIndex, int attemptedPosition) {
        if (pinIndex < 0 || pinIndex >= pinCount) return 1.0f;

        float positionDiff = Math.abs(pinPositions[pinIndex] - attemptedPosition);
        float baseChance = (1.0f - pickStrength) * getComplexity();
        float sturdyModifier = hasSturdyEnchantment() ? (1.0f - getSturdyLevel() * 0.2f) : 1.0f;
        float positionPenalty = Math.min(1.0f, positionDiff * 0.15f);

        return baseChance * sturdyModifier * positionPenalty;
    }

    public boolean isValid() {
        return lockId != null && lockType != null && pinPositions != null && pinPositions.length == pinCount;
    }

    @Override
    public String toString() {
        return String.format("LockData{id=%s, type=%s, strength=%.2f, jammed=%s, picked=%s, attempts=%d, pins=%d}",
                lockId, lockType, lockStrength, isJammed, wasPicked, pickAttempts, pinCount);
    }
}