package com.nstut.machinometry.create.mixin;

import com.simibubi.create.content.contraptions.fluids.FluidNetwork;
import com.simibubi.create.content.contraptions.fluids.PipeConnection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.Optional;

/** Only the inbound endpoint owns a network. Intermediate pipes have none. */
@Mixin(value = PipeConnection.class, remap = false)
public interface PipeSource {
    @Accessor("network") Optional<FluidNetwork> machinometry$sourceNetwork();
}
