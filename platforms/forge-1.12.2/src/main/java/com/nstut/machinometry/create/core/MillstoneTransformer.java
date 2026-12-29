package com.nstut.machinometry.create.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

public final class MillstoneTransformer implements IClassTransformer {
    private static final String MILL = "com/melonstudios/createlegacy/tileentity/TileEntityMillstone";
    private static final String CLASS_NAME = MILL.replace('/', '.');
    private static final String EVENTS = "com/nstut/machinometry/create/MillstoneEvents";

    @Override public byte[] transform(String name, String mapped, byte[] bytes) {
        if (bytes == null || !CLASS_NAME.equals(mapped)) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.interfaces.contains(EVENTS + "$Instrumented")) return bytes;
        for (MethodNode method : node.methods) {
            if (!method.name.equals("tick") || !method.desc.equals("()V")) continue;
            // In FLd6AfVl, the unique clean() follows input consumption and
            // progress reset. Unloading or extracting the input never calls it.
            MethodInsnNode committed = null;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction.getOpcode() != Opcodes.INVOKEVIRTUAL) continue;
                MethodInsnNode call = (MethodInsnNode) instruction;
                if (!MILL.equals(call.owner) || !"clean".equals(call.name) || !"()V".equals(call.desc)) continue;
                if (committed != null) return bytes;
                committed = call;
            }
            if (committed == null) return bytes;
            node.interfaces.add(EVENTS + "$Instrumented");
            InsnList hook = new InsnList();
            hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
            hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, EVENTS, "completed", "(Ljava/lang/Object;)V", false));
            method.instructions.insert(committed, hook);
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            return writer.toByteArray();
        }
        return bytes;
    }
}
