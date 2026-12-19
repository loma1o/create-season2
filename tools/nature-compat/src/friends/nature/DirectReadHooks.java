package friends.nature;

import org.objectweb.asm.tree.*;
import java.util.ArrayList;
import java.util.List;
import static org.objectweb.asm.Opcodes.*;

/**
 * GNKinetics 1.0m adds a cancellable RETURN callback to both owner getters.
 * Fold only that exact, sole callback into a direct call with the original result.
 * An extra injection, a different handler or a different API leaves the getter alone.
 * This plugin never loads game classes or edits the external jar.
 */
final class DirectReadHooks {
    private static final String CIR = "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable";
    private static final String GEARS = "dev/lopyluna/gnkinetics/content/utils/GearsRemapper";
    private static final String STACK = "net/minecraft/world/item/ItemStack";
    private static final String STATE = "net/minecraft/world/level/block/state/BlockBehaviour$BlockStateBase";
    private static final String ITEM = "net/minecraft/world/item/Item";
    private static final String BLOCK = "net/minecraft/world/level/block/Block";

    private static List<AbstractInsnNode> code(MethodNode method) {
        var list = new ArrayList<AbstractInsnNode>();
        for (var op : method.instructions) if (op.getOpcode() >= 0) list.add(op);
        return list;
    }

    private static boolean shape(List<AbstractInsnNode> code, int... opcodes) {
        if (code.size() != opcodes.length) return false;
        for (int i = 0; i < opcodes.length; i++) if (code.get(i).getOpcode() != opcodes[i]) return false;
        return true;
    }

    private static boolean call(AbstractInsnNode op, String owner, String name, String desc) {
        return op instanceof MethodInsnNode m && owner.equals(m.owner) && name.equals(m.name) && desc.equals(m.desc);
    }

    private static boolean jumpTo(AbstractInsnNode branch, AbstractInsnNode target) {
        AbstractInsnNode first = ((JumpInsnNode)branch).label;
        while (first != null && first.getOpcode() < 0) first = first.getNext();
        return first == target;
    }

    private static boolean locals(List<AbstractInsnNode> ops, int... expected) {
        int i = 0;
        for (var op : ops) if (op instanceof VarInsnNode local) {
            if (i == expected.length || local.var != expected[i++]) return false;
        }
        return i == expected.length;
    }

    private static boolean handler(MethodNode method, boolean item, String type) {
        if (!method.tryCatchBlocks.isEmpty()) return false;
        var body = code(method);
        if (item) {
            if (body.size() != 19 || !shape(body.subList(0, 4), ALOAD, INVOKEVIRTUAL, IFEQ, RETURN)
                    || !locals(body.subList(0, 4), 0) || !call(body.get(1), STACK, "isEmpty", "()Z")
                    || !jumpTo(body.get(2), body.get(4))) return false;
            body = body.subList(4, body.size());
        }
        return shape(body, ALOAD, INVOKEVIRTUAL, CHECKCAST, ASTORE, ALOAD, INVOKESTATIC, ASTORE,
                    ALOAD, ALOAD, INVOKEVIRTUAL, IFNE, ALOAD, ALOAD, INVOKEVIRTUAL, RETURN)
                && locals(body, 1, 2, 2, 3, 3, 2, 1, 3)
                && call(body.get(1), CIR, "getReturnValue", "()Ljava/lang/Object;")
                && ((TypeInsnNode)body.get(2)).desc.equals(type)
                && call(body.get(5), GEARS, item ? "remapItem" : "remapBlock", "(L" + type + ";)L" + type + ";")
                && call(body.get(9), "java/lang/Object", "equals", "(Ljava/lang/Object;)Z")
                && jumpTo(body.get(10), body.get(14))
                && call(body.get(13), CIR, "setReturnValue", "(Ljava/lang/Object;)V");
    }

    static boolean fold(ClassNode target, boolean item) {
        if (!target.name.equals(item ? STACK : STATE)) return false;
        String type = item ? ITEM : BLOCK;
        String getterName = item ? "getItem" : "getBlock";
        String directName = item ? "friends$directItem" : "friends$directBlock";
        String directDesc = "(L" + type + ";" + (item ? "L" + STACK + ";" : "") + ")L" + type + ";";
        MethodNode getter = null, direct = null;
        for (var m : target.methods) {
            if (m.name.equals(getterName) && m.desc.equals("()L" + type + ";")) getter = m;
            if (m.name.equals(directName) && m.desc.equals(directDesc) && (m.access & ACC_STATIC) != 0) direct = m;
        }
        if (getter == null || direct == null || !getter.tryCatchBlocks.isEmpty()) return false;
        var all = code(getter);
        int start = item ? 7 : 3;
        if (all.size() != start + 20) return false;
        var head = all.subList(0, start);
        if (item) {
            if (!shape(head, ALOAD, INVOKEVIRTUAL, IFEQ, GETSTATIC, GOTO, ALOAD, GETFIELD)
                    || !jumpTo(head.get(2), head.get(5)) || !jumpTo(head.get(4), all.get(start))) return false;
        } else if (!shape(head, ALOAD, GETFIELD, CHECKCAST)) return false;
        var ops = all.subList(start, all.size());
        if (!shape(ops, DUP, ASTORE, NEW, DUP, LDC, ICONST_1, ALOAD, INVOKESPECIAL, ASTORE,
                    ALOAD, ALOAD, INVOKESPECIAL, ALOAD, INVOKEVIRTUAL, IFEQ, ALOAD, INVOKEVIRTUAL,
                    CHECKCAST, ARETURN, ARETURN)
                || !locals(ops, 1, 1, 1, 0, 1, 1, 1)
                || !((TypeInsnNode)ops.get(2)).desc.equals(CIR)
                || !call(ops.get(7), CIR, "<init>", "(Ljava/lang/String;ZLjava/lang/Object;)V")
                || !call(ops.get(13), CIR, "isCancelled", "()Z")
                || !jumpTo(ops.get(14), ops.get(19))
                || !call(ops.get(16), CIR, "getReturnValue", "()Ljava/lang/Object;")
                || !((TypeInsnNode)ops.get(17)).desc.equals(type)) return false;
        var cb = (MethodInsnNode)ops.get(11);
        if (!cb.owner.equals(target.name) || !cb.desc.equals("(L" + CIR + ";)V")
                || !cb.name.endsWith(item ? "$remapGetItem" : "$remapBlock")) return false;
        boolean verified = false;
        for (var m : target.methods) if (m.name.equals(cb.name) && m.desc.equals(cb.desc)) verified = handler(m, item, type);
        if (!verified) return false;

        // Preserve the original value producer, including ItemStack's EMPTY branch.
        var insns = getter.instructions;
        if (item) insns.insertBefore(ops.get(0), new VarInsnNode(ALOAD, 0));
        insns.insertBefore(ops.get(0), new MethodInsnNode(INVOKESTATIC, target.name, direct.name, directDesc, false));
        AbstractInsnNode next;
        for (var op = ops.get(0); op != ops.get(19); op = next) {
            next = op.getNext();
            if (!(op instanceof LabelNode || op instanceof LineNumberNode)) insns.remove(op);
        }
        return true;
    }

    private DirectReadHooks() {}
}
