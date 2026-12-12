// Only NeoForge's documented/allowlisted ASM tree operations are used.
function initializeCoreMod() {
    var Type=Java.type('org.objectweb.asm.Type');
    var Handle=Java.type('org.objectweb.asm.Handle');
    var List=Java.type('java.util.List');
    var VarInsnNode=Java.type('org.objectweb.asm.tree.VarInsnNode');
    var MethodInsnNode=Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var InsnNode=Java.type('org.objectweb.asm.tree.InsnNode');
    var InsnList=Java.type('org.objectweb.asm.tree.InsnList');
    var LabelNode=Java.type('org.objectweb.asm.tree.LabelNode');
    var JumpInsnNode=Java.type('org.objectweb.asm.tree.JumpInsnNode');
    var FrameNode=Java.type('org.objectweb.asm.tree.FrameNode');
    var mappings=MAPPINGS;
    var keys=Object.keys(mappings).sort(function(a,b){return b.length-a.length;});
    function remap(s) {
        if(s===null || s===undefined)return s;
        var result=String(s);
        for(var i=0;i<keys.length;i++)result=result.split(keys[i]).join(mappings[keys[i]]);
        return result;
    }
    function value(v) {
        if(v===null || v===undefined)return v;
        if(v instanceof Type)return Type.getType(remap(v.getDescriptor()));
        if(v instanceof Handle)return new Handle(v.getTag(),remap(v.getOwner()),v.getName(),remap(v.getDesc()),v.isInterface());
        if(v instanceof List) { for(var i=0;i<v.size();i++)v.set(i,value(v.get(i)));return v; }
        if(typeof v==='string')return remap(v);
        // Annotation enum values and bootstrap argument arrays.
        if(typeof v.length==='number') {for(var i=0;i<v.length;i++)v[i]=value(v[i]);return v;}
        return v;
    }
    function annotations(list) {
        if(list===null || list===undefined)return;
        for(var i=0;i<list.size();i++) {
            var a=list.get(i);a.desc=remap(a.desc);
            if(a.values!==null)for(var j=1;j<a.values.size();j+=2) {
                var v=a.values.get(j);
                if(v!==null && v!==undefined && v.desc!==undefined && v.values!==undefined)annotations(javaList(v));
                else a.values.set(j,value(v));
            }
        }
    }
    function javaList(v){var a=new (Java.type('java.util.ArrayList'))();a.add(v);return a;}
    function allAnnotations(n) {
        annotations(n.visibleAnnotations);annotations(n.invisibleAnnotations);
        annotations(n.visibleTypeAnnotations);annotations(n.invisibleTypeAnnotations);
    }
    function strings(list) {if(list!==null && list!==undefined)for(var i=0;i<list.size();i++){var v=list.get(i);if(typeof v==='string')list.set(i,remap(v));}}
    function transform(c) {
        c.superName=remap(c.superName);c.signature=remap(c.signature);c.outerClass=remap(c.outerClass);c.outerMethodDesc=remap(c.outerMethodDesc);
        strings(c.interfaces);strings(c.nestMembers);strings(c.permittedSubclasses);allAnnotations(c);
        if(c.innerClasses!==null)for(var i=0;i<c.innerClasses.size();i++) {
            var inner=c.innerClasses.get(i),old=String(inner.name);inner.name=remap(inner.name);inner.outerName=remap(inner.outerName);
            if(String(inner.name)!==old && String(inner.name).indexOf('$')>=0) {
                var split=String(inner.name).lastIndexOf('$');inner.outerName=String(inner.name).substring(0,split);inner.innerName=String(inner.name).substring(split+1);
            }
        }
        if(c.recordComponents!==null)for(var i=0;i<c.recordComponents.size();i++) {
            var r=c.recordComponents.get(i);r.descriptor=remap(r.descriptor);r.signature=remap(r.signature);allAnnotations(r);
        }
        for(var i=0;i<c.fields.size();i++) {
            var f=c.fields.get(i);f.desc=remap(f.desc);f.signature=remap(f.signature);f.value=value(f.value);allAnnotations(f);
        }
        for(var i=0;i<c.methods.size();i++) {
            var m=c.methods.get(i);m.desc=remap(m.desc);m.signature=remap(m.signature);strings(m.exceptions);allAnnotations(m);
            var pity=String(c.name)==='net/sweenus/simplyswords/loot/PityLootManager';
            if(pity && String(m.name)==='rollContainerLoot') {
                // Preserve native shared selection and awakening, without a hidden
                // guaranteed roll or accumulated misses bypassing the stated budget.
                var noPity=new InsnList();noPity.add(new InsnNode(3));noPity.add(new VarInsnNode(54,3));
                m.instructions.insert(noPity);m.maxStack+=1;
            }
            if(String(c.name)==='net/sweenus/simplytooltips/SimplyTooltips' && String(m.name)==='init' && String(m.desc)==='()V') {
                // Simply More declares this dependency on BOTH sides. Keep its
                // common ID available, but never construct UI providers on a server.
                var proceed=new LabelNode(),guard=new InsnList();
                guard.add(new MethodInsnNode(184,'dev/createfriends/adventure/Legacy','physicalClient','()Z',false));
                guard.add(new JumpInsnNode(154,proceed));guard.add(new InsnNode(177));guard.add(proceed);guard.add(new FrameNode(3,0,null,0,null));
                m.instructions.insert(guard);m.maxStack+=1;
            }
            if(m.visibleParameterAnnotations!==null)for(var p=0;p<m.visibleParameterAnnotations.length;p++)annotations(m.visibleParameterAnnotations[p]);
            if(m.invisibleParameterAnnotations!==null)for(var p=0;p<m.invisibleParameterAnnotations.length;p++)annotations(m.invisibleParameterAnnotations[p]);
            if(m.localVariables!==null)for(var j=0;j<m.localVariables.size();j++) {
                var local=m.localVariables.get(j);local.desc=remap(local.desc);local.signature=remap(local.signature);
            }
            annotations(m.visibleLocalVariableAnnotations);annotations(m.invisibleLocalVariableAnnotations);
            if(m.tryCatchBlocks!==null)for(var j=0;j<m.tryCatchBlocks.size();j++){var t=m.tryCatchBlocks.get(j);t.type=remap(t.type);allAnnotations(t);}
            var brew=String(c.name)==='dev/obscuria/elixirum/common/alchemy/brewing/BrewingProcessor' && String(m.name)==='brew' && (m.access&8)!==0;
            var ingredient=String(c.name)==='dev/obscuria/elixirum/server/ServerIngredients' && String(m.name)==='shouldBeIngredient';
            var instructions=m.instructions.toArray(),changed=0;
            for(var j=0;j<instructions.length;j++) {
                var ins=instructions[j],kind=ins.getType();allAnnotations(ins);
                if(kind===3 || kind===4 || kind===5) {ins.desc=remap(ins.desc);if(kind!==3)ins.owner=remap(ins.owner);}
                if(kind===5 && String(c.name)==='net/sweenus/simplyswords/api/SimplySwordsAPI' && String(ins.owner)==='net/sweenus/simplyswords/SimplySwordsExpectPlatform' && String(ins.name)==='applySpellCooldownReduction' && String(ins.desc)==='(ILnet/minecraft/world/entity/LivingEntity;)I') {
                    ins.owner='dev/createfriends/adventure/LootPolicy';ins.name='weaponCooldown';
                }
                if(kind===5 && String(c.name).indexOf('com/klikli_dev/occultism/common/entity/job/')===0 && String(m.name)==='changeWeather' && String(ins.owner)==='net/minecraft/server/level/ServerLevel' && String(ins.name)==='setWeatherParameters' && String(ins.desc)==='(IIZZ)V') {
                    ins.setOpcode(184);ins.owner='dev/createfriends/adventure/WeatherRitual';ins.name='apply';ins.desc='(Lnet/minecraft/server/level/ServerLevel;IIZZ)V';ins.itf=false;
                }
                if(kind===6){ins.desc=remap(ins.desc);ins.bsm=value(ins.bsm);for(var k=0;k<ins.bsmArgs.length;k++)ins.bsmArgs[k]=value(ins.bsmArgs[k]);}
                if(kind===9)ins.cst=value(ins.cst);
                if(kind===13)ins.desc=remap(ins.desc);
                if(kind===14){strings(ins.local);strings(ins.stack);}
                if(brew && ins.getOpcode()===176) {
                    m.instructions.insertBefore(ins,new VarInsnNode(25,1));
                    m.instructions.insertBefore(ins,new MethodInsnNode(184,'dev/createfriends/adventure/AlchemyPolicy','brew','(Ldev/obscuria/elixirum/common/alchemy/elixir/ElixirContents;Ldev/obscuria/elixirum/common/alchemy/elixir/ElixirRecipe;)Ldev/obscuria/elixirum/common/alchemy/elixir/ElixirContents;',false));changed++;
                }
                if(ingredient && ins.getOpcode()===172) {
                    m.instructions.insertBefore(ins,new VarInsnNode(25,1));
                    m.instructions.insertBefore(ins,new MethodInsnNode(184,'dev/createfriends/adventure/AlchemyPolicy','ingredient','(ZLnet/minecraft/world/item/Item;)Z',false));changed++;
                }
                if(pity && String(m.name)==='isEligibleChestTable' && ins.getOpcode()===172) {
                    m.instructions.insertBefore(ins,new VarInsnNode(25,0));
                    m.instructions.insertBefore(ins,new MethodInsnNode(184,'dev/createfriends/adventure/LootPolicy','eligible','(ZLnet/minecraft/resources/ResourceLocation;)Z',false));m.maxStack+=1;
                }
                if(pity && String(m.name)==='getConfiguredUniqueChance' && ins.getOpcode()===174) {
                    m.instructions.insertBefore(ins,new InsnNode(87));m.instructions.insertBefore(ins,new VarInsnNode(25,0));
                    m.instructions.insertBefore(ins,new MethodInsnNode(184,'dev/createfriends/adventure/LootPolicy','uniqueChance','(Lnet/minecraft/resources/ResourceLocation;)F',false));
                }
            }
            if(brew || ingredient) {
                if(changed===0)throw new Error('Unrecognized pinned Elixirum method '+c.name+'.'+m.name);
                m.maxStack+=2;
            }
        }
        return c;
    }
    var output={},names=NAMES;
    names.forEach(function(name,i){output['friends_elixirum_'+i]={target:{type:'CLASS',name:name},transformer:transform};});
    return output;
}
