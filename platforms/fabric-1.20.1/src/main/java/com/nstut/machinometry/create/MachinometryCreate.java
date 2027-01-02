package com.nstut.machinometry.create;

import com.simibubi.create.api.registry.CreateBuiltInRegistries;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public final class MachinometryCreate implements ModInitializer {
    static final String VOLUME = "droplets";
    static final int UNITS = 81;

    @Override
    public void onInitialize() {
        Registry.register(CreateBuiltInRegistries.DISPLAY_SOURCE,
                new ResourceLocation(Gauge.ID, InstrumentDisplaySource.ID), InstrumentDisplaySource.create());
        for (Gauge gauge : Gauge.values()) {
            var id = new ResourceLocation(Gauge.ID, gauge.path);
            var block = Registry.register(BuiltInRegistries.BLOCK, id, gauge.block());
            var item = Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, new Item.Properties()));
            if (!((com.nstut.machinometry.api.ProbeBlock) block).instrument().id().equals("machinometry_create:fluid_tank_gauge")) ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.REDSTONE_BLOCKS)
                    .register(entries -> entries.accept(item));
        }
    }
}
