package com.nstut.machinometry.create;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

@Mod(Gauge.ID)
public final class MachinometryCreate {
    public MachinometryCreate() {
        DeferredRegister<Block> blocks = DeferredRegister.create(ForgeRegistries.BLOCKS, Gauge.ID);
        DeferredRegister<Item> items = DeferredRegister.create(ForgeRegistries.ITEMS, Gauge.ID);
        for (Gauge gauge : Gauge.values()) {
            RegistryObject<Block> block = blocks.register(gauge.path, gauge::block);
            items.register(gauge.path, () -> new BlockItem(block.get(), gauge != Gauge.FLUID_TANK_GAUGE ? new Item.Properties().tab(ItemGroup.TAB_REDSTONE) : new Item.Properties()));
        }
        blocks.register(FMLJavaModLoadingContext.get().getModEventBus());
        items.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
