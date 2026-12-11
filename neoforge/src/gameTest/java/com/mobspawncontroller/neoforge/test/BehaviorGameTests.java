package com.mobspawncontroller.neoforge.test;

import com.mobspawncontroller.behavior.*;
import com.mobspawncontroller.neoforge.behavior.NeoBehaviors;
import com.mobspawncontroller.network.*;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.gametest.*;
import java.util.*;
import static com.mobspawncontroller.behavior.BehaviorRule.*;

@GameTestHolder("mobspawncontroller")
@PrefixGameTestTemplate(false)
public final class BehaviorGameTests {
    @GameTest(templateNamespace = "minecraft", template = "igloo/top")
    public static void configuredBehaviorRuleSync(GameTestHelper helper) {
        var mobId = ResourceLocation.fromNamespaceAndPath("minecraft", "zombie");
        int previous = BehaviorStore.get(mobId);
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(Unpooled.buffer(),helper.getLevel().registryAccess());
        try {
            BehaviorStore.set(mobId, ITEM_DROPS.bit());
            var configured = ClientboundSyncRulesPayload.current();
            ClientboundSyncRulesPayload.BEHAVIOR_CODEC.encode(buffer, configured);
            helper.assertTrue(ClientboundSyncRulesPayload.BEHAVIOR_CODEC.decode(buffer).behaviorMobs().contains(mobId),
                    "Forge rule sync includes configured behavior");
            helper.assertTrue(!buffer.isReadable(), "Forge behavior data was fully read");

            buffer.clear();
            ClientboundSyncRulesPayload.STREAM_CODEC.encode(buffer,configured);
            helper.assertTrue(ClientboundSyncRulesPayload.STREAM_CODEC.decode(buffer).behaviorMobs().isEmpty(),
                    "Fabric rule sync excludes Forge behavior");
            helper.assertTrue(!buffer.isReadable(), "Fabric packet has no Forge behavior data");

            BehaviorStore.set(mobId, 0);
            buffer.clear();
            ClientboundSyncRulesPayload.BEHAVIOR_CODEC.encode(buffer,ClientboundSyncRulesPayload.current());
            helper.assertTrue(!ClientboundSyncRulesPayload.BEHAVIOR_CODEC.decode(buffer).behaviorMobs().contains(mobId),
                    "clearing behavior removes the mob from the next rule sync");
        } finally {
            buffer.release();
            BehaviorStore.set(mobId, previous);
        }
        helper.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void speciesControls(GameTestHelper t) {
        var level=t.getLevel();var p=t.absolutePos(new BlockPos(1,18,1));
        var hen=EntityType.CHICKEN.create(level);hen.moveTo(p.getX()+0.5,p.getY(),p.getZ()+0.5);hen.eggTime=1;
        var area=new AABB(p).inflate(1);
        java.util.function.IntSupplier eggs=()->level.getEntitiesOfClass(ItemEntity.class,area,i->i.getItem().is(Items.EGG)).size();
        int before=eggs.getAsInt();
        with(hen,()->{hen.aiStep();t.assertTrue(eggs.getAsInt()==before && hen.eggTime==1 && !hen.isChickenJockey(),"no egg or timer change");},CHICKEN_EGGS);
        with(hen,()->{hen.aiStep();t.assertTrue(eggs.getAsInt()==before+1 && hen.eggTime>1,"normal laying restored");});
        var golem=EntityType.SNOW_GOLEM.create(level);var q=p.offset(4,0,0);
        golem.moveTo(q.getX()+0.5,q.getY(),q.getZ()+0.5);
        level.setBlockAndUpdate(q.below(),Blocks.STONE.defaultBlockState());level.setBlockAndUpdate(q,Blocks.AIR.defaultBlockState());
        with(golem,()->{golem.aiStep();t.assertTrue(level.getBlockState(q).isAir(),"no snow trail");},SNOW_GOLEM_TRAIL);
        with(golem,()->{golem.aiStep();t.assertTrue(level.getBlockState(q).is(Blocks.SNOW),"snow trail restored");});
        var villager=EntityType.VILLAGER.create(level);var plot=q.offset(4,0,0);
        villager.moveTo(plot.getX()+0.5,plot.getY(),plot.getZ()+0.5);
        villager.setVillagerData(villager.getVillagerData().setProfession(net.minecraft.world.entity.npc.VillagerProfession.FARMER));
        level.setBlockAndUpdate(plot.below(),Blocks.FARMLAND.defaultBlockState());level.setBlockAndUpdate(plot,((CropBlock)Blocks.WHEAT).getStateForAge(7));
        var work=new net.minecraft.world.entity.ai.behavior.HarvestFarmland() {
            boolean ready(){return checkExtraStartConditions(level,villager);}
            boolean continuing(){return canStillUse(level,villager,1);}
        };
        with(villager,()->{t.assertTrue(!work.ready() && !work.continuing(),"new and ongoing farm work blocked");},VILLAGER_FARMING);
        with(villager,()->{t.assertTrue(work.ready() && work.continuing(),"farmer sees mature crop");});
        // Observe the call inside Zombie#hurt, not just our rule store. Returning zero also prevents a
        // successful random roll from creating reinforcements elsewhere in the isolated test world.
        int[] rolls={0};
        var zombie=new Zombie(EntityType.ZOMBIE,level) {
            @Override public double getAttributeValue(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr) {
                if(attr.equals(net.minecraft.world.entity.ai.attributes.Attributes.SPAWN_REINFORCEMENTS_CHANCE)){rolls[0]++;return 0;}
                return super.getAttributeValue(attr);
            }
        };
        var originalDifficulty=level.getDifficulty();
        try {
            level.getServer().setDifficulty(net.minecraft.world.Difficulty.HARD,true);
            Runnable hit=()->{zombie.invulnerableTime=0;float hp=zombie.getHealth();
                t.assertTrue(zombie.hurt(level.damageSources().mobAttack(hen),2) && zombie.getHealth()<hp,"caller still damaged");};
            with(zombie,()->{hit.run();t.assertTrue(rolls[0]==0,"blocked aid skips roll");},ZOMBIE_REINFORCEMENTS);
            with(zombie,()->{hit.run();t.assertTrue(rolls[0]==1,"inherited aid evaluates its normal chance");});
        } finally {level.getServer().setDifficulty(originalDifficulty,true);}
        int special=mask(CHICKEN_EGGS,SNOW_GOLEM_TRAIL,VILLAGER_FARMING,ZOMBIE_REINFORCEMENTS);
        t.assertTrue((NeoBehaviors.supported(hen)&special)==CHICKEN_EGGS.bit() && (NeoBehaviors.supported(golem)&special)==SNOW_GOLEM_TRAIL.bit()
            && (NeoBehaviors.supported(villager)&special)==VILLAGER_FARMING.bit() && (NeoBehaviors.supported(zombie)&special)==ZOMBIE_REINFORCEMENTS.bit(),"only matching types advertise each control");
        t.succeed();
    }
    private static ResourceLocation id(Entity e){return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());}
    private static int mask(BehaviorRule... rules) {int mask=0;for(var r:rules) mask|=r.bit();return mask;}
    private static void with(Mob mob,Runnable run,BehaviorRule... rules) {
        var id=id(mob);int prev=BehaviorStore.get(id);
        try { BehaviorStore.set(id,mask(rules));run.run(); } finally {BehaviorStore.set(id,prev);}
    }
    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void damageWithoutChangingGlobalRule(GameTestHelper t) {
        ServerLevel l=t.getLevel(); BlockPos p=t.absolutePos(new BlockPos(1,12,1));var creeper=EntityType.CREEPER.create(l);
        var cow=EntityType.COW.create(l);cow.moveTo(p.getX()+1.5,p.getY(),p.getZ()+.5);l.addFreshEntity(cow);
        boolean gamerule=l.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        with(creeper,()->{
            l.setBlockAndUpdate(p,Blocks.GLASS.defaultBlockState());
            t.assertTrue(!l.destroyBlock(p,false,creeper) && l.getBlockState(p).is(Blocks.GLASS),"attributed direct break blocked");
            float hp=cow.getHealth();l.explode(creeper,p.getX()+.5,p.getY()+.5,p.getZ()+.5,3f,Level.ExplosionInteraction.MOB);
            t.assertTrue(l.getBlockState(p).is(Blocks.GLASS),"explosion block protection");
            t.assertTrue(cow.getHealth()<hp,"explosion entity damage preserved");
            t.assertTrue(EventHooks.canEntityGrief(l,creeper)==gamerule,"no blanket mobGriefing override");
            t.assertTrue(l.destroyBlock(p,false,null),"unattributed edits untouched");
        },TERRAIN_DAMAGE);t.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void farmlandMountAndLoot(GameTestHelper t) {
        var l=t.getLevel();var cow=EntityType.COW.create(l);var boat=EntityType.BOAT.create(l);
        BlockPos p=t.absolutePos(new BlockPos(2,12,2));var farm=Blocks.FARMLAND.defaultBlockState();
        l.setBlockAndUpdate(p,farm);
        with(cow,()->{
            Blocks.FARMLAND.fallOn(l,farm,p,cow,4);t.assertTrue(l.getBlockState(p).is(Blocks.FARMLAND),"farmland protected");
            t.assertTrue(!cow.startRiding(boat,true) && !cow.isPassenger(),"mount blocked");
            t.assertTrue(EventHooks.getExperienceDrop(cow,null,9)==9,"XP independent");
            var drops=new ArrayList<ItemEntity>(); drops.add(new ItemEntity(l,0,0,0,new ItemStack(Items.BEEF)));
            NeoForge.EVENT_BUS.post(new LivingDropsEvent(cow,l.damageSources().generic(),drops,false));t.assertTrue(drops.isEmpty(),"standard death drops cleared");
        },FARMLAND,MOUNTING,ITEM_DROPS);
        with(cow,()->{
            t.assertTrue(EventHooks.getExperienceDrop(cow,null,9)==0,"xp restricted");
            var drops=new ArrayList<ItemEntity>(); drops.add(new ItemEntity(l,0,0,0,new ItemStack(Items.BEEF)));
            NeoForge.EVENT_BUS.post(new LivingDropsEvent(cow,l.damageSources().generic(),drops,false));t.assertTrue(drops.size()==1,"drops independent");
            Blocks.FARMLAND.fallOn(l,farm,p,cow,4);t.assertTrue(l.getBlockState(p).is(Blocks.DIRT),"default trample restored");
            t.assertTrue(cow.startRiding(boat,true),"default mount restored");
        },XP_DROPS);
        with(cow,()->{cow.stopRiding();t.assertTrue(!cow.isPassenger(),"can dismount restricted vehicle");},MOUNTING);t.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void separateGoalsAndPickup(GameTestHelper t) {
        var l=t.getLevel();var z=EntityType.ZOMBIE.create(l);
        var player=t.makeMockPlayer(GameType.SURVIVAL);
        var goal=new NearestAttackableTargetGoal<Player>(z,Player.class,0,false,false,null) {
            @Override protected void findTarget(){this.target=player;}
        };
        BlockPos p=t.absolutePos(new BlockPos(1,15,1)); z.moveTo(p.getX(),p.getY(),p.getZ());z.setCanPickUpLoot(true);
        var item=new ItemEntity(l,z.getX(),z.getY(),z.getZ(),new ItemStack(Items.DIAMOND_SWORD));item.setNoPickUpDelay();l.addFreshEntity(item);
        with(z,()->{
            t.assertTrue(!goal.canUse(),"no proactive acquisition"); z.setTarget(player);t.assertTrue(z.getTarget()==player,"not a global target/retaliation ban");z.setTarget(null);
            z.aiStep();t.assertTrue(!item.isRemoved()&&z.canPickUpLoot(),"item left and underlying pickup flag unchanged");
            z.igniteForSeconds(8);t.assertTrue(z.isOnFire(),"other ignition unaffected"); z.clearFire();
        },ATTACK_PLAYERS,ITEM_PICKUP,SUN_BURN);
        with(z,()->{t.assertTrue(goal.canUse(),"default acquisition");z.aiStep();t.assertTrue(item.isRemoved() && z.getMainHandItem().is(Items.DIAMOND_SWORD),"default pickup restored");});
        t.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void portalsSunAndPermissions(GameTestHelper t) {
        var l=t.getLevel();var p=t.absolutePos(new BlockPos(0,24,0));int[] portalChecks={0};
        var cow=new Cow(EntityType.COW,l) {
            @Override public boolean canUsePortal(boolean allowPassengers){portalChecks[0]++;return false;}
        };
        Runnable portals=()->{
            Blocks.NETHER_PORTAL.defaultBlockState().entityInside(l,p,cow);
            Blocks.END_PORTAL.defaultBlockState().entityInside(l,p,cow);
        };
        with(cow,()->{portals.run();t.assertTrue(portalChecks[0]==0,"both vanilla portal interactions blocked");},PORTALS);
        with(cow,()->{portals.run();t.assertTrue(portalChecks[0]==2,"both portal paths restored");});
        var z=new Zombie(EntityType.ZOMBIE,l) {
            boolean sample(){return this.isSunBurnTick();}
            @Override public float getLightLevelDependentMagicValue(){return 1.0F;}
        };
        z.moveTo(p.getX(),l.getMaxBuildHeight()+4,p.getZ());long oldTime=l.getDayTime();
        try {
            l.setDayTime(1000);l.updateSkyBrightness();
            with(z,()->{z.getRandom().setSeed(194);for(int i=0;i<1000;i++)t.assertTrue(!z.sample(),"sun ignition blocked");},SUN_BURN);
            with(z,()->{z.getRandom().setSeed(194);boolean yes=false;for(int i=0;i<1000&&!yes;i++)yes=z.sample();
                t.assertTrue(yes,"sun ignition eligible normally");});
        } finally {l.setDayTime(oldTime);l.updateSkyBrightness();}
        var fake=new net.neoforged.neoforge.common.util.FakePlayer(l,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"behavior_non_op")) {
            @Override public boolean hasPermissions(int level){return false;}
        };
        with(cow,()->{NeoBehaviors.handle(new BehaviorRequest(id(cow),true,ITEM_DROPS.bit()),fake);
            t.assertTrue(BehaviorStore.get(id(cow))==0,"unauthorized packet ignored");
            t.assertTrue(!NeoBehaviors.validEdit(NeoBehaviors.supported(cow),SLIME_SPLIT.bit()),"invalid species payload");
            t.assertTrue(!NeoBehaviors.validEdit(NeoBehaviors.supported(cow),1<<30),"unknown bits rejected");});
        t.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void actualSpawnerOnly(GameTestHelper t) {
        var l=t.getLevel();var p=t.absolutePos(new BlockPos(1,16,1));var spawn=p.east(3);
        var fake=new net.neoforged.neoforge.common.util.FakePlayer(l,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"behavior_test"));
        fake.moveTo(p.getX()+0.5,p.getY()+1,p.getZ()+.5);l.addNewPlayer(fake);
        try {
            l.setBlockAndUpdate(p,Blocks.SPAWNER.defaultBlockState());
            l.setBlockAndUpdate(spawn.below(),Blocks.GRASS_BLOCK.defaultBlockState());
            var vanilla=((SpawnerBlockEntity)l.getBlockEntity(p)).getSpawner();var cow=EntityType.COW.create(l);
            CompoundTag root=new CompoundTag(),data=new CompoundTag(),entity=new CompoundTag();
            root.putShort("Delay",(short)0);root.putShort("SpawnCount",(short)1);root.putShort("MinSpawnDelay",(short)100);
            root.putShort("MaxSpawnDelay",(short)101);root.putShort("RequiredPlayerRange",(short)12);root.putShort("MaxNearbyEntities",(short)15);
            entity.putString("id","minecraft:cow");var pos=new ListTag();
            for(double n:new double[]{spawn.getX()+.5,spawn.getY(),spawn.getZ()+.5})pos.add(DoubleTag.valueOf(n));
            entity.put("Pos",pos);data.put("entity",entity);data.put("custom_spawn_rules",new CompoundTag());root.put("SpawnData",data);
            with(cow,()->{vanilla.load(l,p,root);vanilla.serverTick(l,p);
                var spawned=l.getEntitiesOfClass(Cow.class,new AABB(spawn).inflate(1.5));
                t.assertTrue(spawned.size()==1 && spawned.get(0).isNoAi(),"real BaseSpawner root receives NoAI after finalize");
                var other=EntityType.COW.create(l);other.moveTo(spawn.getX()+4,spawn.getY(),spawn.getZ());l.addFreshEntity(other);
                t.assertTrue(!other.isNoAi(),"normal new entity unaffected");
                var tag=spawned.get(0).saveWithoutId(new CompoundTag());t.assertTrue(tag.getBoolean("NoAI"),"spawner NoAI saved on that individual");
            },SPAWNER_NO_AI);
        } finally {l.removePlayerImmediately(fake,Entity.RemovalReason.DISCARDED);l.removeBlock(p,false);}
        t.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void endermanAndSlime(GameTestHelper t) throws Exception {
        var l=t.getLevel();var ender=EntityType.ENDERMAN.create(l);var slime=EntityType.SLIME.create(l);
        t.assertTrue((NeoBehaviors.supported(ender)&ENDERMAN_BLOCKS.bit())!=0 && (NeoBehaviors.supported(slime)&ENDERMAN_BLOCKS.bit())==0,"species visibility");
        t.assertTrue((NeoBehaviors.supported(EntityType.MAGMA_CUBE.create(l))&SLIME_SPLIT.bit())!=0,"magma cube own type");
        for(String name:List.of("EndermanTakeBlockGoal","EndermanLeaveBlockGoal")){
            var ctor=Class.forName("net.minecraft.world.entity.monster.EnderMan$"+name).getDeclaredConstructor(EnderMan.class);ctor.setAccessible(true);
            Goal goal=(Goal)ctor.newInstance(ender); ender.setCarriedBlock(name.contains("Leave")?Blocks.DIRT.defaultBlockState():null);
            with(ender,()->{ender.getRandom().setSeed(123);for(int i=0;i<15000;i++)t.assertTrue(!goal.canUse(),"carrying goal blocked");},ENDERMAN_BLOCKS);
            with(ender,()->{ender.getRandom().setSeed(123);boolean yes=false;for(int i=0;i<50000&&!yes;i++)yes=goal.canUse();t.assertTrue(yes,"carrying goal restored");});
        }
        BlockPos p=t.absolutePos(new BlockPos(2,12,2)); slime.moveTo(p.getX(),p.getY(),p.getZ());slime.setSize(4,true);
        var box=new AABB(p).inflate(3);
        with(slime,()->{
            l.addFreshEntity(slime);slime.setHealth(0);slime.remove(Entity.RemovalReason.KILLED);
            t.assertTrue(slime.isRemoved()&&slime.getSize()==4,"dead root removed without resizing");
            t.assertTrue(l.getEntitiesOfClass(Slime.class,box,s->s.getSize()==2).isEmpty(),"no children from banned split");
            var unrelated=EntityType.SLIME.create(l);unrelated.setSize(2,true);unrelated.moveTo(p.getX(),p.getY(),p.getZ());
            t.assertTrue(l.addFreshEntity(unrelated),"non-split slime spawns remain allowed");unrelated.discard();
        },SLIME_SPLIT);
        var normal=EntityType.SLIME.create(l);normal.moveTo(p.getX(),p.getY(),p.getZ());normal.setSize(4,true);
        with(normal,()->{l.addFreshEntity(normal);normal.setHealth(0);normal.remove(Entity.RemovalReason.KILLED);
            t.assertTrue(l.getEntitiesOfClass(Slime.class,box,s->s.getSize()==2).size()>=2,"default death split remains");});
        t.succeed();
    }
}
