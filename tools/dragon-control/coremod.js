function initializeCoreMod() {
    var InsnList=Java.type('org.objectweb.asm.tree.InsnList');
    var VarInsnNode=Java.type('org.objectweb.asm.tree.VarInsnNode');
    var MethodInsnNode=Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var policy='friends/dragons/TerrainPolicy';
    var world='net/magister/liberanimalium/config/WorldRules';
    var projectile='net/magister/liberanimalium/attack/entity/AttackProjectileEntity';
    var ownerConstructor='(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/resources/ResourceLocation;FI)V';
    var impact='(L'+projectile+';Lnet/minecraft/world/phys/HitResult;Lnet/magister/liberanimalium/attack/data/ImpactConfig;)Z';
    var ability='(Lnet/magister/liberanimalium/chassis/FaunaBase;)V';
    function transform(c) {
        var name=String(c.name),hits=0;
        for(var i=0;i<c.methods.size();i++) {
            var m=c.methods.get(i),n=String(m.name),desc=String(m.desc),code=m.instructions.toArray();
            for(var j=0;j<code.length;j++) {
                var ins=code[j];
                if(name===projectile && n==='<init>' && desc===ownerConstructor && ins.getOpcode()===177) {
                    var stamp=new InsnList();stamp.add(new VarInsnNode(25,0));
                    stamp.add(new MethodInsnNode(184,policy,'stamp','(L'+projectile+';)V',false));
                    m.instructions.insertBefore(ins,stamp);m.maxStack+=1;hits++;
                }
                var selected=(name==='net/magister/liberanimalium/attack/impact/builtin/ExplosionEffect' || name==='net/magister/liberanimalium/attack/impact/builtin/SlideEffect') && n==='apply' && desc===impact;
                selected=selected || (name==='net/magister/bookofdragons/entity/ability/SelfImmolationAbility' && n==='onTick' && desc===ability);
                if(selected && ins.getType()===5 && String(ins.owner)===world && String(ins.desc)==='(Lnet/minecraft/world/level/Level;)Z' && (String(ins.name)==='maySetFire'||String(ins.name)==='mayBreakBlocks')) {
                    var load=new InsnList();load.add(new VarInsnNode(25,1));m.instructions.insertBefore(ins,load);
                    ins.owner=policy;ins.name=String(ins.name)==='maySetFire'?'fire':'breaks';
                    ins.desc='(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;)Z';
                    m.maxStack+=1;hits++;
                }
            }
        }
        var expected=name.indexOf('/ExplosionEffect')>=0?2:1;
        if(hits!==expected)throw new Error('Unrecognized pinned dragon control target '+name+': '+hits+' expected '+expected);
        return c;
    }
    var names=[
        'net.magister.liberanimalium.attack.entity.AttackProjectileEntity',
        'net.magister.liberanimalium.attack.impact.builtin.ExplosionEffect',
        'net.magister.liberanimalium.attack.impact.builtin.SlideEffect',
        'net.magister.bookofdragons.entity.ability.SelfImmolationAbility'
    ];
    var result={};for(var i=0;i<names.length;i++)result['dragon_control_'+i]={target:{type:'CLASS',name:names[i]},transformer:transform};
    return result;
}
