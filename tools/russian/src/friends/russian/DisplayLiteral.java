package friends.russian;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.spongepowered.asm.mixin.injection.InjectionPoint;
import org.spongepowered.asm.mixin.injection.struct.InjectionPointData;

import java.util.Collection;

/**
 * Restrict ScreenLabelsMixin to immediate literal strings. A component built from a saved design
 * name, player name, edit box or other variable must never be treated as a UI label.
 * No game or mod types may load here; this runs while the target is being transformed.
 */
public final class DisplayLiteral extends InjectionPoint {
    public DisplayLiteral(InjectionPointData data) {
        super(data);
    }

    @Override
    public boolean find(String descriptor, InsnList instructions, Collection<AbstractInsnNode> out) {
        boolean found = false;
        AbstractInsnNode previous = null;
        for (AbstractInsnNode node : instructions) {
            if (node.getOpcode() < 0) continue;
            if (previous instanceof LdcInsnNode constant && constant.cst instanceof String
                    && node instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESTATIC
                    && call.owner.equals("net/minecraft/network/chat/Component") && call.name.equals("literal")
                    && call.desc.equals("(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;")) {
                out.add(call);
                found = true;
            }
            previous = node;
        }
        return found;
    }
}
