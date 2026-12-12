function initializeCoreMod() {
    var InsnList=Java.type('org.objectweb.asm.tree.InsnList');
    var InsnNode=Java.type('org.objectweb.asm.tree.InsnNode');
    var VarInsnNode=Java.type('org.objectweb.asm.tree.VarInsnNode');
    var MethodInsnNode=Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var LabelNode=Java.type('org.objectweb.asm.tree.LabelNode');
    var JumpInsnNode=Java.type('org.objectweb.asm.tree.JumpInsnNode');
    var FrameNode=Java.type('org.objectweb.asm.tree.FrameNode');
    var policy='friends/enchant/EnchantmentPolicy',world='friends/enchant/WorldPolicy';
    function load(list,slot){list.add(new VarInsnNode(25,slot));}
    function call(list,owner,name,desc){list.add(new MethodInsnNode(184,owner,name,desc,false));}
    function guard(m,build,exit) {
        var list=new InsnList(),proceed=new LabelNode();build(list);
        list.add(new JumpInsnNode(154,proceed));exit(list);
        list.add(proceed);list.add(new FrameNode(3,0,null,0,null));m.instructions.insert(list);m.maxStack+=8;
    }
    function natural(m,exit) {guard(m,function(l){load(l,0);load(l,1);call(l,world,'natural','(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Z');},exit);}
    function no(l){l.add(new InsnNode(3));l.add(new InsnNode(172));}
    function nothing(l){l.add(new InsnNode(177));}
    function transform(c) {
        var name=String(c.name),hits=0;
        for(var i=0;i<c.methods.size();i++) {
            var m=c.methods.get(i),n=String(m.name),code=m.instructions.toArray();
            if(name.indexOf('/EnchantedBookPrintingBehaviour')>=0 && n==='create') {
                guard(m,function(l){load(l,2);call(l,policy,'printable','(Lnet/minecraft/world/item/ItemStack;)Z');},function(l){call(l,policy,'deniedPrint','()Ljava/util/Optional;');l.add(new InsnNode(176));});hits++;
            }
            if(name.indexOf('/BlazeForgerInventory')>=0 && n==='applyResult') {
                guard(m,function(l){load(l,0);call(l,policy,'forgeAllowed','(Lplus/dragons/createenchantmentindustry/common/processing/forger/BlazeForgerInventory;)Z');},nothing);hits++;
            }
            if(name.indexOf('/EnchLibraryTile')>=0 && n==='depositBook') {
                var pre=new InsnList();load(pre,0);load(pre,1);call(pre,policy,'deposit','(Ldev/shadowsoffire/apothic_enchanting/library/EnchLibraryTile;Lnet/minecraft/world/item/ItemStack;)V');m.instructions.insert(pre);m.maxStack+=2;hits++;
            }
            if(name.indexOf('/FibreGrowth')>=0 && n==='isReachable') {natural(m,no);hits++;}
            if(name.indexOf('/TaintSprouting')>=0 && (n==='plant'||n==='trySprout')){natural(m,no);hits++;}
            if(name.indexOf('/TaintBiomeManager')>=0 && n==='taintColumn') {
                guard(m,function(l){call(l,world,'allowBiomeExpansion','()Z');},no);hits++;
            }
            if(name.indexOf('/TaintBiomeManager')>=0 && n==='replaceColumn') {
                guard(m,function(l){load(l,2);call(l,world,'biomeRewrite','(Lnet/minecraft/resources/ResourceKey;)Z');},no);hits++;
            }
            if(name.indexOf('/TaintEcology')>=0 && (n==='touchActiveSeed'||n==='addPressure')) {
                natural(m,n==='touchActiveSeed'?nothing:function(l){l.add(new InsnNode(11));l.add(new InsnNode(174));});hits++;
            }
            for(var j=0;j<code.length;j++) {
                var ins=code[j],op=ins.getOpcode(),list=new InsnList();
                if(name.indexOf('/CEIEnchantmentHelper')>=0 && n==='getAvailableEnchantmentResults' && op===176) {
                    call(list,policy,'automatic','(Ljava/util/List;)Ljava/util/List;');hits++;
                }
                if(name.indexOf('/ClassicEnchanterBehaviour')>=0 && n==='filterAvailableEnchantment' && op===176) {
                    load(list,1);call(list,policy,'template','(Ljava/util/List;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;');hits++;
                }
                if(name.indexOf('/BlazeForgerInventory')>=0 && n==='getExperienceCost' && op===172) {
                    load(list,0);call(list,policy,'forgeCost','(ILplus/dragons/createenchantmentindustry/common/processing/forger/BlazeForgerInventory;)I');hits++;
                }
                if(name.indexOf('/BlazeForgerInventory')>=0 && n==='getResult' && op===176) {
                    load(list,0);call(list,policy,'forgePreview','(Lnet/minecraft/world/item/ItemStack;Lplus/dragons/createenchantmentindustry/common/processing/forger/BlazeForgerInventory;)Lnet/minecraft/world/item/ItemStack;');hits++;
                }
                if(name==='net/minecraft/world/inventory/AnvilMenu' && n==='createResult' && op===177) {
                    load(list,0);call(list,policy,'anvil','(Lnet/minecraft/world/inventory/AnvilMenu;)V');hits++;
                }
                if(name.indexOf('/EnchLibraryTile')>=0) {
                    if(n==='canExtract' && op===172) {
                        load(list,0);load(list,1);list.add(new VarInsnNode(21,2));list.add(new VarInsnNode(21,3));
                        call(list,policy,'canExtract','(ZLdev/shadowsoffire/apothic_enchanting/library/EnchLibraryTile;Lnet/minecraft/core/Holder;II)Z');hits++;
                    }
                    if(n==='extractEnchant' && ins.getType()===5 && String(ins.name)==='canExtract' && String(ins.desc)==='(Lnet/minecraft/core/Holder;II)Z') {
                        ins.setOpcode(184);ins.owner=policy;ins.name='authorizeExtraction';ins.desc='(Ldev/shadowsoffire/apothic_enchanting/library/EnchLibraryTile;Lnet/minecraft/core/Holder;II)Z';ins.itf=false;hits++;
                    }
                    if((n==='saveEnchData'||n==='loadEnchData') && op===177) {
                        load(list,0);load(list,1);call(list,policy,n==='saveEnchData'?'save':'load','(Ldev/shadowsoffire/apothic_enchanting/library/EnchLibraryTile;Lnet/minecraft/nbt/CompoundTag;)V');hits++;
                    }
                }
                if(list.size()>0){m.instructions.insertBefore(ins,list);m.maxStack+=8;}
            }
        }
        if(hits===0)throw new Error('Unrecognized pinned rule target '+name);
        return c;
    }
    var names=[
        'plus.dragons.createenchantmentindustry.common.fluids.printer.behaviour.EnchantedBookPrintingBehaviour',
        'plus.dragons.createenchantmentindustry.common.processing.enchanter.CEIEnchantmentHelper',
        'plus.dragons.createenchantmentindustry.common.processing.classic_enchanter.ClassicEnchanterBehaviour',
        'plus.dragons.createenchantmentindustry.common.processing.forger.BlazeForgerInventory',
        'dev.shadowsoffire.apothic_enchanting.library.EnchLibraryTile',
        'net.minecraft.world.inventory.AnvilMenu',
        'com.leclowndu93150.thaumaturge.content.taint.spread.FibreGrowth',
        'com.leclowndu93150.thaumaturge.content.taint.spread.TaintSprouting',
        'com.leclowndu93150.thaumaturge.content.taint.ecology.TaintBiomeManager',
        'com.leclowndu93150.thaumaturge.content.taint.ecology.TaintEcology'
    ];
    var result={};names.forEach(function(n,i){result['friends_enchant_'+i]={target:{type:'CLASS',name:n},transformer:transform};});return result;
}
