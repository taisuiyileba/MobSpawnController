package com.mobspawncontroller.client.gui;

import com.mobspawncontroller.active.ActiveSpawnSettings;
import com.mobspawncontroller.behavior.BehaviorBridge;
import com.mobspawncontroller.client.ClientRuleSync;
import com.mobspawncontroller.client.MobListFilter;
import com.mobspawncontroller.natural.NaturalSpawnSettings;
import com.mobspawncontroller.natural.SpawnReasons;
import com.mobspawncontroller.network.ServerboundRequestRulesPayload;
import com.mobspawncontroller.platform.NetworkBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class MobSpawnControllerScreen extends AbstractMobSpawnScreen implements ClientRuleSync.Receiver {

    private static final int ROW_HEIGHT = 24;
    private static final int PADDING = 4;
    private static final float ENTITY_ICON_FILL = 0.9f;
    private static final int EDIT_BTN_W = 20;
    private static final int EDIT_BTN_H = 16;
    private static final int PANEL_INSET = 8;
    private static final int HEADER_HEIGHT = 78;
    private static final int FOOTER_HEIGHT = 10;
    private static final int ACCENT_COLOR = 0xFF63B3ED;
    private static final int PANEL_BG = 0xF015171B;
    private static final int HEADER_BG = 0xAA202630;
    private static final int ROW_BG = 0x12FFFFFF;
    private static final int ROW_HOVER_BG = 0x3F63B3ED;
    private static final int RULES_ACCENT_COLOR = 0xFFFFAA00;
    private static final int NATURAL_ACCENT_COLOR = 0xFF34D399;
    private static final int ACTIVE_ACCENT_COLOR = 0xFFC084FC;
    private static final int LOADOUT_ACCENT_COLOR = 0xFFF472B6;
    private static final int DROPDOWN_ITEM_HEIGHT = 14;
    private static final int DROPDOWN_MAX_VISIBLE_ITEMS = 18;
    private static String savedSearchText = "";

    private EditBox searchBox;
    private boolean modDropdownOpen = false;
    private boolean statusDropdownOpen = false;
    private boolean attributeDropdownOpen = false;
    private int modDropdownScrollOffset = 0;
    private int statusDropdownScrollOffset = 0;
    private int attributeDropdownScrollOffset = 0;
    private String selectedMod = "gui.mobspawncontroller.filter.all_mods";
    private String selectedStatus = "gui.mobspawncontroller.filter.all_status";
    private String selectedAttributeStatus = "gui.mobspawncontroller.filter.all_attributes";
    private final List<String> availableMods = new ArrayList<>();
    private final List<String> statusOptions = Arrays.asList(
            "gui.mobspawncontroller.filter.all_status",
            "gui.mobspawncontroller.filter.enabled",
            "gui.mobspawncontroller.filter.partially_enabled",
            "gui.mobspawncontroller.filter.disabled"
    );
    private List<String> attributeStatusOptions = List.of();

    private Map<Identifier, EnumMap<EntitySpawnReason, Boolean>> rules = new HashMap<>();
    private Set<Identifier> attributeModifiedMobIds = new HashSet<>();
    private Map<Identifier, NaturalSpawnSettings> naturalSpawnSettings = new HashMap<>();
    private Map<Identifier, ActiveSpawnSettings> activeSpawnSettings = new HashMap<>();
    private Set<Identifier> loadoutMobIds = new HashSet<>();
    private Set<Identifier> behaviorMobIds;
    private List<Identifier> allMobIds = new ArrayList<>();
    private List<Identifier> filteredMobIds = new ArrayList<>();

    private double scrollOffset = 0;
    private boolean draggingScrollbar = false;
    private double dragStartY = 0;
    private double dragStartOffset = 0;
    private DropdownKind draggingMenu;
    private double menuGrab;
    private boolean snapshotKnown;
    private int panelLeft;
    private int panelRight;
    private int panelTop;
    private int panelBottom;
    private int listTop;
    private int listBottom;
    private int listLeft;
    private int listRight;
    private int contentHeight;

    private final Map<EntityType<?>, Entity> entityCache = new HashMap<>();
    private final MobListFilter mobListFilter = new MobListFilter(entityCache);

    public MobSpawnControllerScreen() {
        this(Minecraft.getInstance(),Minecraft.getInstance().font);
    }

    MobSpawnControllerScreen(Minecraft client,net.minecraft.client.gui.Font font) {
        super(client,font,Component.literal("MobSpawnController"));
    }

    private void refreshBehaviorOptions() {
        attributeStatusOptions=FeatureFilters.options(BehaviorBridge.editorAvailable());
        if (!attributeStatusOptions.contains(selectedAttributeStatus)) selectedAttributeStatus=FeatureFilters.ALL;
    }

    @Override
    protected void init() {
        refreshBehaviorOptions();
        draggingScrollbar = false;
        draggingMenu = null;
        int panelWidth = Math.max(1, Math.min(this.width - (this.width < 270 ? 8 : 32), 440));
        int panelHeight = Math.max(1, this.height - (this.height < 202 ? 4 : 32));
        panelLeft = (this.width - panelWidth) / 2;
        panelRight = panelLeft + panelWidth;
        panelTop = (this.height - panelHeight) / 2;
        panelBottom = panelTop + panelHeight;
        listLeft = panelLeft + PANEL_INSET;
        listRight = panelRight - PANEL_INSET;
        listBottom = Math.max(panelTop+1,panelBottom-FOOTER_HEIGHT);
        listTop = Math.min(panelTop+HEADER_HEIGHT,listBottom-1);

        int searchWidth = Math.max(1, panelWidth - PANEL_INSET * 2 - 96);
        int searchY = panelTop + 21;
        searchBox = new EditBox(this.font, listLeft, searchY, searchWidth, 18, Component.empty());
        searchBox.setMaxLength(128);
        searchBox.setValue(savedSearchText);
        searchBox.setResponder(text -> {
            savedSearchText = text;
            applyFilter();
        });
        this.addRenderableWidget(searchBox);

        this.addRenderableWidget(Button.builder(Component.literal("\uD83D\uDD0D"), button -> {
            this.setFocused(searchBox);
            searchBox.setFocused(true);
        }).bounds(listLeft + searchWidth + 4, searchY - 1, 92, 20).build());

        allMobIds = BuiltInRegistries.ENTITY_TYPE.entrySet().stream()
                .filter(entry -> mobListFilter.isMob(entry.getValue(), this.minecraft.level))
                .map(entry -> entry.getKey().identifier())
                .sorted(Comparator.comparing(Identifier::toString))
                .collect(Collectors.toList());

        Set<String> mods = new HashSet<>();
        for (Identifier id : allMobIds) {
            mods.add(id.getNamespace());
        }
        availableMods.clear();
        availableMods.add("gui.mobspawncontroller.filter.all_mods");
        availableMods.addAll(mods.stream().sorted().toList());

        applyFilter();
        NetworkBridge.sendToServer(new ServerboundRequestRulesPayload());
    }

    @Override
    public void onRulesReceived(Map<Identifier, EnumMap<EntitySpawnReason, Boolean>> newRules) {
        snapshotKnown = true;
        this.rules = new HashMap<>(newRules);
        applyFilter();
    }

    @Override
    public void onAttributeModifiedMobsReceived(Set<Identifier> mobIds) {
        this.attributeModifiedMobIds = new HashSet<>(mobIds);
        applyFilter();
    }

    @Override
    public void onNaturalSpawnSettingsReceived(Map<Identifier, NaturalSpawnSettings> settings) {
        this.naturalSpawnSettings = new HashMap<>(settings);
        applyFilter();
    }

    @Override
    public void onActiveSpawnSettingsReceived(Map<Identifier, ActiveSpawnSettings> settings) {
        this.activeSpawnSettings = new HashMap<>(settings);
        applyFilter();
    }

    @Override
    public void onLoadoutMobsReceived(Set<Identifier> mobIds) {
        this.loadoutMobIds = new HashSet<>(mobIds);
        applyFilter();
    }

    @Override
    public void onBehaviorMobsReceived(Set<Identifier> mobIds) {
        if (!mobIds.equals(behaviorMobIds)) {
            behaviorMobIds = Set.copyOf(mobIds);
            applyFilter();
        }
    }

    public Map<Identifier, EnumMap<EntitySpawnReason, Boolean>> getRules() {
        return rules;
    }

    public Map<EntityType<?>, Entity> getEntityCache() {
        return entityCache;
    }

    public Map<Identifier, NaturalSpawnSettings> getNaturalSpawnSettings() {
        return naturalSpawnSettings;
    }

    public Map<Identifier, ActiveSpawnSettings> getActiveSpawnSettings() {
        return activeSpawnSettings;
    }

    public Set<Identifier> getLoadoutMobIds() {
        return loadoutMobIds;
    }

    private void applyFilter() {
        if (searchBox == null) {
            return;
        }
        String query = searchBox.getValue().toLowerCase(Locale.ROOT).trim();
        filteredMobIds = allMobIds.stream()
                .filter(id -> matchesModFilter(id) && matchesStatusFilter(id)
                        && matchesAttributeFilter(id) && matchesQuery(id, query))
                .collect(Collectors.toList());

        contentHeight = filteredMobIds.size() * ROW_HEIGHT;
        scrollOffset = Math.max(0, Math.min(scrollOffset, getMaxScroll()));
    }

    private boolean matchesModFilter(Identifier id) {
        return selectedMod.equals("gui.mobspawncontroller.filter.all_mods") || id.getNamespace().equals(selectedMod);
    }

    private boolean matchesStatusFilter(Identifier id) {
        if (selectedStatus.equals("gui.mobspawncontroller.filter.all_status")) {
            return true;
        }

        if (!snapshotKnown) return false;
        EnumMap<EntitySpawnReason, Boolean> mobRules = rules.get(id);
        boolean hasAnyRule = mobRules != null && !mobRules.isEmpty();
        if (selectedStatus.equals("gui.mobspawncontroller.filter.enabled")) {
            if (!hasAnyRule) {
                return true;
            }
            return mobRules.values().stream().allMatch(Boolean::booleanValue);
        }
        if (selectedStatus.equals("gui.mobspawncontroller.filter.disabled")) {
            return hasAnyRule && SpawnReasons.CONFIGURABLE.stream().allMatch(type -> Boolean.FALSE.equals(mobRules.get(type)));
        }
        if (selectedStatus.equals("gui.mobspawncontroller.filter.partially_enabled")) {
            if (!hasAnyRule) {
                return false;
            }
            boolean hasEnabled = false;
            boolean hasDisabled = false;
            for (EntitySpawnReason type : SpawnReasons.CONFIGURABLE) {
                boolean effective = mobRules.getOrDefault(type, true);
                hasEnabled |= effective;
                hasDisabled |= !effective;
            }
            return hasEnabled && hasDisabled;
        }
        return true;
    }

    private boolean matchesAttributeFilter(Identifier id) {
        if (selectedAttributeStatus.equals(FeatureFilters.ALL)) return true;
        if (!snapshotKnown) return false;
        var rule=rules.get(id);
        return FeatureFilters.matches(selectedAttributeStatus, rule!=null&&!rule.isEmpty(),
                attributeModifiedMobIds.contains(id),naturalSpawnSettings.containsKey(id),activeSpawnSettings.containsKey(id),
                loadoutMobIds.contains(id),behaviorMobIds==null?null:behaviorMobIds.contains(id));
    }

    private boolean matchesQuery(Identifier id, String query) {
        if (query.isEmpty() || id.toString().toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
        return type != null && type.getDescription().getString().toLowerCase(Locale.ROOT).contains(query);
    }

    private int getMaxScroll() {
        return Math.max(0, contentHeight - (listBottom - listTop));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderPanel(guiGraphics);
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.centeredText(this.font, this.title, this.width / 2, panelTop + 8, 0xFFFFFFFF);


        int visibleHeight = listBottom - listTop;

        guiGraphics.enableScissor(listLeft, listTop, listRight, listBottom);
        renderRows(guiGraphics, mouseX, mouseY);
        guiGraphics.disableScissor();

        if (contentHeight > visibleHeight) {
            renderScrollbar(guiGraphics, visibleHeight);
        }

        guiGraphics.fill(panelLeft + PANEL_INSET, listTop - 1, panelRight - PANEL_INSET, listTop, 0xFF303742);
        guiGraphics.fill(panelLeft + PANEL_INSET, listBottom, panelRight - PANEL_INSET, listBottom + 1, 0xFF303742);

        guiGraphics.nextStratum();
        for (DropdownKind kind:DropdownKind.values()) {
            Menu m=menu(kind);
            renderDropdown(guiGraphics,mouseX,mouseY,m.x,m.y,m.width,m.height,selected(kind),isDropdownOpen(kind),m.options,kind);
        }
    }

    private Menu menu(DropdownKind kind) {
        int totalDropdownWidth = Math.max(12, listRight-listLeft-4);
        int modDropdownWidth = Math.max(totalDropdownWidth / 4, Math.min(86,totalDropdownWidth / 3 - 2));
        int statusDropdownWidth = Math.max(1,totalDropdownWidth / 3);
        int attributeDropdownWidth = totalDropdownWidth - modDropdownWidth - statusDropdownWidth - 8;
        int modDropdownX = listLeft;
        int statusDropdownX = listLeft + modDropdownWidth + 4;
        int attributeDropdownX = statusDropdownX + statusDropdownWidth + 4;
        int dropdownY = panelTop + 50;
        int dropdownHeight = 18;
        return switch(kind) {
            case MOD -> new Menu(modDropdownX,dropdownY,modDropdownWidth,dropdownHeight,availableMods);
            case STATUS -> new Menu(statusDropdownX,dropdownY,statusDropdownWidth,dropdownHeight,statusOptions);
            case ATTRIBUTE -> new Menu(attributeDropdownX,dropdownY,attributeDropdownWidth,dropdownHeight,attributeStatusOptions);
        };
    }
    private record Menu(int x,int y,int width,int height,List<String> options) {
        boolean header(double mx,double my) {return mx>=x && mx<x+width && my>=y && my<y+height;}
    }
    private String selected(DropdownKind kind) {
        return switch(kind) {case MOD -> selectedMod; case STATUS -> selectedStatus; case ATTRIBUTE -> selectedAttributeStatus;};
    }
    private DropdownKind opened() {
        for (DropdownKind kind:DropdownKind.values()) if (isDropdownOpen(kind)) return kind;
        return null;
    }
    private PopupScroll popup(Menu m,DropdownKind k) {
        return PopupScroll.layout(this.height,m.y,m.height,DROPDOWN_ITEM_HEIGHT,DROPDOWN_MAX_VISIBLE_ITEMS,m.options.size(),getDropdownScrollOffset(k));
    }

    private void renderPanel(GuiGraphicsExtractor guiGraphics) {
        guiGraphics.fill(panelLeft, panelTop, panelRight, panelBottom, PANEL_BG);
        guiGraphics.fill(panelLeft + 1, panelTop + 1, panelRight - 1, listTop, HEADER_BG);
        guiGraphics.fill(panelLeft, panelTop, panelRight, panelTop + 1, 0xFF4B5563);
        guiGraphics.fill(panelLeft, panelBottom - 1, panelRight, panelBottom, 0xFF4B5563);
        guiGraphics.fill(panelLeft, panelTop, panelLeft + 1, panelBottom, 0xFF4B5563);
        guiGraphics.fill(panelRight - 1, panelTop, panelRight, panelBottom, 0xFF4B5563);
        guiGraphics.fill(panelLeft + 1, panelTop + 1, panelLeft + 3, panelBottom - 1, 0x6657A6FF);
    }

    private void renderRows(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        int y = listTop - (int) scrollOffset;

        for (int idx = (int)scrollOffset / ROW_HEIGHT; idx < filteredMobIds.size() && y+idx*ROW_HEIGHT<listBottom; idx++) {
            Identifier mobId = filteredMobIds.get(idx);
            int rowY = y + idx * ROW_HEIGHT;
            if (rowY + ROW_HEIGHT < listTop || rowY > listBottom) {
                continue;
            }

            EnumMap<EntitySpawnReason, Boolean> mobRules = rules.get(mobId);
            boolean hasAnyRule = mobRules != null && !mobRules.isEmpty();
            boolean hasAttributeOverride = attributeModifiedMobIds.contains(mobId);
            boolean hasNaturalSettings = naturalSpawnSettings.containsKey(mobId);
            boolean hasActiveSettings = activeSpawnSettings.containsKey(mobId);
            boolean hasLoadout = loadoutMobIds.contains(mobId);
            boolean rowHovered = mouseX >= listLeft && mouseX < listRight && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            if (idx % 2 == 0) {
                guiGraphics.fill(listLeft, rowY, listRight, rowY + ROW_HEIGHT - 1, ROW_BG);
            }
            if (rowHovered) {
                guiGraphics.fill(listLeft, rowY, listRight, rowY + ROW_HEIGHT - 1, ROW_HOVER_BG);
            }
            int accentX = listLeft;
            if (hasAttributeOverride) {
                guiGraphics.fill(accentX, rowY, accentX + 2, rowY + ROW_HEIGHT - 1, ACCENT_COLOR);
                accentX += 2;
            }
            if (hasNaturalSettings) {
                guiGraphics.fill(accentX, rowY, accentX + 2, rowY + ROW_HEIGHT - 1, NATURAL_ACCENT_COLOR);
                accentX += 2;
            }
            if (hasActiveSettings) {
                guiGraphics.fill(accentX, rowY, accentX + 2, rowY + ROW_HEIGHT - 1, ACTIVE_ACCENT_COLOR);
                accentX += 2;
            }
            if (hasLoadout) {
                guiGraphics.fill(accentX, rowY, accentX + 2, rowY + ROW_HEIGHT - 1, LOADOUT_ACCENT_COLOR);
                accentX += 2;
            }
            if (hasAnyRule) {
                guiGraphics.fill(accentX, rowY, accentX + 2, rowY + ROW_HEIGHT - 1, RULES_ACCENT_COLOR);
            }

            EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(mobId);
            int iconSize = 20;
            if (entityType != null) {
                renderEntityIcon(guiGraphics, entityType, listLeft + PADDING + iconSize / 2,
                        rowY + ROW_HEIGHT - 2, iconSize, entityCache);
            }

            String displayName;
            if (entityType != null) {
                displayName = entityType.getDescription().getString() + "/" + mobId;
            } else {
                displayName = mobId.toString();
            }

            int editBtnX = listRight - EDIT_BTN_W - PADDING - 6;
            int editBtnY = rowY + (ROW_HEIGHT - EDIT_BTN_H) / 2;
            int textX = listLeft + PADDING + iconSize + 6;
            int textMaxWidth = editBtnX - textX - 10;
            guiGraphics.text(this.font, trimToWidth(displayName, textMaxWidth), textX,
                    rowY + (ROW_HEIGHT - font.lineHeight) / 2, 0xFFFFFFFF);

            boolean hovered = mouseX >= editBtnX && mouseX < editBtnX + EDIT_BTN_W
                    && mouseY >= editBtnY && mouseY < editBtnY + EDIT_BTN_H;
            guiGraphics.fill(editBtnX, editBtnY, editBtnX + EDIT_BTN_W, editBtnY + EDIT_BTN_H,
                    hovered ? 0xFF2B3442 : 0xFF171C24);
            guiGraphics.outline(editBtnX, editBtnY, EDIT_BTN_W, EDIT_BTN_H,
                    hovered ? ACCENT_COLOR : 0xFF4B5563);
            guiGraphics.centeredText(this.font, "\u270E", editBtnX + EDIT_BTN_W / 2,
                    editBtnY + (EDIT_BTN_H - font.lineHeight) / 2 + 1, hovered ? 0xFFFFFFFF : 0xFFE5E7EB);
        }
    }

    private int resultThumbHeight() {
        int h = Math.max(1,listBottom-listTop);
        int minimum = Math.min(20,Math.max(1,h/2));
        return Math.min(h,Math.max(minimum,(int)((long)h*h/Math.max(1,contentHeight))));
    }

    private void renderScrollbar(GuiGraphicsExtractor guiGraphics, int visibleHeight) {
        int scrollBarX = listRight - 8;
        int scrollBarW = 4;
        int scrollBarH = resultThumbHeight();
        int maxScroll = getMaxScroll();
        int scrollBarY = listTop + (maxScroll > 0
                ? (int) (scrollOffset / maxScroll * (visibleHeight - scrollBarH)) : 0);
        guiGraphics.fill(scrollBarX, listTop, scrollBarX + scrollBarW, listBottom, 0x40000000);
        guiGraphics.fill(scrollBarX, scrollBarY, scrollBarX + scrollBarW, scrollBarY + scrollBarH, 0xAAFFFFFF);
    }

    private void renderDropdown(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, int x, int y, int width, int height,
                                String selected, boolean open, List<String> options, DropdownKind kind) {
        boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        guiGraphics.fill(x, y, x + width, y + height, 0xFF111827);
        guiGraphics.outline(x, y, width, height, open ? ACCENT_COLOR : hovered ? 0xFF7DD3FC : 0xFF4B5563);

        String text = optionText(selected);
        int maxTextWidth = width - 16;
        if (this.font.width(text) > maxTextWidth) {
            text = this.font.plainSubstrByWidth(text, Math.max(0,maxTextWidth - this.font.width("..."))) + "...";
        }
        guiGraphics.text(this.font, text, x + 4, y + 5, 0xFFE5E7EB);
        guiGraphics.text(this.font, open ? "^" : "v", x + width - 10, y + 5, 0xFF94A3B8);

        if (!open) {
            return;
        }

        PopupScroll bar = popup(menu(kind),kind);
        int visibleCount=bar.rows();
        int scrollOffset=bar.offset();
        setDropdownScrollOffset(kind,scrollOffset);
        int top=bar.top(), listH=bar.height();
        if (listH<=0) return;
        guiGraphics.enableScissor(x,top,x+width,top+listH);
        guiGraphics.fill(x,top,x+width,top+listH,0xF6111827);
        guiGraphics.outline(x,top,width,listH,0xFF4B5563);
        boolean scrollable = options.size() > visibleCount;
        int itemTextWidth = maxTextWidth - (scrollable ? 4 : 0);
        for (int slot = 0; slot < visibleCount; slot++) {
            int optionIndex = scrollOffset + slot;
            if (optionIndex >= options.size()) break;
            int itemY = top + slot * DROPDOWN_ITEM_HEIGHT;
            boolean itemHovered = mouseX >= x && mouseX < x + width - (scrollable ? 8 : 0)
                    && mouseY >= itemY && mouseY < itemY + DROPDOWN_ITEM_HEIGHT;
            if (itemHovered) {
                guiGraphics.fill(x + 1, itemY, x + width - 1, itemY + DROPDOWN_ITEM_HEIGHT, 0xFF444444);
            }
            String itemText = optionText(options.get(optionIndex));
            if (this.font.width(itemText) > itemTextWidth) {
                itemText = this.font.plainSubstrByWidth(itemText,
                        Math.max(0, itemTextWidth - this.font.width("..."))) + "...";
            }
            guiGraphics.text(this.font, itemText, x + 4, itemY + 3, itemHovered ? 0xFFFFFFFF : 0xFFB6C2D0);
        }

        if (scrollable) {
            int tx=x+width-7;
            guiGraphics.fill(tx,top+1,tx+5,top+listH-1,0xFF364453);
            guiGraphics.fill(tx,bar.thumbTop(),tx+5,bar.thumbTop()+bar.thumb(),draggingMenu==kind ? 0xFFAEDEFF : ACCENT_COLOR);
        }
        guiGraphics.disableScissor();
    }

    private int getDropdownVisibleCount(int y,int height,int optionCount) {
        return PopupScroll.layout(this.height,y,height,DROPDOWN_ITEM_HEIGHT,DROPDOWN_MAX_VISIBLE_ITEMS,optionCount,0).rows();
    }

    private static String optionText(String raw) {
        String text = Component.translatable(raw).getString();
        if (raw.equals(text) && !raw.startsWith("gui.") && !raw.isEmpty()) {
            return raw.substring(0, 1).toUpperCase(Locale.ROOT) + raw.substring(1);
        }
        return text;
    }

    private String trimToWidth(String text, int maxWidth) {
        if (maxWidth <= 0 || text == null || text.isEmpty()) {
            return "";
        }
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int ellipsisWidth = this.font.width(ellipsis);
        if (maxWidth <= ellipsisWidth) {
            return "";
        }
        return this.font.plainSubstrByWidth(text, maxWidth - ellipsisWidth) + ellipsis;
    }

    static void renderEntityIcon(GuiGraphicsExtractor guiGraphics, EntityType<?> entityType, int x, int y, int size,
                                 Map<EntityType<?>, Entity> entityCache) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        try {
            Entity entity = entityCache.computeIfAbsent(entityType,
                    type -> type.create(mc.level, EntitySpawnReason.COMMAND));
            if (entity == null) {
                return;
            }

            float entitySize = Math.max(entity.getBbWidth(), entity.getBbHeight());
            float scale = entitySize > 0 ? size * ENTITY_ICON_FILL / entitySize : size * ENTITY_ICON_FILL;
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            EntityRenderState renderState = dispatcher.getRenderer(entity).createRenderState(entity, 1.0F);
            renderState.shadowPieces.clear();
            renderState.outlineColor = 0;
            if (renderState instanceof LivingEntityRenderState livingState) {
                livingState.bodyRot = 180.0F;
                livingState.yRot = 0.0F;
                livingState.xRot = 0.0F;
            }

            int left = x - size / 2;
            int top = y - size;
            guiGraphics.entity(renderState, scale, new Vector3f(0, size / (2 * scale), 0),
                    new Quaternionf().rotateZ((float) Math.PI), null, left, top, left + size, y);
        } catch (RuntimeException ignored) {
            // A modded entity can require world state that an unspawned preview does not have.
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        DropdownKind active=opened();
        if (button!=0 && active!=null) return true;
        if (button==0) {
            if(active!=null) {
                Menu m=menu(active);
                PopupScroll bar=popup(m,active);
                if(mouseX>=m.x && mouseX<m.x+m.width && mouseY>=bar.top() && mouseY<bar.top()+bar.height()) {
                    if(bar.max()>0 && mouseX>=m.x+m.width-9) {
                        draggingMenu=active;
                        menuGrab=bar.grab(mouseY);
                        setDropdownScrollOffset(active,bar.fromPointer(mouseY,menuGrab));
                    } else {
                        int index=bar.offset()+(int)((mouseY-bar.top())/DROPDOWN_ITEM_HEIGHT);
                        setSelectedDropdown(active,m.options.get(index));
                        setDropdownOpen(active,false);
                        scrollOffset=0;
                        applyFilter();
                    }
                    return true;
                }
                setDropdownOpen(active,false);
            }
            for(DropdownKind k:DropdownKind.values()) {
                Menu m=menu(k);
                if (!m.header(mouseX,mouseY)) continue;
                if(k!=active) {setDropdownOpen(k,true);revealSelectedDropdownOption(k,m.options,m.y,m.height);}
                return true;
            }
            if(active!=null) return true;
        }
        if(super.mouseClicked(event,doubleClick)) return true;
        if(button!=0) return false;

        if (contentHeight > listBottom - listTop) {
            int scrollBarX = listRight - 8;
            int scrollBarW = 4;
            int scrollBarH = resultThumbHeight();
            int maxScroll = getMaxScroll();
            int scrollBarY = listTop + (maxScroll > 0
                    ? (int) (scrollOffset / maxScroll * ((listBottom - listTop) - scrollBarH)) : 0);
            if (mouseX >= scrollBarX && mouseX < scrollBarX + scrollBarW
                    && mouseY >= listTop && mouseY < listBottom) {
                if (mouseY < scrollBarY || mouseY >= scrollBarY+scrollBarH) {
                    int travel = listBottom-listTop-scrollBarH;
                    if(travel>0) scrollOffset=Math.clamp((mouseY-listTop-scrollBarH/2.0)/travel,0,1)*maxScroll;
                }
                draggingScrollbar = true;
                dragStartY = mouseY;
                dragStartOffset = scrollOffset;
                return true;
            }
        }

        if (mouseX < listLeft || mouseX >= listRight || mouseY < listTop || mouseY >= listBottom) {
            return false;
        }

        int y = listTop - (int) scrollOffset;
        for (int idx = (int)scrollOffset / ROW_HEIGHT; idx < filteredMobIds.size() && y+idx*ROW_HEIGHT<listBottom; idx++) {
            int rowY = y + idx * ROW_HEIGHT;
            int editBtnX = listRight - EDIT_BTN_W - PADDING - 6;
            int editBtnY = rowY + (ROW_HEIGHT - EDIT_BTN_H) / 2;
            if (mouseX >= editBtnX && mouseX < editBtnX + EDIT_BTN_W
                    && mouseY >= editBtnY && mouseY < editBtnY + EDIT_BTN_H) {
                Minecraft.getInstance().setScreen(new MobSpawnEditScreen(this, filteredMobIds.get(idx)));
                return true;
            }
        }

        return false;
    }

    private enum DropdownKind {
        MOD,
        STATUS,
        ATTRIBUTE
    }

    private boolean isDropdownOpen(DropdownKind kind) {
        return switch (kind) {
            case MOD -> modDropdownOpen;
            case STATUS -> statusDropdownOpen;
            case ATTRIBUTE -> attributeDropdownOpen;
        };
    }

    private void setDropdownOpen(DropdownKind kind, boolean open) {
        switch (kind) {
            case MOD -> modDropdownOpen = open;
            case STATUS -> statusDropdownOpen = open;
            case ATTRIBUTE -> attributeDropdownOpen = open;
        }
    }

    private void setSelectedDropdown(DropdownKind kind, String value) {
        switch (kind) {
            case MOD -> selectedMod = value;
            case STATUS -> selectedStatus = value;
            case ATTRIBUTE -> selectedAttributeStatus = value;
        }
    }

    private void revealSelectedDropdownOption(DropdownKind kind, List<String> options, int y, int height) {
        int selectedIndex = options.indexOf(switch (kind) {
            case MOD -> selectedMod;
            case STATUS -> selectedStatus;
            case ATTRIBUTE -> selectedAttributeStatus;
        });
        int visibleCount = getDropdownVisibleCount(y, height, options.size());
        int offset = clampDropdownScrollOffset(kind, options.size(), visibleCount);
        if (selectedIndex >= 0 && selectedIndex < offset) {
            setDropdownScrollOffset(kind, selectedIndex);
        } else if (selectedIndex >= offset + visibleCount) {
            setDropdownScrollOffset(kind, selectedIndex - visibleCount + 1);
        }
    }

    private int clampDropdownScrollOffset(DropdownKind kind, int optionCount, int visibleCount) {
        int maxOffset = Math.max(0, optionCount - visibleCount);
        int clamped = Math.max(0, Math.min(getDropdownScrollOffset(kind), maxOffset));
        setDropdownScrollOffset(kind, clamped);
        return clamped;
    }

    private int getDropdownScrollOffset(DropdownKind kind) {
        return switch (kind) {
            case MOD -> modDropdownScrollOffset;
            case STATUS -> statusDropdownScrollOffset;
            case ATTRIBUTE -> attributeDropdownScrollOffset;
        };
    }

    private void setDropdownScrollOffset(DropdownKind kind, int offset) {
        switch (kind) {
            case MOD -> modDropdownScrollOffset = offset;
            case STATUS -> statusDropdownScrollOffset = offset;
            case ATTRIBUTE -> attributeDropdownScrollOffset = offset;
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        int button = event.button();
        if(button==0 && draggingMenu!=null) {draggingMenu=null;return true;}
        if (button==0 && draggingScrollbar) {
            draggingScrollbar = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        double mouseY = event.y();
        int button = event.button();
        if (button==0 && draggingMenu!=null) {
            PopupScroll bar=popup(menu(draggingMenu),draggingMenu);
            setDropdownScrollOffset(draggingMenu,bar.fromPointer(mouseY,menuGrab)); return true;
        }
        if (button==0 && draggingScrollbar) {
            int visibleHeight = listBottom - listTop;
            int scrollBarH = resultThumbHeight();
            int trackHeight = visibleHeight - scrollBarH;
            if (trackHeight > 0) {
                scrollOffset = Math.max(0,
                        Math.min(dragStartOffset + (mouseY - dragStartY) / trackHeight * getMaxScroll(), getMaxScroll()));
            }
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        DropdownKind k=opened();
        if (k!=null) {
            Menu m=menu(k); PopupScroll bar=popup(m,k);
            if (scrollY!=0 && (m.header(mouseX,mouseY) || (mouseX>=m.x && mouseX<m.x+m.width && mouseY>=bar.top() && mouseY<bar.top()+bar.height()))) {
                setDropdownScrollOffset(k,Math.clamp(bar.offset()+(scrollY>0?-1:1),0,bar.max()));
            }
            return true;
        }
        if (mouseX >= listLeft && mouseX <= listRight && mouseY >= listTop && mouseY <= listBottom) {
            scrollOffset = Math.max(0, Math.min(scrollOffset - scrollY * 20, getMaxScroll()));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        mobListFilter.clear();
        super.onClose();
    }
}
