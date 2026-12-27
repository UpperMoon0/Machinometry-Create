package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.create.Observations;
import com.simibubi.create.content.contraptions.components.press.MechanicalPressTileEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MechanicalPressTileEntity.class, remap = false)
abstract class Press {
    // The only write to finished in tick is inside the completed server cycle branch.
    @Inject(method = {"tick", "func_73660_a"}, at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lcom/simibubi/create/content/contraptions/components/press/MechanicalPressTileEntity;finished:Z",
            shift = At.Shift.AFTER), require = 1, allow = 1)
    private void machinometry$cycle(CallbackInfo ci) {
        Observations.event((MechanicalPressTileEntity) (Object) this);
    }
}
