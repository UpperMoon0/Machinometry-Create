package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import java.util.List;

@Mixin(value = ProbeBlockEntity.class, remap = false)
abstract class Goggles implements IHaveGoggleInformation {
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        ProbeBlockEntity probe = (ProbeBlockEntity) (Object) this;
        tooltip.add(probe.getBlockState().getBlock().getName());
        tooltip.add(probe.display());
        String key = probe.getBlockState().getBlock().getDescriptionId();
        if (key.startsWith("block.machinometry_create."))
            tooltip.add(Component.translatable(key + ".scope"));
        return true;
    }
}
