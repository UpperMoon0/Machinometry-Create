package com.nstut.machinometry.create;

import com.simibubi.create.api.registry.CreateRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Gauge.ID)
public final class MachinometryCreate {
    static final String VOLUME = "mB";
    static final int UNITS = 1;

    public MachinometryCreate(IEventBus bus) {
        var blocks = DeferredRegister.createBlocks(Gauge.ID);
        var items = DeferredRegister.createItems(Gauge.ID);
        for (Gauge gauge : Gauge.values()) {
            var block = blocks.register(gauge.path, gauge::block);
            items.registerSimpleBlockItem(gauge.path, block);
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
