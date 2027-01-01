package com.nstut.machinometry.create;

import com.simibubi.create.api.registry.CreateRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

@Mod(Gauge.ID)
public final class MachinometryCreate {
    static final String VOLUME = "mB";
    static final int UNITS = 1;

    public MachinometryCreate() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        var blocks = DeferredRegister.create(ForgeRegistries.BLOCKS, Gauge.ID);
        var items = DeferredRegister.create(ForgeRegistries.ITEMS, Gauge.ID);
        for (Gauge gauge : Gauge.values()) {
            var block = blocks.register(gauge.path, gauge::block);
            items.register(gauge.path, () -> new BlockItem(block.get(), new Item.Properties()));
        }
        var sources = DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, Gauge.ID);
        sources.register(InstrumentDisplaySource.ID, InstrumentDisplaySource::create);
        sources.register(bus);
        blocks.register(bus);
        items.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS)
                items.getEntries().forEach(item -> {
                    if (!((com.nstut.machinometry.api.ProbeBlock) ((net.minecraft.world.item.BlockItem) item.get()).getBlock()).instrument().id().equals("machinometry_create:fluid_tank_gauge")) event.accept(item.get());
                });
        });
        if (FMLEnvironment.dist == Dist.CLIENT)
            bus.addListener((FMLClientSetupEvent event) -> Scenes.register());
    }
}
