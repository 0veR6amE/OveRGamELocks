package overgame.locks.init;


import overgame.locks.OvergameLocks;
import overgame.locks.enchantment.ComplexityEnchantment;
import overgame.locks.enchantment.ShockingEnchantment;
import overgame.locks.enchantment.SturdyEnchantment;
import overgame.locks.item.LockItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEnchantments
{
    public static final EnchantmentCategory LOCK_TYPE = EnchantmentCategory.create("LOCK", item -> item instanceof LockItem); // FIXME check if is in tag instead?

    public static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, OvergameLocks.MODID);
    public static final RegistryObject<Enchantment>
            SHOCKING = add("shocking", new ShockingEnchantment()),
            STURDY = add("sturdy", new SturdyEnchantment()),
            COMPLEXITY = add("complexity", new ComplexityEnchantment());

    private ModEnchantments() {}

    public static void register()
    {
        ENCHANTMENTS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static RegistryObject<Enchantment> add(String name, Enchantment ench)
    {
        return ENCHANTMENTS.register(name, () -> ench);
    }
}
