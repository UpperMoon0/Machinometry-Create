package com.nstut.machinometry.create.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

public final class NetworkTransformer implements IClassTransformer {
    private static final String CONTEXT = "com/melonstudios/createapi/network/NetworkContext";
    private static final String CLASS_NAME = CONTEXT.replace('/', '.');
    private static final String MEMBER = "com/melonstudios/createapi/kinetic/IKineticTileEntity";
    private static final String HOOK = "com/nstut/machinometry/create/Activity";

    @Override public byte[] transform(String name, String mapped, byte[] bytes) {
        if (bytes == null || !CLASS_NAME.equals(mapped)) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.fields.stream().noneMatch(f -> f.name.equals("map") && f.desc.equals("Ljava/util/Map;")))
            return bytes;
        MethodNode target = null;
        MethodInsnNode call = null;
        for (MethodNode method : node.methods) {
            if (!method.name.equals("phase3") || !method.desc.equals("()V")) continue;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode op = (MethodInsnNode) insn;
                if (HOOK.equals(op.owner)) return bytes;
                if (op.getOpcode() == Opcodes.INVOKEINTERFACE && MEMBER.equals(op.owner)
                        && "networkFunc".equals(op.name) && ("(L" + CONTEXT + ";)V").equals(op.desc)) {
                    if (call != null) return bytes;
                    target = method;
                    call = op;
                }
            }
        }
        if (call == null) return bytes;
        // The original receiver and argument remain on the stack. Read the completed
        // membership map without walking it or altering Create's phase ordering.
        InsnList read = new InsnList();
        read.add(new InsnNode(Opcodes.DUP2));
        read.add(new FieldInsnNode(Opcodes.GETFIELD, CONTEXT, "map", "Ljava/util/Map;"));
        read.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "observe", "(Ljava/lang/Object;Ljava/util/Map;)V", false));
        target.instructions.insertBefore(call, read);
        ClassWriter out = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(out);
        return out.toByteArray();
    }
}
