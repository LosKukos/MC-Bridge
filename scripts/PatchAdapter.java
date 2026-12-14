import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
import org.objectweb.asm.*;

/**
 * The Adapter library shaded into Connector is older than the Mixin shipped by NeoForge 26.3: its IMixinContext lacks
 * isCompileTime(), so the mixin audit crashes and reports every mixin as broken. This adds the method, nested jars included.
 */
public class PatchAdapter {
    static final String TARGET = "org/sinytra/adapter/util/MixinBridge$ClassMixinContext.class";
    static int patched;

    public static void main(String[] args) throws IOException {
        Path jar = Path.of(args[0]);
        Files.write(jar, rewrite(Files.readAllBytes(jar)));
        if (patched == 0) throw new IllegalStateException("Not found: " + TARGET);
        System.out.println("Classes patched: " + patched);
    }

    static byte[] rewrite(byte[] jar) throws IOException {
        var out = new ByteArrayOutputStream();
        try (var in = new ZipInputStream(new ByteArrayInputStream(jar)); var zip = new ZipOutputStream(out)) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                byte[] data = in.readAllBytes();
                if (e.getName().endsWith(".jar")) data = rewrite(data);
                else if (e.getName().equals(TARGET)) data = addMethod(data);
                var copy = new ZipEntry(e.getName());
                copy.setTime(e.getTime());
                if (e.getMethod() == ZipEntry.STORED) {
                    var crc = new CRC32();
                    crc.update(data);
                    copy.setMethod(ZipEntry.STORED);
                    copy.setSize(data.length);
                    copy.setCrc(crc.getValue());
                }
                zip.putNextEntry(copy);
                zip.write(data);
            }
        }
        return out.toByteArray();
    }

    static byte[] addMethod(byte[] clazz) {
        var writer = new ClassWriter(0);
        new ClassReader(clazz).accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visitEnd() {
                var mv = super.visitMethod(Opcodes.ACC_PUBLIC, "isCompileTime", "()Z", null, null);
                mv.visitCode();
                mv.visitInsn(Opcodes.ICONST_0);
                mv.visitInsn(Opcodes.IRETURN);
                mv.visitMaxs(1, 1);
                mv.visitEnd();
                patched++;
                super.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }
}
