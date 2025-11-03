package overgame.locks.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import overgame.locks.OvergameLocks;

public class ModItemsTag {
    // Максимально простые теги
    public static final TagKey<Item> LOCKPICKS = TagKey.create(ForgeRegistries.ITEMS.getRegistryKey(),
            new ResourceLocation(OvergameLocks.MODID, "lockpicks"));

    public static final TagKey<Item> KEYS = TagKey.create(ForgeRegistries.ITEMS.getRegistryKey(),
            new ResourceLocation(OvergameLocks.MODID, "keys"));

    public static final TagKey<Item> LOCKS = TagKey.create(ForgeRegistries.ITEMS.getRegistryKey(),
            new ResourceLocation(OvergameLocks.MODID, "locks"));
}