package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.content.contraptions.goggles.IHaveGoggleInformation;
import net.minecraft.util.text.ITextComponent;
import org.spongepowered.asm.mixin.Mixin;
import java.util.List;

@Mixin(value = ProbeBlockEntity.class, remap = false)
abstract class Goggles implements IHaveGoggleInformation {
    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        ProbeBlockEntity probe = (ProbeBlockEntity) (Object) this;
        tooltip.add(probe.getBlockState().getBlock().getName());
        tooltip.add(probe.display());
        return true;
    }
}
