package com.nstut.machinometry.create.mixin;

import com.simibubi.create.content.contraptions.KineticNetwork;
import com.simibubi.create.content.contraptions.TorquePropagator;
import net.minecraft.world.IWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.Map;

/** Avoid getOrCreateNetworkFor, which registers missing networks. */
@Mixin(value = TorquePropagator.class, remap = false)
public interface NetworkIndex {
    @Accessor("networks")
    static Map<IWorld, Map<Long, KineticNetwork>> machinometry$networks() {
        throw new AssertionError();
    }
}
