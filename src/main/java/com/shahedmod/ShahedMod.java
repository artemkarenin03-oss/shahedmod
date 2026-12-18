package com.shahedmod;

import com.shahedmod.items.LauncherItem;
import com.shahedmod.items.PvpWeapon;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ShahedMod.MODID)
public class ShahedMod {
    public static final String MODID = "shahedmod";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);

    // ---------- Мобы ----------
    public static final RegistryObject<EntityType<ShahedEntity>> SHAHED = ENTITIES.register("shahed",
            () -> EntityType.Builder.<ShahedEntity>of(ShahedEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.5F).clientTrackingRange(8).build("shahed"));

    public static final RegistryObject<EntityType<SportikEntity>> SPORTIK = ENTITIES.register("sportik",
            () -> EntityType.Builder.<SportikEntity>of(SportikEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("sportik"));

    // ---------- Предметы ----------
    public static final RegistryObject<Item> SHAHED_SCRAP = ITEMS.register("shahed_scrap",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> LAUNCHER = ITEMS.register("shahed_launcher",
            () -> new LauncherItem(new Item.Properties().durability(8)));

    /** Тапок: тошнота + лёгкий откид. */
    public static final RegistryObject<Item> SLIPPER = ITEMS.register("slipper",
            () -> new PvpWeapon(Tiers.WOOD, 2, -1.6F, (t, a) -> {
                t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120));
                PvpWeapon.knock(t, a, 0.8);
            }));

    /** Бита: огромный откид, но медленная. */
    public static final RegistryObject<Item> BAT = ITEMS.register("bat",
            () -> new PvpWeapon(Tiers.WOOD, 4, -3.2F, (t, a) -> PvpWeapon.knock(t, a, 2.2)));

    /** Арматура: тяжёлый удар, замедление и слабость. */
    public static final RegistryObject<Item> REBAR = ITEMS.register("rebar",
            () -> new PvpWeapon(Tiers.IRON, 4, -3.0F, (t, a) -> {
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            }));

    /** Шокер: почти нет урона, зато оглушает и подсвечивает цель. */
    public static final RegistryObject<Item> STUN_GUN = ITEMS.register("stun_gun",
            () -> new PvpWeapon(Tiers.WOOD, 0, -1.0F, (t, a) -> {
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
                t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 0));
                t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
            }));

    public static final RegistryObject<Item> SHAHED_SPAWN_EGG = ITEMS.register("shahed_spawn_egg",
            () -> new ForgeSpawnEggItem(SHAHED, 0xD8D8D0, 0x8B0000, new Item.Properties()));
    public static final RegistryObject<Item> SPORTIK_SPAWN_EGG = ITEMS.register("sportik_spawn_egg",
            () -> new ForgeSpawnEggItem(SPORTIK, 0x1E3A8A, 0xFFFFFF, new Item.Properties()));

    public ShahedMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(this::registerAttributes);
        bus.addListener(this::fillTabs);
        MinecraftForge.EVENT_BUS.register(new GameEvents());
        MinecraftForge.EVENT_BUS.register(new CreditSystem());
    }

    private void registerAttributes(EntityAttributeCreationEvent e) {
        e.put(SHAHED.get(), ShahedEntity.createShahedAttributes().build());
        e.put(SPORTIK.get(), SportikEntity.createSportikAttributes().build());
    }

    private void fillTabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.COMBAT) {
            e.accept(SLIPPER);
            e.accept(BAT);
            e.accept(REBAR);
            e.accept(STUN_GUN);
            e.accept(LAUNCHER);
        } else if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            e.accept(SHAHED_SCRAP);
        } else if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            e.accept(SHAHED_SPAWN_EGG);
            e.accept(SPORTIK_SPAWN_EGG);
        }
    }
}
