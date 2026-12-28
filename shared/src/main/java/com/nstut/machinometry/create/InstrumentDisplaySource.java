package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ComputerReadings;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Create 6 Display Links read the same server sample as the instrument itself. */
final class InstrumentDisplaySource extends SingleLineDisplaySource {
    static final String ID = "instrument_reading";

    static InstrumentDisplaySource create() {
        var source = new InstrumentDisplaySource();
        // The probe type is shared by all add-ons. Resolve lazily to avoid
        // requiring a particular block-entity registration order on Fabric.
        BY_BLOCK_ENTITY.addProvider(type -> {
            var key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
            if (key == null || !key.getNamespace().equals("machinometry")) return null;
            return switch (key.getPath()) {
                case "flow_meter", "gauge", "probe" -> source;
                default -> null;
            };
        });
        return source;
    }

    @Override
    protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        if (!context.level().hasChunkAt(context.getSourcePos())) return Component.literal("--");
        var entity = context.getSourceBlockEntity();
        if (entity == null || entity.isRemoved()) return Component.literal("--");
        String label = context.sourceConfig().getString("Label");
        int columns = stats.maxColumns() - (label.isEmpty() ? 0 : label.length() + 1);
        return Component.literal(InstrumentDisplayText.fit(ComputerReadings.read(entity), columns));
    }

    @Override
    protected boolean allowsLabeling(DisplayLinkContext context) {
        return true;
    }

    @Override
    public int getPassiveRefreshTicks() {
        return 20;
    }
}
