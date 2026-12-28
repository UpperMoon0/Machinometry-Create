package com.nstut.machinometry.create;

import com.nstut.machinometry.create.core.NetworkTransformer;
import java.io.InputStream;
import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import static org.junit.Assert.*;

public final class NetworkTransformerTest {
    private static final String TARGET = "com.melonstudios.createapi.network.NetworkContext";

    @Test public void observesPinnedWalkOnceAndLeavesUnknownLayoutsUntouched() throws Exception {
        ClassNode original = new ClassNode();
        try (InputStream input = getClass().getResourceAsStream("/" + TARGET.replace('.', '/') + ".class")) {
            assertNotNull(input);
            new ClassReader(input).accept(original, 0);
        }
        NetworkTransformer transformer = new NetworkTransformer();
        ClassWriter writer = new ClassWriter(0);
        original.accept(writer);
        byte[] bytes = writer.toByteArray();
        assertSame(bytes, transformer.transform("Other", "Other", bytes));
        byte[] patched = transformer.transform(TARGET, TARGET, bytes);
        assertNotSame(bytes, patched);
        assertSame(patched, transformer.transform(TARGET, TARGET, patched));
        ClassNode result = new ClassNode();
        new ClassReader(patched).accept(result, 0);
        int hooks = 0;
        for (org.objectweb.asm.tree.MethodNode method : result.methods) {
            for (org.objectweb.asm.tree.AbstractInsnNode op : method.instructions.toArray()) {
                if (op instanceof MethodInsnNode && "observe".equals(((MethodInsnNode) op).name)) {
                    assertEquals("phase3", method.name);
                    assertEquals("networkFunc", ((MethodInsnNode) op.getNext()).name);
                    hooks++;
                }
            }
        }
        assertEquals(1, hooks);
        original.fields.removeIf(f -> "map".equals(f.name));
        ClassWriter unknown = new ClassWriter(0);
        original.accept(unknown);
        byte[] changed = unknown.toByteArray();
        assertSame(changed, transformer.transform(TARGET, TARGET, changed));
    }
}
