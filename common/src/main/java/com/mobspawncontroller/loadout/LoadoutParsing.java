package com.mobspawncontroller.loadout;

import com.mobspawncontroller.MobSpawnController;
import com.google.gson.JsonParseException;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Parses loadout item strings and entity SNBT; shared by the GUI validation and the server.
 * Item components reference data-driven registries such as enchantments, so item parsing always needs the
 * registries of the side doing the parsing.
 */
public final class LoadoutParsing {

    /** Keys that would move, duplicate or re-identify the entity; they are dropped before merging. */
    public static final Set<String> IGNORED_NBT_KEYS = Set.of("UUID", "Pos", "Motion", "Rotation", "id",
            "Passengers");

    private static final DynamicCommandExceptionType ERROR_INVALID_ITEM = new DynamicCommandExceptionType(
            message -> Component.translatableWithFallback(
                    "gui.mobspawncontroller.loadout.error.invalid_item", "Invalid item: %s", message));
    private static final SimpleCommandExceptionType ERROR_EMPTY_ITEM = new SimpleCommandExceptionType(
            Component.translatableWithFallback("gui.mobspawncontroller.loadout.error.empty_item", "The item cannot be air"));
    private static final String CUSTOM_MODEL_DATA = "minecraft:custom_model_data";
    private static final String SHORT_CUSTOM_MODEL_DATA = "custom_model_data";
    private static final int CACHE_LIMIT = 256;
    private static final Map<String, Optional<ItemStack>> ITEM_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Optional<CompoundTag>> NBT_CACHE = new ConcurrentHashMap<>();
    private static volatile HolderLookup.Provider cacheRegistries;

    private LoadoutParsing() {
    }

    /**
     * Accepts {@code /give} item syntax ({@code minecraft:iron_sword[damage=5]}) or a saved item compound
     * ({@code {id:"minecraft:iron_sword",components:{...}}}). The count is taken from the slot rule instead.
     */
    public static ItemStack parseItem(String text, HolderLookup.Provider registries) throws CommandSyntaxException {
        String trimmed = text.trim();
        ItemStack stack;
        if (trimmed.startsWith("{")) {
            CompoundTag tag = TagParser.parseCompoundFully(trimmed);
            migrateItemComponents(tag);
            DataResult<ItemStack> result = ItemStack.CODEC.parse(
                    registries.createSerializationContext(NbtOps.INSTANCE), tag);
            Optional<ItemStack> parsed = result.result();
            if (parsed.isEmpty()) {
                throw ERROR_INVALID_ITEM.create(result.error().map(DataResult.Error::message).orElse(trimmed));
            }
            stack = parsed.get().copyWithCount(1);
        } else {
            ItemInput result = parseGiveItem(trimmed, registries);
            stack = result.createItemStack(1);
        }
        if (stack.isEmpty()) throw ERROR_EMPTY_ITEM.create();
        return stack;
    }

    private static ItemInput parseGiveItem(String text, HolderLookup.Provider registries) throws CommandSyntaxException {
        ItemParser parser = new ItemParser(registries);
        StringReader reader = new StringReader(text);
        ItemInput result;
        try {
            result = parser.parse(reader);
        } catch (CommandSyntaxException original) {
            String migrated = migrateGiveModelData(text, original.getCursor());
            if (migrated == null) throw original;
            reader = new StringReader(migrated);
            result = parser.parse(reader);
        }
        if (reader.canRead()) throw TagParser.ERROR_TRAILING_DATA.createWithContext(reader);
        return result;
    }

    private static String migrateGiveModelData(String text, int valueStart) {
        if (valueStart <= 0 || valueStart >= text.length()) return null;
        // Vanilla reports the beginning of the malformed component's value.
        String assignment = text.substring(0, valueStart).stripTrailing();
        if (!assignment.endsWith("=")) return null;
        String component = assignment.substring(0, assignment.length() - 1).stripTrailing();
        int separator = Math.max(component.lastIndexOf('['), component.lastIndexOf(','));
        if (separator < 0) return null;
        String key = component.substring(separator + 1).strip();
        if (!CUSTOM_MODEL_DATA.equals(key) && !SHORT_CUSTOM_MODEL_DATA.equals(key)) return null;

        StringReader reader = new StringReader(text);
        reader.setCursor(valueStart);
        try {
            CompoundTag migrated = modelDataFromLegacyNumber(TagParser.create(NbtOps.INSTANCE).parseAsArgument(reader));
            return migrated == null ? null : text.substring(0, valueStart) + migrated + reader.getRemaining();
        } catch (CommandSyntaxException exception) {
            return null;
        }
    }

    static void migrateItemComponents(CompoundTag item) {
        CompoundTag components = item.getCompound("components").orElse(null);
        if (components == null) return;

        Tag named = components.get(CUSTOM_MODEL_DATA);
        Tag shortName = components.get(SHORT_CUSTOM_MODEL_DATA);
        CompoundTag migratedNamed = modelDataFromLegacyNumber(named);
        CompoundTag migratedShort = modelDataFromLegacyNumber(shortName);
        if (migratedNamed != null && shortName instanceof CompoundTag) {
            components.remove(CUSTOM_MODEL_DATA);
        } else if (migratedNamed != null) {
            components.put(CUSTOM_MODEL_DATA, migratedNamed);
        }
        if (migratedShort != null && named != null) {
            components.remove(SHORT_CUSTOM_MODEL_DATA);
        } else if (migratedShort != null) {
            components.put(SHORT_CUSTOM_MODEL_DATA, migratedShort);
        }
    }

