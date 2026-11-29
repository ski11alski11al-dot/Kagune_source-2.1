package dev.kagune;

import dev.kagune.common.CoffeeItem;
import dev.kagune.common.CrystalEntity;
import dev.kagune.common.ParasiteItem;
import dev.kagune.net.Net;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(KaguneMod.MODID)
public class KaguneMod {
    public static final String MODID = "kagune";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<Item> PARASITE = ITEMS.register("parasite", ParasiteItem::new);
    public static final RegistryObject<Item> COFFEE = ITEMS.register("coffee", CoffeeItem::new);
    public static final RegistryObject<EntityType<CrystalEntity>> CRYSTAL = ENTITIES.register("crystal",
            () -> EntityType.Builder.<CrystalEntity>of(CrystalEntity::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(8).updateInterval(1).noSave().build("crystal"));
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.kagune"))
            .icon(() -> new ItemStack(PARASITE.get()))
            .displayItems((p, out) -> { out.accept(PARASITE.get()); out.accept(COFFEE.get()); })
            .build());

    public KaguneMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        bus.addListener(this::common);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, dev.kagune.client.ClientConfig.SPEC);
    }

    private void common(FMLCommonSetupEvent e) { e.enqueueWork(Net::init); }
}
