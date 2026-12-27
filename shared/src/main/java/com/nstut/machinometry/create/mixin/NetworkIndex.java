package com.nstut.machinometry.create.mixin;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.TorquePropagator;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.Map;

/** Avoid getOrCreateNetworkFor, which registers missing networks. */
@Mixin(value = TorquePropagator.class, remap = false)
public interface NetworkIndex {
    @Accessor("networks")
    static Map<LevelAccessor, Map<Long, KineticNetwork>> machinometry$networks() {
        throw new AssertionError();
    }
}