    private static CompoundTag modelDataFromLegacyNumber(Tag value) {
        if (!(value instanceof NumericTag number) || number.doubleValue() != number.intValue()) return null;
        ListTag floats = new ListTag();
        floats.add(FloatTag.valueOf(number.intValue()));
        CompoundTag migrated = new CompoundTag();
        migrated.put("floats", floats);
        return migrated;
    }

    /** Returns an empty compound for blank text. */
    public static CompoundTag parseNbt(String text) throws CommandSyntaxException {
        String trimmed = text == null ? "" : text.trim();
        return trimmed.isEmpty() ? new CompoundTag() : TagParser.parseCompoundFully(trimmed);
    }

    /** Cached template for hot paths; callers must copy it. Invalid text yields {@link ItemStack#EMPTY}. */
    public static ItemStack cachedItem(String text, HolderLookup.Provider registries) {
        if (text == null || text.isBlank()) return ItemStack.EMPTY;
        // Templates hold registry holders, so they must not outlive the registries they were parsed with.
        if (cacheRegistries != registries) {
            ITEM_CACHE.clear();
            cacheRegistries = registries;
        }
        Optional<ItemStack> cached = ITEM_CACHE.get(text);
        if (cached == null) {
            if (ITEM_CACHE.size() > CACHE_LIMIT) ITEM_CACHE.clear();
            try {
                cached = Optional.of(parseItem(text, registries));
            } catch (CommandSyntaxException exception) {
                MobSpawnController.LOGGER.warn("Invalid loadout item: {}", describeError(exception).getString());
                cached = Optional.empty();
            } catch (RuntimeException exception) {
                MobSpawnController.LOGGER.warn("Failed to parse loadout item", exception);
                cached = Optional.empty();
            }
            ITEM_CACHE.put(text, cached);
        }
        return cached.orElse(ItemStack.EMPTY);
    }

    /** Cached compound for hot paths; callers must not modify it. Blank or invalid text yields null. */
    public static CompoundTag cachedNbt(String text) {
        if (text == null || text.isBlank()) return null;
        Optional<CompoundTag> cached = NBT_CACHE.get(text);
        if (cached == null) {
            if (NBT_CACHE.size() > CACHE_LIMIT) NBT_CACHE.clear();
            try {
                CompoundTag tag = withoutIgnoredKeys(parseNbt(text));
                if (tag.get("CustomName") instanceof StringTag name) {
                    legacyCustomName(name.value().strip(), NbtOps.INSTANCE)
                            .ifPresent(component -> tag.put("CustomName", component));
                }
                cached = Optional.of(tag);
            } catch (CommandSyntaxException exception) {
                MobSpawnController.LOGGER.warn("Invalid loadout entity SNBT: {}", describeError(exception).getString());
                cached = Optional.empty();
            } catch (RuntimeException exception) {
                MobSpawnController.LOGGER.warn("Failed to parse loadout entity SNBT", exception);
                cached = Optional.empty();
            }
            NBT_CACHE.put(text, cached);
        }
        return cached.orElse(null);
    }

    public static String customName(CompoundTag tag, HolderLookup.Provider registries) {
        Tag value = tag.get("CustomName");
        if (value == null) return "";
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        Tag component = value instanceof StringTag name ? legacyCustomName(name.value().strip(), ops).orElse(value) : value;
        return ComponentSerialization.CODEC.parse(ops, component).result().map(Component::getString).orElse("");
    }

    private static Optional<Tag> legacyCustomName(String value, DynamicOps<Tag> ops) {
        if (!value.startsWith("{") && !value.startsWith("[") && !value.startsWith("\"")) return Optional.empty();
        try {
            Tag component = JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, StrictJsonParser.parse(value));
            return ComponentSerialization.CODEC.parse(ops, component).result().map(ignored -> component);
        } catch (JsonParseException ignored) {
            return Optional.empty();
        }
    }

    public static CompoundTag withoutIgnoredKeys(CompoundTag tag) {
        CompoundTag copy = tag.copy();
        IGNORED_NBT_KEYS.forEach(copy::remove);
        return copy;
    }

    public static List<String> ignoredKeys(CompoundTag tag) {
        return tag.keySet().stream().filter(IGNORED_NBT_KEYS::contains).sorted().toList();
    }

    /**
     * Converts an existing stack into {@code /give} item syntax. The result is re-parsed, and the lossless
     * saved-compound form is used instead whenever the string does not reproduce the stack exactly.
     */
    public static String toItemString(ItemStack stack, HolderLookup.Provider registries) {
        if (stack.isEmpty()) return "";
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (stack.getComponentsPatch().isEmpty()) return id;
        if (DataComponentPatch.CODEC.encodeStart(ops, stack.getComponentsPatch()).result().orElse(null)
                instanceof CompoundTag patch) {
            String give = patch.keySet().stream().sorted()
                    .map(key -> key.startsWith("!") ? key : key + "=" + patch.get(key))
                    .collect(Collectors.joining(",", id + "[", "]"));
            try {
                if (ItemStack.isSameItemSameComponents(parseItem(give, registries), stack)) return give;
            } catch (CommandSyntaxException | RuntimeException ignored) {
            }
        }
        return ItemStack.CODEC.encodeStart(ops, stack.copyWithCount(1)).getOrThrow().toString();
    }

    /** A readable message that keeps the {@code <--[HERE]} context of a syntax error. */
    public static MutableComponent describeError(CommandSyntaxException exception) {
        MutableComponent message = Component.empty().append(ComponentUtils.fromMessage(exception.getRawMessage()));
        String context = exception.getContext();
        return context == null ? message : message.append(": " + context);
    }

    public static void clearCache() {
        ITEM_CACHE.clear();
        NBT_CACHE.clear();
    }
}
