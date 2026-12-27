// Sable 2.0.7 changed its stepping algorithm. Re-expose the two injection
// sites used by Bits 'n' Tracks CE 3.1 and Simulated Coasters. No original mod
// class files are shipped. All collision and cogwheel physics stay upstream.
function initializeCoreMod() {
    var MethodNode = Java.type('org.objectweb.asm.tree.MethodNode');
    var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
    var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var InsnNode = Java.type('org.objectweb.asm.tree.InsnNode');
    var target = 'dev/ryanhcode/sable/sublevel/entity_collision/SubLevelEntityCollision';
    var state = 'net/minecraft/world/level/block/state/BlockState';
    var shape = '(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;';
    var signature = '(L' + state + ';' + shape.substring(1);

    function transform(c) {
        var shapes = 0, clamp = 0;
        for (var i = 0; i < c.methods.size(); i++) {
            var m = c.methods.get(i), name = String(m.name);
            if (name !== 'collide' && name !== 'sweep' && name !== 'shouldStopStepUp') continue;
            var code = m.instructions.toArray();
            for (var j = 0; j < code.length; j++) {
                var call = code[j];
                if (call.getType() !== 5) continue;
                if (name !== 'collide' && String(call.owner) === state &&
                        String(call.name) === 'getCollisionShape' && String(call.desc) === shape) {
                    m.instructions.set(call, new MethodInsnNode(184, target, 'hasCollision', signature, false));
                    shapes++;
                }
                // Restore Math.min as the cart pruning point. The operand is
                // already rounded to int before 1..10 clamping in 2.0.7.
                if (name === 'collide' && String(call.owner) === 'java/lang/Math' &&
                        String(call.name) === 'clamp' && String(call.desc) === '(JII)I' && j >= 4 &&
                        code[j-4].getOpcode() === 142 && code[j-3].getOpcode() === 133 &&
                        code[j-2].getOpcode() === 4 && code[j-1].getOpcode() === 16 && code[j-1].operand === 10) {
                    m.instructions.remove(code[j-3]);
                    m.instructions.insertBefore(code[j-1], new MethodInsnNode(184, 'java/lang/Math', 'max', '(II)I', false));
                    m.instructions.set(call, new MethodInsnNode(184, 'java/lang/Math', 'min', '(II)I', false));
                    clamp++;
                }
            }
        }
        if (shapes !== 2 || clamp !== 1) throw new Error('Unrecognized Sable collision hooks: ' + shapes + '/' + clamp);
        // Keep the new sweep and step-up checks in agreement at the old
        // cogwheel hook. The main collision path keeps its own native hook.
        var bridge = new MethodNode(10, 'hasCollision', signature, null, null);
        for (var arg = 0; arg < 3; arg++) bridge.instructions.add(new VarInsnNode(25, arg));
        bridge.instructions.add(new MethodInsnNode(182, state, 'getCollisionShape', shape, false));
        bridge.instructions.add(new InsnNode(176));
        bridge.maxStack = 3;
        bridge.maxLocals = 3;
        c.methods.add(bridge);
        return c;
    }
    return {friends_sable_steps: {target: {type: 'CLASS', name: target.replace(/\//g, '.')}, transformer: transform}};
}
