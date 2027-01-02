package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import java.util.List;

@Mixin(value = {ProbeBlockEntity.class, com.nstut.machinometry.api.StorageGauge.class}, remap = false)
abstract class Goggles implements IHaveGoggleInformation {
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        if ((Object) this instanceof com.nstut.machinometry.api.StorageGauge storage) {
            tooltip.add(storage.getBlockState().getBlock().getName());
            tooltip.add(storage.legend().isEmpty() ? Component.translatable("machinometry.unavailable")
                    : Component.literal(storage.legend()));
            return true;
        }
        ProbeBlockEntity probe = (ProbeBlockEntity) (Object) this;
        tooltip.add(probe.activeProbe().getName());
        tooltip.add(probe.display());
        String key = probe.activeProbe().getDescriptionId();
        if (key.startsWith("block.machinometry_create."))
            tooltip.add(Component.translatable(key + ".scope"));
        return true;
    }
}
