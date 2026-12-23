import java.io.*; import java.lang.classfile.*; import java.lang.reflect.AccessFlag; import java.util.jar.*; import java.util.zip.*; import java.nio.file.*;
public class Widen { public static void main(String[] a) throws Exception {
  try (var jar = new JarFile(a[0])) { for (int i = 1; i < a.length; i++) {
    byte[] b = jar.getInputStream(jar.getEntry(a[i] + ".class")).readAllBytes();
    var cf = ClassFile.of();
    byte[] n = cf.transformClass(cf.parse(b), (cb, el) -> {
      if (el instanceof MethodModel m) cb.transformMethod(m, (mb, me) -> { if (me instanceof java.lang.classfile.AccessFlags f) mb.withFlags((f.flagsMask() & ~6) | 1); else mb.with(me); });
      else if (el instanceof java.lang.classfile.AccessFlags f) cb.withFlags((f.flagsMask() & ~6) | 1);
      else if (el instanceof java.lang.classfile.attribute.InnerClassesAttribute ic) cb.with(java.lang.classfile.attribute.InnerClassesAttribute.of(ic.classes().stream().map(x -> java.lang.classfile.attribute.InnerClassInfo.of(x.innerClass(), x.outerClass(), x.innerName().map(u -> (java.lang.classfile.constantpool.Utf8Entry) u), (x.flagsMask() & ~6) | 1)).toList()));
      else cb.with(el); });
    var out = Path.of("wide", a[i] + ".class"); Files.createDirectories(out.getParent()); Files.write(out, n);
  }}
}}
