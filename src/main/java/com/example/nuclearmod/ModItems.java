package com.example.nuclearmod;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MODID);
    public static final RegistryObject<Item> NUKE_BOMB = ITEMS.register("nuke_bomb",
            () -> new BlockItem(ModBlocks.NUKE_BOMB.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> RADIOACTIVE_SOIL = ITEMS.register("radioactive_soil",
            () -> new BlockItem(ModBlocks.RADIOACTIVE_SOIL.get(), new Item.Properties()));
    public static final RegistryObject<Item> GEIGER_COUNTER = ITEMS.register("geiger_counter",
            () -> new GeigerCounterItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ANTI_RAD_PILLS = ITEMS.register("anti_rad_pills", AntiRadItem::new);
}
