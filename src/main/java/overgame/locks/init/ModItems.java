package overgame.locks.init;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import overgame.locks.item.*;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "overgamelocks");

    public static final RegistryObject<Item> KEY = ITEMS.register("key",
            () -> new KeyItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> LOCK = ITEMS.register("lock",
            () -> new LockItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> KEY_BLANK = ITEMS.register("key_blank",
            () -> new Item(new Item.Properties().stacksTo(64)));

    public static final RegistryObject<Item> LOCK_BLANK = ITEMS.register("lock_blank",
            () -> new Item(new Item.Properties().stacksTo(64)));

    public static final RegistryObject<Item> LOCKPICK = ITEMS.register("lockpick",
            () -> new Item(new Item.Properties().stacksTo(1).durability(3)));

    public static final RegistryObject<Item> KEYRING = ITEMS.register("keyring",
            () -> new KeyringItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> KEYMAKER_TABLE = ITEMS.register("keymaker_table",
            () -> new BlockItem(ModBlocks.KEYMAKER_TABLE.get(), new Item.Properties().stacksTo(64)));

    public static final RegistryObject<Item> MASTER_KEY = ITEMS.register("master_key",
            MasterKeyItem::new);

    public static final RegistryObject<Item> STEEL_LOCK_PICK = ITEMS.register("steel_lock_pick",
            () -> new LockPickItem(0.7f, new Item.Properties().durability(50)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}