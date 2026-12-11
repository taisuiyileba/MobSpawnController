package com.mobspawncontroller.forge.test;

import com.mobspawncontroller.forge.scale.ForgeMobScale;
import com.mobspawncontroller.forge.scale.ScaleRefresh;
import com.mobspawncontroller.attribute.MobAttributeDiscovery;
import com.mobspawncontroller.command.MobSpawnManager;
import com.mobspawncontroller.platform.SpawnScaleBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import java.util.Map;

@GameTestHolder("mobspawncontroller")
@PrefixGameTestTemplate(false)
public final class ScaleGameTests {
    // Use a structure shipped with 1.20.1. No user world or production test assets are needed.
    private static void near(GameTestHelper t, double actual, double expected, String part) {
        t.assertTrue(Math.abs(actual - expected) < 0.0001, part + ": " + actual + " != " + expected);
    }
    private static void scale(LivingEntity e, double value) {
        e.getAttribute(ForgeMobScale.SCALE.get()).setBaseValue(value);
        ((ScaleRefresh)e).mobspawncontroller$refreshScale();
    }

    @GameTest(templateNamespace="minecraft", template="igloo/top")
    public static void geometryAndSave(GameTestHelper t) {
        var cow=EntityType.COW.create(t.getLevel());
        var attr=cow.getAttribute(ForgeMobScale.SCALE.get());
        t.assertTrue(attr!=null && attr.getAttribute().isClientSyncable(), "scale missing/not synchronized");
        near(t, attr.getValue(), 1, "default");
        float w=cow.getBbWidth(), h=cow.getBbHeight(), eyes=cow.getEyeHeight();
        scale(cow,2); near(t,cow.getBbWidth(),2*w,"adult width"); near(t,cow.getBbHeight(),2*h,"adult height");
        near(t,cow.getDimensions(Pose.STANDING).height,2*h,"public pose dimensions");
        near(t,cow.getBoundingBox().getYsize(),2*h,"collision"); near(t,cow.getEyeHeight(),2*eyes,"eye height");
        near(t,cow.getEyeHeight(Pose.STANDING),2*eyes,"pose eye height");
        var mod=new AttributeModifier("test modifier",0.5,AttributeModifier.Operation.ADDITION);
        attr.addTransientModifier(mod); cow.tick(); near(t,cow.getBbHeight(),2.5*h,"runtime modifier");
        attr.removeModifier(mod); cow.tick();
        var tag=cow.saveWithoutId(new CompoundTag());
        var restored=EntityType.COW.create(t.getLevel()); restored.load(tag);
        near(t,restored.getBbHeight(),2*h,"save/reload geometry");
        scale(cow,1); cow.setBaby(true); cow.refreshDimensions(); float baby=cow.getBbHeight();
        scale(cow,2); near(t,cow.getBbHeight(),2*baby,"child composed once");
        cow.setPose(Pose.SLEEPING); cow.refreshDimensions(); float sleeping=cow.getBbHeight();
        scale(cow,4); near(t,cow.getBbHeight(),sleeping,"sleeping dimensions exempt");
        t.succeed();
    }
    @GameTest(templateNamespace="minecraft", template="igloo/top")
    public static void commandSyncAndRiding(GameTestHelper t) {
        var level=t.getLevel();
        var cow=EntityType.COW.create(level);
        float baseHeight=cow.getBbHeight();
        var server=level.getServer();
        var source=server.createCommandSourceStack().withEntity(cow).withPermission(4).withSuppressedOutput();
        int result=server.getCommands().performPrefixedCommand(source, "attribute @s mobspawncontroller:generic.scale base set 2.5");
        t.assertTrue(result!=0, "vanilla attribute command failed"); cow.tick();
        near(t,cow.getBbHeight(),2.5*baseHeight,"command updates physical shape");
        var packet=new net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket(cow.getId(),
                java.util.List.of(cow.getAttribute(ForgeMobScale.SCALE.get())));
        var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            packet.write(buf);
            var roundTrip=new net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket(buf);
            var value=roundTrip.getValues().iterator().next();
            t.assertTrue(value.getAttribute()==ForgeMobScale.SCALE.get(), "wire attribute id");
            near(t,value.getBase(),2.5,"wire value");
        } finally {buf.release();}
        var mount=EntityType.CHICKEN.create(level); mount.moveTo(8,90,8);
        var rider=EntityType.ZOMBIE.create(level); rider.setBaby(false);
        t.assertTrue(rider.startRiding(mount,true),"mount chicken"); mount.positionRider(rider);
        double dx=rider.getX()-mount.getX(), dz=rider.getZ()-mount.getZ(), dy=rider.getY()-mount.getY();
        scale(mount,2); scale(rider,2); mount.positionRider(rider);
        near(t,rider.getX()-mount.getX(),2*dx,"jockey x attachment");
        near(t,rider.getZ()-mount.getZ(),2*dz,"jockey z attachment");
        near(t,rider.getY()-mount.getY(),2*dy,"jockey seat and passenger height");
        t.succeed();
    }

    @GameTest(templateNamespace="minecraft", template="igloo/top")
    public static void speciesAndPlacement(GameTestHelper t) {
        var level=t.getLevel(); var sh=EntityType.SHULKER.create(level);
        scale(sh,16); near(t, ForgeMobScale.of(sh),3,"shulker clamp"); near(t,sh.getBoundingBox().getXsize(),3,"closed shulker box");
        var dragon=EntityType.ENDER_DRAGON.create(level); scale(dragon,4); near(t,ForgeMobScale.of(dragon),1,"dragon exempt");
        var slime=EntityType.SLIME.create(level); slime.setSize(4,true); float slimeWidth=slime.getBbWidth();
        scale(slime,2); near(t,slime.getBbWidth(),2*slimeWidth,"intrinsic slime size");
        near(t,slime.getDimensions(Pose.STANDING).width,2*slimeWidth,"slime pose API");
        var phantom=EntityType.PHANTOM.create(level); phantom.setPhantomSize(8); phantom.refreshDimensions();
        float pw=phantom.getBbWidth(); scale(phantom,2); near(t,phantom.getBbWidth(),2*pw,"phantom intrinsic additive size before attribute");
        var pig=EntityType.PIG.create(level); var id=BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
        boolean listed=MobAttributeDiscovery.discover(level,id).stream().anyMatch(control->control.id().equals(ForgeMobScale.SCALE.getId()));
        t.assertTrue(listed,"not visible to attribute editor");
        var before=Map.copyOf(MobSpawnManager.getAttributeOverrides(id)); float w=pig.getBbWidth();
        try {
            MobSpawnManager.setAttributeOverrides(id,Map.of(ForgeMobScale.SCALE.getId(),0.5));
            t.assertTrue(SpawnScaleBridge.prepare(pig),"scale absent before placement check");
            near(t,pig.getBoundingBox().getXsize(),w*0.5,"spawn collision before finalize");
        } finally {MobSpawnManager.setAttributeOverrides(id,before);}
        var animal=EntityType.COW.create(level); scale(animal,0.01);
        near(t,ForgeMobScale.of(animal),0.0625,"minimum"); scale(animal,64);
        near(t,ForgeMobScale.of(animal),16,"maximum"); scale(animal,1); near(t,ForgeMobScale.of(animal),1,"reset");
        t.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "igloo/top")
    public static void shulkerAttachmentMatchesCollisionBox(GameTestHelper t) throws ReflectiveOperationException {
        var level = t.getLevel();
        var pos = t.absolutePos(new BlockPos(1, 9, 1));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos.west(), Blocks.STONE.defaultBlockState());
        var shulker = EntityType.SHULKER.create(level);
        shulker.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);

        var canStayAt = Shulker.class.getDeclaredMethod("canStayAt", BlockPos.class, Direction.class);
        canStayAt.setAccessible(true);
        t.assertTrue((boolean) canStayAt.invoke(shulker, pos, Direction.DOWN), "normal shulker fits next to the wall");

        scale(shulker, 2);
        t.assertTrue(!level.noCollision(shulker, shulker.getBoundingBox().deflate(1.0E-6)),
                "scaled shulker overlaps the west wall");
        t.assertTrue(!(boolean) canStayAt.invoke(shulker, pos, Direction.DOWN),
                "attachment must reject the same wall");
        level.removeBlock(pos.west(), false);
        t.assertTrue((boolean) canStayAt.invoke(shulker, pos, Direction.DOWN),
                "scaled shulker can attach with enough room to open");
        t.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "igloo/top")
    public static void shulkerOpeningPushesAroundItsCenter(GameTestHelper t) {
        var level = t.getLevel();
        var pos = t.absolutePos(new BlockPos(1, 9, 1));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        var shulker = EntityType.SHULKER.create(level);
        shulker.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        shulker.setNoAi(true);
        scale(shulker, 2);
        var data = shulker.saveWithoutId(new CompoundTag());
        data.putByte("Peek", (byte) 100);
        shulker.load(data);

        double lidY = shulker.getBoundingBox().maxY;
        var inside = EntityType.ARMOR_STAND.create(level);
        inside.setPos(pos.getX() - 0.25, lidY, shulker.getZ());
        var outside = EntityType.ARMOR_STAND.create(level);
        outside.setPos(pos.getX() + 1.8, lidY, shulker.getZ());
        try {
            t.assertTrue(level.addFreshEntity(inside) && level.addFreshEntity(outside), "placed push targets");
            shulker.tick();
            t.assertTrue(inside.getY() > lidY, "opening pushes the entity inside the west edge");
            near(t, outside.getY(), lidY, "opening leaves the entity outside the east edge");
        } finally {
            inside.discard();
            outside.discard();
        }
        t.succeed();
    }
}
