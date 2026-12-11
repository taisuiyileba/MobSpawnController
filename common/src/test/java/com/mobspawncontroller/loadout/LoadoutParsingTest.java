package com.mobspawncontroller.loadout;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadoutParsingTest {

    private static HolderLookup.Provider registries;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registries = VanillaRegistries.createLookup();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(registries)
                .forEach(DataComponentInitializers.PendingComponents::apply);
    }

    @Test
    void parsesGiveSyntaxWithComponents() throws CommandSyntaxException {
        ItemStack stack = LoadoutParsing.parseItem("minecraft:iron_sword[damage=5]", registries);

        assertTrue(stack.is(Items.IRON_SWORD));
        assertEquals(1, stack.getCount());
        assertEquals(5, stack.getDamageValue());
    }

    @Test
    void parsesSavedItemCompoundAndIgnoresItsCount() throws CommandSyntaxException {
        ItemStack stack = LoadoutParsing.parseItem(
                "{id:\"minecraft:shield\",count:3,components:{\"minecraft:damage\":7}}", registries);

        assertTrue(stack.is(Items.SHIELD));
        assertEquals(1, stack.getCount());
        assertEquals(7, stack.getDamageValue());
    }

    @Test
    void upgradesLegacyCustomModelDataInGiveSyntax() throws CommandSyntaxException {
        ItemStack stack = LoadoutParsing.parseItem(
                "minecraft:iron_sword[custom_name='custom_model_data=99', minecraft:custom_model_data = -12, damage=5]",
                registries);

        assertEquals("custom_model_data=99", stack.getCustomName().getString());
        assertEquals(List.of(-12.0F), stack.get(DataComponents.CUSTOM_MODEL_DATA).floats());
        assertEquals(5, stack.getDamageValue());
        assertThrows(CommandSyntaxException.class,
                () -> LoadoutParsing.parseItem("minecraft:iron_sword[custom_model_data=12] extra", registries));
        assertThrows(CommandSyntaxException.class,
                () -> LoadoutParsing.parseItem("minecraft:iron_sword[custom_model_data=1.5f]", registries));
    }

    @Test
    void upgradesLegacyCustomModelDataInSavedItemAndKeepsCurrentFormat() throws CommandSyntaxException {
        ItemStack legacy = LoadoutParsing.parseItem(
                "{id:'minecraft:iron_sword',count:1,components:{'minecraft:custom_model_data':12}}", registries);
        ItemStack current = LoadoutParsing.parseItem(
                "{id:'minecraft:iron_sword',count:1,components:{'minecraft:custom_model_data':12,"
                        + "custom_model_data:{floats:[34.0f],strings:['new']}}}", registries);

        assertEquals(List.of(12.0F), legacy.get(DataComponents.CUSTOM_MODEL_DATA).floats());
        assertEquals(List.of(34.0F), current.get(DataComponents.CUSTOM_MODEL_DATA).floats());
        assertEquals(List.of("new"), current.get(DataComponents.CUSTOM_MODEL_DATA).strings());
    }

    @Test
    void rejectsUnknownAirAndTrailingInput() {
        assertThrows(CommandSyntaxException.class, () -> LoadoutParsing.parseItem("minecraft:nope", registries));
        assertThrows(CommandSyntaxException.class, () -> LoadoutParsing.parseItem("minecraft:air", registries));
        assertThrows(CommandSyntaxException.class,
                () -> LoadoutParsing.parseItem("minecraft:stone extra", registries));
        assertThrows(CommandSyntaxException.class, () -> LoadoutParsing.parseItem("{id:\"minecraft:air\"}", registries));
    }

    @Test
    void heldItemsConvertToGiveSyntaxThatParsesBack() throws CommandSyntaxException {
        ItemStack held = new ItemStack(Items.DIAMOND_SWORD, 2);
        held.set(DataComponents.CUSTOM_NAME, Component.literal("Blade"));
        held.setDamageValue(4);

        String text = LoadoutParsing.toItemString(held, registries);

        assertTrue(text.startsWith("minecraft:diamond_sword["), text);
        assertTrue(ItemStack.isSameItemSameComponents(held, LoadoutParsing.parseItem(text, registries)));
    }

    @Test
    void removedComponentsSurviveTheRoundTrip() throws CommandSyntaxException {
        ItemStack held = new ItemStack(Items.APPLE);
        held.remove(DataComponents.FOOD);

        String text = LoadoutParsing.toItemString(held, registries);

        assertEquals("minecraft:apple[!minecraft:food]", text);
        assertTrue(ItemStack.isSameItemSameComponents(held, LoadoutParsing.parseItem(text, registries)));
    }

    @Test
    void savedItemCompoundParsesToTheSameStack() throws CommandSyntaxException {
        ItemStack held = new ItemStack(Items.SHIELD);
        held.setDamageValue(9);
        String compound = ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), held).getOrThrow().toString();

        assertTrue(ItemStack.isSameItemSameComponents(held, LoadoutParsing.parseItem(compound, registries)));
    }

    @Test
    void nbtMergeDropsIdentityAndPositionKeys() throws CommandSyntaxException {
        CompoundTag tag = LoadoutParsing.parseNbt("{UUID:[I;1,2,3,4],Pos:[0d,0d,0d],Glowing:1b}");

        assertEquals(java.util.List.of("Pos", "UUID"), LoadoutParsing.ignoredKeys(tag));
        CompoundTag cleaned = LoadoutParsing.withoutIgnoredKeys(tag);
        assertEquals(1, cleaned.size());
        assertTrue(cleaned.getBooleanOr("Glowing", false));
    }
}
