package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.PresetList;
import com.mahghuuuls.yourlevelingsystem.core.build.StagedBuild;
import com.mahghuuuls.yourlevelingsystem.core.weapon.GainTier;
import com.mahghuuuls.yourlevelingsystem.core.weapon.NextPointGain;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;
import com.mahghuuuls.yourlevelingsystem.network.AltarActionMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarApplyMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarEditMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarViewMessage;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import com.mahghuuuls.yourlevelingsystem.network.RulesSyncMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The functional altar screen. The points page shows the Builds list, each attribute with its
 * points in the staged base and the points staged on top, and offers Apply and Reset. The presets
 * page lists the saved presets and offers Review build, Save, Rename, Replace and Delete. It shows
 * what the server sends and sends intent only; the server decides every outcome. During a respec
 * cooldown, Reset is unavailable and Apply waits when a respec is staged; the cooldown time counts
 * down from the server's last view for display only. Escape closes the screen, which discards the
 * staged build on the server. Every button has hover text that says what it does and, when it is
 * unavailable, why. Vanilla look.
 */
public final class AltarScreen extends GuiContainer {

    /** True while the sheet replaces this screen, so the altar view is kept for the return. */
    private boolean openingSheet;
    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/demo_background.png");
    static final int ROWS_PER_PAGE = 5;
    /** Points page: the Builds list | divider | the attributes, under a heading row, above one footer row. */
    private static final int BODY_TOP = 20;
    /** The presets page's list rows. */
    private static final int ROW_HEIGHT = 20;
    /** The points page's attribute rows: no heading, 16 high, scrolled. */
    private static final int ROW_TOP = 24;
    private static final int ATTR_ROW = 16;
    private static final int ATTR_VISIBLE = 8;
    private static final int NAME_X = 90;
    /** The points column's right edge: the values are right-aligned to it. */
    private static final int VALUE_RIGHT = 208;
    /** Room kept for the widest value ("10 → 12") left of {@link #VALUE_RIGHT}. */
    private static final int VALUE_ROOM = 40;
    private static final int MINUS_X = 212;
    private static final int PLUS_X = 228;
    private static final int SMALL = 14;
    private static final int STATUS_Y = 160;
    private static final int BUTTONS_Y = 176;
    private static final int BUTTONS_Y2 = 176;
    private static final int BUILDS_X = 6;
    private static final int BUILDS_WIDTH = 74;
    private static final int BUILD_ROW = 12;
    private static final int BUILDS_VISIBLE = 10;
    private static final int DIVIDER_X = 84;
    private static final int MANAGE_Y = 150;
    private static final int MARK_SIZE = 4;
    /** Shift with + or −: up to this many points at once. */
    private static final int SHIFT_POINTS = 5;
    /** The vanilla panel texture's height; the panel is stretched by repeating a plain middle band. */
    private static final int TEXTURE_HEIGHT = 166;
    private static final int TEXTURE_BOTTOM = 36;
    /** The stat preview panel right of the altar panel. */
    private static final int PREVIEW_GAP = 4;
    private static final int PREVIEW_WIDTH = 170;
    private static final int PREVIEW_LINE = 10;

    private static final int APPLY = 1;
    private static final int PREVIOUS = 3;
    private static final int NEXT = 4;
    private static final int RESET = 5;
    private static final int PRESETS = 8;
    private static final int BACK = 14;
    private static final int PREVIEW_UP = 15;
    private static final int PREVIEW_DOWN = 16;
    private static final int PREVIEW_TOGGLE = 17;
    private static final int SAVE_NEW = 18;
    private static final int REVIEW = 19;
    private static final int MORE = 20;
    private static final int MENU_RENAME = 21;
    private static final int MENU_REPLACE = 22;
    private static final int MENU_DELETE = 23;
    private static final int PROMPT_OK = 24;
    private static final int PROMPT_CANCEL = 25;
    private static final int BUILDS_UP = 26;
    private static final int BUILDS_DOWN = 27;
    private static final int ATTR_UP = 28;
    private static final int ATTR_DOWN = 29;
    /** The presets page: the list heading with Save current build, the first row, and the status line. */
    private static final int LIST_HEAD_Y = 30;
    private static final int LIST_TOP = 54;
    private static final int PRESET_STATUS_Y = 160;
    /** The name prompt's size; it opens over the altar panel. */
    private static final int PROMPT_WIDTH = 200;
    private static final int PROMPT_HEIGHT = 74;
    /** The room the details title leaves for its scroll arrows. */
    private static final int ARROWS_WIDTH = 34;
    private static final int ADD = 100;
    private static final int REMOVE = 200;
    private static final int PRESET_ROW = 300;

    private final GuiButton[] addButtons = new GuiButton[ATTR_VISIBLE];
    private final GuiButton[] removeButtons = new GuiButton[ATTR_VISIBLE];
    private final PresetButton[] presetButtons = new PresetButton[ROWS_PER_PAGE];
    private GuiButton applyButton;
    private GuiButton previewUpButton;
    private GuiButton previewDownButton;
    private GuiButton previewToggleButton;
    /** The screen is too narrow for the preview beside the altar panel; it shows in the rows' place. */
    private boolean compact;
    /** In compact mode: the preview is shown in place of the attribute rows. */
    private boolean previewShown;
    private GuiButton resetButton;
    private GuiButton presetsButton;
    private GuiButton buildsUpButton;
    private GuiButton buildsDownButton;
    /** The first row the Builds list shows; scrolling only browses. */
    private int buildScroll;
    private GuiButton attrUpButton;
    private GuiButton attrDownButton;
    /** The first attribute row the points page shows. */
    private int attrScroll;
    /** The last altar view checked for a successful Apply, so its sound plays once. */
    private AltarViewMessage soundedView;
    /** The Builds row a click asked for while edits would be lost; the discard prompt decides. */
    private int pendingBuild = -1;
    /** Where the level and the unspent points are drawn, for their hover text (left, top, right, bottom). */
    private final int[] levelArea = new int[4];
    private final int[] pointsArea = new int[4];
    private GuiButton saveNewButton;
    private GuiButton reviewButton;
    private GuiButton moreButton;
    private GuiButton backButton;
    private GuiButton previousButton;
    private GuiButton nextButton;
    /** The Preset actions menu under the ⋯ button. Drawn and clicked apart from the other buttons, so it covers them. */
    private boolean menuOpen;
    private final List<GuiButton> menuButtons = new ArrayList<GuiButton>();
    /** The name prompt of Save current build and Rename; NONE when it is closed. */
    private Prompt prompt = Prompt.NONE;
    private GuiTextField promptField;
    private GuiButton promptOk;
    private GuiButton promptCancel;
    private boolean presetsPage;
    /** The page a button asked for, shown once the click is handled; null when none. */
    private Boolean pendingPage;
    /** The selection a click asked for, set once the click is handled; null when none. */
    private String pendingSelect;
    private String selected = "";
    /** After a save or rename: the preset to select once the server answers, and the one to keep if it refused. */
    private String selectAfter;
    private String selectFallback;
    /** What the last preset request does, named, for the status line; null after any other request. */
    private String presetFeedback;
    private int page;
    /** The first stat the preview panel shows; the mouse wheel over the panel moves it. */
    private int previewScroll;
    /** Whether the last drawn preview left stats below the panel's bottom. */
    private boolean previewMoreBelow;
    /** The drawn preview entries, {x, y, width, height} relative to the panel, and their hover text. */
    private final List<int[]> previewAreas = new ArrayList<int[]>();
    private final List<List<String>> previewHovers = new ArrayList<List<String>>();
    /** The altar view whose status line was shown before a page switch; its message is not shown again. */
    private AltarViewMessage hiddenStatusView;

    AltarScreen() {
        super(new ScreenContainer());
        xSize = 248;
        ySize = 200;
    }

    @Override
    public void initGui() {
        super.initGui();
        // Centre the altar panel and the preview panel together. On a screen too narrow for both
        // (a 320-wide screen), centre the altar panel alone; the preview then opens in the rows' place.
        compact = width < xSize + PREVIEW_GAP + PREVIEW_WIDTH;
        guiLeft = Math.max(0, (width - (compact ? xSize : xSize + PREVIEW_GAP + PREVIEW_WIDTH)) / 2);
        Keyboard.enableRepeatEvents(true);
        buttonList.clear();
        for (int i = 0; i < ATTR_VISIBLE; i++) {
            int y = guiTop + ROW_TOP + i * ATTR_ROW + (ATTR_ROW - SMALL) / 2;
            removeButtons[i] = addButton(new SymbolButton(REMOVE + i, guiLeft + MINUS_X, y, SMALL, SMALL, SymbolButton.Symbol.MINUS));
            addButtons[i] = addButton(new SymbolButton(ADD + i, guiLeft + PLUS_X, y, SMALL, SMALL, SymbolButton.Symbol.PLUS));
        }
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            presetButtons[i] = addButton(new PresetButton(PRESET_ROW + i, guiLeft + 8, guiTop + LIST_TOP + i * ROW_HEIGHT, xSize - 16));
        }
        // The attribute rows scroll: these arrows sit in the footer under the − and + columns.
        attrUpButton = addButton(new SymbolButton(ATTR_UP, guiLeft + MINUS_X, guiTop + BUTTONS_Y + 3, SMALL, SMALL, SymbolButton.Symbol.UP));
        attrDownButton = addButton(new SymbolButton(ATTR_DOWN, guiLeft + PLUS_X, guiTop + BUTTONS_Y + 3, SMALL, SMALL, SymbolButton.Symbol.DOWN));
        // One footer row. Apply is wider: during the cooldown it shows the time left ("Apply in 29:59").
        // Escape closes the altar, as in vanilla, so there is no Cancel button.
        applyButton = addButton(new GuiButton(APPLY, guiLeft + 8, guiTop + BUTTONS_Y, 76, 20, I18n.format("gui.yourlevelingsystem.altar.apply")));
        // Reset is an icon; its hover names it.
        resetButton = addButton(new SymbolButton(RESET, guiLeft + 88, guiTop + BUTTONS_Y, 20, 20, SymbolButton.Symbol.RESET));
        // Manage... under the Builds list opens the presets page.
        presetsButton = addButton(new GuiButton(PRESETS, guiLeft + BUILDS_X, guiTop + MANAGE_Y, BUILDS_WIDTH, 20, I18n.format("gui.yourlevelingsystem.altar.manage")));
        // With more builds than fit, the arrows stand at the list's right edge, at its top and bottom.
        buildsUpButton = addButton(new SymbolButton(BUILDS_UP, guiLeft + BUILDS_X + BUILDS_WIDTH - SMALL, guiTop + ROW_TOP, SMALL, SMALL, SymbolButton.Symbol.UP));
        buildsDownButton = addButton(new SymbolButton(BUILDS_DOWN, guiLeft + BUILDS_X + BUILDS_WIDTH - SMALL,
                guiTop + ROW_TOP + BUILDS_VISIBLE * BUILD_ROW - SMALL, SMALL, SMALL, SymbolButton.Symbol.DOWN));
        String saveLabel = I18n.format("gui.yourlevelingsystem.altar.save_new");
        int saveWidth = fontRenderer.getStringWidth(saveLabel) + 12;
        saveNewButton = addButton(new GuiButton(SAVE_NEW, guiLeft + xSize - 8 - saveWidth, guiTop + LIST_HEAD_Y, saveWidth, 20, saveLabel));
        backButton = addButton(new GuiButton(BACK, guiLeft + 8, guiTop + BUTTONS_Y2, 56, 20, I18n.format("gui.yourlevelingsystem.altar.back")));
        // Placed in updateButtons: the details panel is beside the altar, or in the list's place.
        reviewButton = addButton(new GuiButton(REVIEW, 0, 0, previewWidth() - 10, 20, I18n.format("gui.yourlevelingsystem.altar.review")));
        moreButton = addButton(new SymbolButton(MORE, 0, 0, 14, 14, SymbolButton.Symbol.MORE));
        previousButton = addButton(new SymbolButton(PREVIOUS, guiLeft + 196, guiTop + BODY_TOP, 20, 20, SymbolButton.Symbol.LEFT));
        nextButton = addButton(new SymbolButton(NEXT, guiLeft + 220, guiTop + BODY_TOP, 20, 20, SymbolButton.Symbol.RIGHT));
        int previewRight = guiLeft + previewLeft() + previewWidth();
        previewUpButton = addButton(new SymbolButton(PREVIEW_UP, previewRight - 32, guiTop + previewTop() + 2, 14, 14, SymbolButton.Symbol.UP));
        previewDownButton = addButton(new SymbolButton(PREVIEW_DOWN, previewRight - 16, guiTop + previewTop() + 2, 14, 14, SymbolButton.Symbol.DOWN));
        // Compact mode: Preview / Points sits in the footer, right of Reset.
        previewToggleButton = addButton(new GuiButton(PREVIEW_TOGGLE, guiLeft + 112, guiTop + BUTTONS_Y, 52, 20, ""));
        previewUpButton.visible = false;
        previewDownButton.visible = false;
        menuButtons.clear();
        String[] menuKeys = {"rename", "replace", "delete"};
        int menuWidth = 0;
        for (String key : menuKeys) {
            menuWidth = Math.max(menuWidth, fontRenderer.getStringWidth(I18n.format("gui.yourlevelingsystem.altar." + key)) + 16);
        }
        for (int i = 0; i < menuKeys.length; i++) {
            menuButtons.add(new GuiButton(MENU_RENAME + i, 0, 0, menuWidth, 20, I18n.format("gui.yourlevelingsystem.altar." + menuKeys[i])));
        }
        int promptLeft = guiLeft + (xSize - PROMPT_WIDTH) / 2;
        int promptTop = guiTop + 60;
        String text = promptField == null ? "" : promptField.getText();
        promptField = new GuiTextField(0, fontRenderer, promptLeft + 10, promptTop + 22, PROMPT_WIDTH - 20, 18);
        promptField.setMaxStringLength(PresetList.NAME_MAX_LENGTH);
        promptField.setText(text);
        promptField.setFocused(true);
        promptOk = new GuiButton(PROMPT_OK, promptLeft + 10, promptTop + 46, 86, 20, "");
        promptCancel = new GuiButton(PROMPT_CANCEL, promptLeft + PROMPT_WIDTH - 96, promptTop + 46, 86, 20,
                I18n.format("gui.yourlevelingsystem.altar.cancel"));
        updateButtons();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        promptField.updateCursorCounter();
        AltarViewMessage view = ClientState.altarView();
        if (view != null && view != soundedView) {
            soundedView = view;
            if (view.event() == AltarViewMessage.Event.APPLIED && view.result() == BuildCheck.OK) {
                mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0F));
            }
        }
        updateButtons();
    }

    private void updateButtons() {
        AltarViewMessage view = ClientState.altarView();
        resolveSelection(view);
        boolean build = !presetsPage;
        int attributes = view == null ? 0 : view.rows().size();
        attrScroll = Math.max(0, Math.min(attrScroll, attributes - ATTR_VISIBLE));
        for (int i = 0; i < ATTR_VISIBLE; i++) {
            int index = attrScroll + i;
            AltarViewMessage.Row row = build && index < attributes && !rowsHidden() ? view.rows().get(index) : null;
            addButtons[i].visible = row != null && row.known();
            removeButtons[i].visible = row != null && row.known();
            if (row != null) {
                addButtons[i].enabled = view.unspent() > 0;
                removeButtons[i].enabled = row.staged() > 0;
            }
        }
        attrUpButton.visible = build && !rowsHidden() && attributes > ATTR_VISIBLE;
        attrDownButton.visible = attrUpButton.visible;
        attrUpButton.enabled = attrScroll > 0;
        attrDownButton.enabled = attrScroll < attributes - ATTR_VISIBLE;
        int count = view == null || !presetsPage ? 0 : view.presets().size();
        int pages = pageCount(count);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            int index = page * ROWS_PER_PAGE + i;
            boolean present = index < count;
            presetButtons[i].visible = presetsPage && present && !listHidden();
            if (presetsPage && present) {
                AltarViewMessage.PresetRow preset = view.presets().get(index);
                presetButtons[i].selected = preset.name().equals(selected);
                presetButtons[i].displayString = presetLabel(preset, presetButtons[i].width - 12);
                // A preset that cannot be loaded now has a red label; the details say why.
                presetButtons[i].packedFGColour = preset.fit() == BuildCheck.OK ? 0 : 0xFF8080;
            }
        }
        boolean viewKnown = view != null;
        boolean selectedPresent = viewKnown && hasPreset(view, selected);

        applyButton.visible = build;
        resetButton.visible = build;
        presetsButton.visible = build;
        int builds = viewKnown ? view.presets().size() + 1 : 1;
        buildScroll = Math.max(0, Math.min(buildScroll, builds - BUILDS_VISIBLE));
        buildsUpButton.visible = build && builds > BUILDS_VISIBLE;
        buildsDownButton.visible = buildsUpButton.visible;
        buildsUpButton.enabled = buildScroll > 0;
        buildsDownButton.enabled = buildScroll < builds - BUILDS_VISIBLE;
        // Something to apply only when the staged build differs from the applied one: a preset
        // equal to the applied build stages nothing.
        boolean changes = viewKnown && differs(view);
        // A staged respec (reset or preset) waits for the cooldown; new points can be applied at any time.
        boolean respecWaits = changes && respecWaits(view);
        applyButton.enabled = changes && !respecWaits;
        applyButton.displayString = applyLabel(view, respecWaits);
        // Nothing to respec with no points allocated; the server refuses a respec during the cooldown.
        resetButton.enabled = viewKnown && appliedTotal(view) > 0 && respecStatus(view).kind != RespecStatus.Kind.COOLDOWN;
        presetsButton.enabled = viewKnown;

        saveNewButton.visible = presetsPage && !listHidden();
        saveNewButton.enabled = viewKnown && view.presets().size() < view.maxPresets();
        backButton.visible = presetsPage;
        // The preset's own controls show only with a selection, in its details panel.
        reviewButton.visible = presetsPage && selectedPresent && previewVisible();
        moreButton.visible = reviewButton.visible;
        reviewButton.x = guiLeft + previewLeft() + 5;
        reviewButton.y = guiTop + previewBottom() - 24;
        if (moreButton.visible) {
            moreButton.x = guiLeft + previewLeft() + 5 + fontRenderer.getStringWidth(detailsTitle(view)) + 4;
            moreButton.y = guiTop + previewTop() + 3;
        } else {
            menuOpen = false;
        }
        int menuLeft = Math.min(moreButton.x, guiLeft + previewLeft() + previewWidth() - 4 - menuButtons.get(0).width);
        for (int i = 0; i < menuButtons.size(); i++) {
            menuButtons.get(i).x = menuLeft;
            menuButtons.get(i).y = moreButton.y + moreButton.height + 2 + i * 20;
        }
        promptOk.displayString = I18n.format(prompt == Prompt.RENAME ? "gui.yourlevelingsystem.altar.rename"
                : prompt == Prompt.DISCARD ? "gui.yourlevelingsystem.altar.discard" : "gui.yourlevelingsystem.altar.save");
        promptCancel.displayString = I18n.format(prompt == Prompt.DISCARD
                ? "gui.yourlevelingsystem.altar.keep_editing" : "gui.yourlevelingsystem.altar.cancel");
        promptOk.enabled = prompt == Prompt.DISCARD || !promptField.getText().trim().isEmpty();
        reviewButton.width = previewWidth() - 10;

        // The arrows show only when the preview does not fit; the mouse wheel over the panel does the same.
        boolean scrolls = previewVisible() && (previewScroll > 0 || previewMoreBelow);
        previewUpButton.y = guiTop + previewTop() + 2;
        previewDownButton.y = previewUpButton.y;
        previewUpButton.visible = scrolls;
        previewDownButton.visible = scrolls;
        previewUpButton.enabled = previewScroll > 0;
        previewDownButton.enabled = previewMoreBelow;

        previewToggleButton.visible = compact && build;
        previewToggleButton.displayString = I18n.format(previewShown
                ? "gui.yourlevelingsystem.altar.points" : "gui.yourlevelingsystem.altar.preview");

        // The presets list pages; the arrows sit on the Back row.
        previousButton.visible = presetsPage && pages > 1 && !listHidden();
        nextButton.visible = previousButton.visible;
        previousButton.y = guiTop + BUTTONS_Y2;
        nextButton.y = previousButton.y;
        previousButton.enabled = page > 0;
        nextButton.enabled = page < pages - 1;
    }

    /** After a save or rename, selects the preset the server now has; drops a selection that is gone. */
    private void resolveSelection(AltarViewMessage view) {
        if (view == null) {
            return;
        }
        if (selectAfter != null && view.event() == AltarViewMessage.Event.PRESETS_CHANGED) {
            selected = hasPreset(view, selectAfter) ? selectAfter : selectFallback;
            selectAfter = null;
            selectFallback = null;
        }
        if (!hasPreset(view, selected)) {
            selected = "";
        }
    }

    /** Whether the staged build differs from the applied one in any attribute. */
    private static boolean differs(AltarViewMessage view) {
        for (AltarViewMessage.Row row : view.rows()) {
            if (row.result() != row.current()) {
                return true;
            }
        }
        return false;
    }

    /** The Builds row the staged build comes from: 0 for Current build, then the presets in order. */
    private static int selectedBuild(AltarViewMessage view) {
        if (view.baseKind() == StagedBuild.BaseKind.PRESET) {
            for (int i = 0; i < view.presets().size(); i++) {
                if (view.presets().get(i).name().equals(view.presetName())) {
                    return i + 1;
                }
            }
        }
        return 0;
    }

    /** Hand edits on top of the selected build: added points, or a staged reset. Switching rows drops them. */
    private static boolean edited(AltarViewMessage view) {
        return staged(view) || view.baseKind() == StagedBuild.BaseKind.RESET;
    }

    /** The Builds row under the pointer, or -1. */
    private int buildAt(AltarViewMessage view, int mouseX, int mouseY) {
        int x = mouseX - guiLeft - BUILDS_X;
        int y = mouseY - guiTop - ROW_TOP;
        if (view == null || presetsPage || x < 0 || x >= buildRowWidth() || y < 0 || y >= BUILDS_VISIBLE * BUILD_ROW) {
            return -1;
        }
        int index = buildScroll + y / BUILD_ROW;
        return index <= view.presets().size() ? index : -1;
    }

    /** A Builds row clicked: stages it, or asks first when hand edits would be lost. */
    private void chooseBuild(AltarViewMessage view, int index) {
        if (index == selectedBuild(view) && !edited(view)) {
            return;
        }
        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        if (edited(view)) {
            pendingBuild = index;
            prompt = Prompt.DISCARD;
            return;
        }
        switchBuild(view, index);
    }

    /** Stages the row's build on this page: Current build drops the staged changes, a preset stages its points. */
    private void switchBuild(AltarViewMessage view, int index) {
        presetFeedback = null;
        if (index == 0) {
            edit(AltarEditMessage.Action.CLEAR_STAGED, "");
        } else if (index <= view.presets().size()) {
            edit(AltarEditMessage.Action.STAGE_PRESET, view.presets().get(index - 1).name());
        }
        previewScroll = 0;
    }

    /** The Builds rows' width: narrower when the scroll arrows stand at the list's right edge. */
    private int buildRowWidth() {
        return buildsUpButton != null && buildsUpButton.visible ? BUILDS_WIDTH - SMALL - 2 : BUILDS_WIDTH;
    }

    /** The Builds list: the rows with the selected one highlighted, and the divider. "Current build" names the list. */
    private void drawBuilds(AltarViewMessage view, int mouseX, int mouseY) {
        Gui.drawRect(DIVIDER_X, BODY_TOP, DIVIDER_X + 1, BUTTONS_Y - 4, 0xFF8B8B8B);
        int rowWidth = buildRowWidth();
        int selectedRow = selectedBuild(view);
        boolean edited = edited(view);
        int hovered = prompt == Prompt.NONE && !menuOpen ? buildAt(view, mouseX, mouseY) : -1;
        for (int i = 0; i < BUILDS_VISIBLE; i++) {
            int index = buildScroll + i;
            if (index > view.presets().size()) {
                break;
            }
            int top = ROW_TOP + i * BUILD_ROW;
            boolean selected = index == selectedRow;
            if (selected) {
                Gui.drawRect(BUILDS_X, top, BUILDS_X + rowWidth, top + BUILD_ROW, 0xFF4A5A8A);
            } else if (index == hovered) {
                Gui.drawRect(BUILDS_X, top, BUILDS_X + rowWidth, top + BUILD_ROW, 0x30000000);
            }
            // Only a preset gets the modified mark, a drawn dot at the row's right end: Current build
            // with new points is still the current build. (The font draws "*" like a small x.)
            boolean marked = selected && edited && index > 0;
            String name = index == 0 ? I18n.format("gui.yourlevelingsystem.altar.current_build") : view.presets().get(index - 1).name();
            String label = shorten(name, rowWidth - 6 - (marked ? MARK_SIZE + 3 : 0));
            if (marked) {
                int markLeft = BUILDS_X + rowWidth - 3 - MARK_SIZE;
                int markTop = top + (BUILD_ROW - MARK_SIZE) / 2;
                Gui.drawRect(markLeft, markTop, markLeft + MARK_SIZE, markTop + MARK_SIZE, 0xFFFFFFFF);
            }
            boolean fits = index == 0 || view.presets().get(index - 1).fit() == BuildCheck.OK;
            int color = selected ? 0xFFFFFF : fits ? 0x404040 : 0xA02020;
            fontRenderer.drawString(label, BUILDS_X + 3, top + 2, color);
        }
    }

    /** The hover text of a Builds row: what clicking it does, and the modified mark. */
    private List<String> buildHover(AltarViewMessage view, int index) {
        boolean marked = index > 0 && index == selectedBuild(view) && edited(view);
        String modified = marked ? " " + text("build.modified") : "";
        if (index == 0) {
            return HoverText.of(fontRenderer, I18n.format("gui.yourlevelingsystem.altar.current_build"),
                    text("current_build.detail") + modified, null);
        }
        AltarViewMessage.PresetRow preset = view.presets().get(index - 1);
        return HoverText.of(fontRenderer, preset.name(),
                I18n.format("gui.yourlevelingsystem.hover.build.detail", preset.points()) + modified, null);
    }

    /** A staged reset or preset load waits while the respec cooldown runs. */
    private static boolean respecWaits(AltarViewMessage view) {
        return view != null && view.baseKind() != StagedBuild.BaseKind.APPLIED
                && respecStatus(view).kind == RespecStatus.Kind.COOLDOWN;
    }

    /** "Apply", or "Apply in 0:23" while a staged respec waits for the cooldown, if that fits the button. */
    private String applyLabel(AltarViewMessage view, boolean waits) {
        String apply = I18n.format("gui.yourlevelingsystem.altar.apply");
        if (!waits) {
            return apply;
        }
        String timed = I18n.format("gui.yourlevelingsystem.altar.apply_in", clock(respecStatus(view).ticks));
        return fontRenderer.getStringWidth(timed) <= applyButton.width - 8 ? timed : apply;
    }

    /** "Melee build · 4 pts", the name shortened with "..." so the points always show. */
    private String presetLabel(AltarViewMessage.PresetRow preset, int width) {
        String key = preset.points() == 1 ? "gui.yourlevelingsystem.altar.preset_row_one" : "gui.yourlevelingsystem.altar.preset_row";
        String suffix = I18n.format(key, "", preset.points());
        return I18n.format(key, shorten(preset.name(), width - fontRenderer.getStringWidth(suffix)), preset.points());
    }

    /** The text cut to the width, ending in "..." when it was cut. */
    private String shorten(String text, int width) {
        if (fontRenderer.getStringWidth(text) <= width) {
            return text;
        }
        return fontRenderer.trimStringToWidth(text, Math.max(0, width - fontRenderer.getStringWidth("..."))) + "...";
    }

    /** The details panel's title: the selected preset's name, cut to leave room for ⋯ and the scroll arrows. */
    private String detailsTitle(AltarViewMessage view) {
        if (view == null || !hasPreset(view, selected)) {
            return I18n.format("gui.yourlevelingsystem.altar.details.title");
        }
        return shorten(selected, previewWidth() - 10 - 18 - ARROWS_WIDTH);
    }

    private static AltarViewMessage.PresetRow presetNamed(AltarViewMessage view, String name) {
        for (AltarViewMessage.PresetRow preset : view.presets()) {
            if (preset.name().equals(name)) {
                return preset;
            }
        }
        return null;
    }

    /** Whether the preview is drawn: beside the panel; in compact mode, when shown or for a selected preset. */
    private boolean previewVisible() {
        if (!compact) {
            return true;
        }
        return presetsPage ? listHidden() : previewShown;
    }

    /** Whether the preset list gives its place to the selected preset's details (compact mode only). */
    private boolean listHidden() {
        AltarViewMessage view = ClientState.altarView();
        return compact && presetsPage && view != null && hasPreset(view, selected);
    }

    /** Whether the attribute rows give their place to the preview (compact mode only). */
    private boolean rowsHidden() {
        return compact && previewShown && !presetsPage;
    }

    /** The preview's left edge, top, width and bottom, relative to the altar panel. */
    private int previewLeft() {
        return !compact ? xSize + PREVIEW_GAP : presetsPage ? 4 : DIVIDER_X + 2;
    }

    private int previewTop() {
        return !compact ? 0 : presetsPage ? LIST_HEAD_Y - 2 : ROW_TOP - 2;
    }

    private int previewWidth() {
        return !compact ? PREVIEW_WIDTH : presetsPage ? xSize - 8 : xSize - 8 - DIVIDER_X - 2 + 4;
    }

    private static int appliedTotal(AltarViewMessage view) {
        int total = 0;
        for (AltarViewMessage.Row row : view.rows()) {
            total += row.current();
        }
        return total;
    }

    static boolean staged(AltarViewMessage view) {
        for (AltarViewMessage.Row row : view.rows()) {
            if (row.staged() > 0) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasPreset(AltarViewMessage view, String name) {
        for (AltarViewMessage.PresetRow preset : view.presets()) {
            if (preset.name().equals(name)) {
                return true;
            }
        }
        return false;
    }

    private static int pageCount(int rows) {
        return Math.max(1, (rows + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        AltarViewMessage view = ClientState.altarView();
        if (sendsRequest(button.id)) {
            presetFeedback = null;
        }
        switch (button.id) {
            case APPLY:
                YlsNetwork.CHANNEL.sendToServer(new AltarApplyMessage());
                break;
            case PREVIOUS:
                page = Math.max(0, page - 1);
                break;
            case BUILDS_UP:
                buildScroll = Math.max(0, buildScroll - 1);
                break;
            case BUILDS_DOWN:
                buildScroll++;
                break;
            case ATTR_UP:
                attrScroll = Math.max(0, attrScroll - 1);
                break;
            case ATTR_DOWN:
                attrScroll++;
                break;
            case PREVIEW_UP:
                previewScroll = Math.max(0, previewScroll - 1);
                break;
            case PREVIEW_DOWN:
                if (previewMoreBelow) {
                    previewScroll++;
                }
                break;
            case PREVIEW_TOGGLE:
                previewShown = !previewShown;
                updateButtons();
                break;
            case NEXT:
                page++;
                break;
            case RESET:
                edit(AltarEditMessage.Action.STAGE_RESET, "");
                break;
            case PRESETS:
                showPresets(true);
                break;
            case BACK:
                // In compact mode the details are in the list's place: Back goes to the list first.
                if (listHidden()) {
                    pendingSelect = "";
                } else {
                    showPresets(false);
                }
                break;
            case SAVE_NEW:
                openPrompt(Prompt.SAVE, "");
                break;
            case REVIEW:
                // Staging only: the applied build stays until Apply on the points page.
                edit(AltarEditMessage.Action.STAGE_PRESET, selected);
                showPresets(false);
                break;
            case MORE:
                menuOpen = true;
                break;
            default:
                rowButton(view, button.id);
                break;
        }
        updateButtons();
    }

    private void rowButton(AltarViewMessage view, int id) {
        if (view == null) {
            return;
        }
        if (id >= ADD && id < ADD + ATTR_VISIBLE) {
            attributeEdit(view, AltarEditMessage.Action.ADD_POINT, id - ADD);
        } else if (id >= REMOVE && id < REMOVE + ATTR_VISIBLE) {
            attributeEdit(view, AltarEditMessage.Action.REMOVE_POINT, id - REMOVE);
        } else if (id >= PRESET_ROW && id < PRESET_ROW + ROWS_PER_PAGE) {
            int index = page * ROWS_PER_PAGE + id - PRESET_ROW;
            if (index < view.presets().size()) {
                pendingSelect = view.presets().get(index).name();
            }
        }
    }

    /**
     * Asks for a page. Vanilla offers one click to every button under the pointer, so the page
     * changes only after the click: a button of the new page at the same place is not pressed too.
     */
    private void showPresets(boolean show) {
        pendingPage = show;
    }

    private void openPrompt(Prompt kind, String text) {
        prompt = kind;
        promptField.setText(text);
        promptField.setCursorPositionEnd();
        promptField.setFocused(true);
    }

    /** Sends the prompt's save or rename, and remembers what to report and select. */
    private void confirmPrompt() {
        if (prompt == Prompt.DISCARD) {
            AltarViewMessage view = ClientState.altarView();
            if (view != null && pendingBuild >= 0) {
                switchBuild(view, pendingBuild);
            }
            pendingBuild = -1;
            prompt = Prompt.NONE;
            return;
        }
        String name = promptField.getText().trim();
        if (name.isEmpty()) {
            return;
        }
        selectAfter = name;
        selectFallback = selected;
        if (prompt == Prompt.RENAME) {
            presetFeedback = I18n.format("gui.yourlevelingsystem.altar.renamed", shorten(selected, 80), shorten(name, 80));
            act(AltarActionMessage.Action.PRESET_RENAME, selected, name);
        } else {
            presetFeedback = I18n.format("gui.yourlevelingsystem.altar.saved", shorten(name, 160));
            act(AltarActionMessage.Action.PRESET_SAVE, name, "");
        }
        prompt = Prompt.NONE;
    }

    private void menuAction(int id) {
        menuOpen = false;
        switch (id) {
            case MENU_RENAME:
                openPrompt(Prompt.RENAME, selected);
                break;
            case MENU_REPLACE:
                presetFeedback = I18n.format("gui.yourlevelingsystem.altar.replaced", shorten(selected, 70));
                act(AltarActionMessage.Action.PRESET_OVERWRITE, selected, "");
                break;
            case MENU_DELETE:
                presetFeedback = I18n.format("gui.yourlevelingsystem.altar.deleted", shorten(selected, 160));
                act(AltarActionMessage.Action.PRESET_DELETE, selected, "");
                break;
            default:
                break;
        }
    }

    /** One point, or with Shift up to {@link #SHIFT_POINTS}, as far as the unspent or staged points allow. */
    private void attributeEdit(AltarViewMessage view, AltarEditMessage.Action action, int slot) {
        int index = attrScroll + slot;
        if (index >= view.rows().size()) {
            return;
        }
        AltarViewMessage.Row row = view.rows().get(index);
        int limit = action == AltarEditMessage.Action.ADD_POINT ? view.unspent() : row.staged();
        int times = Math.max(1, Math.min(isShiftKeyDown() ? SHIFT_POINTS : 1, limit));
        for (int i = 0; i < times; i++) {
            edit(action, row.id());
        }
    }

    /** Whether a button sends a request to the server; page, scroll and view buttons do not. */
    private static boolean sendsRequest(int id) {
        return id != PREVIOUS && id != NEXT && id != PREVIEW_UP && id != PREVIEW_DOWN
                && id != PREVIEW_TOGGLE && id != PRESETS && id != BACK && id != SAVE_NEW && id != MORE
                && id != BUILDS_UP && id != BUILDS_DOWN && id != ATTR_UP && id != ATTR_DOWN
                && !(id >= PRESET_ROW && id < PRESET_ROW + ROWS_PER_PAGE);
    }

    private static void edit(AltarEditMessage.Action action, String target) {
        YlsNetwork.CHANNEL.sendToServer(new AltarEditMessage(action, target));
    }

    private static void act(AltarActionMessage.Action action, String name, String newName) {
        YlsNetwork.CHANNEL.sendToServer(new AltarActionMessage(action, name, newName));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (prompt != Prompt.NONE) {
            // Escape closes the prompt, not the altar; Enter confirms.
            if (keyCode == Keyboard.KEY_ESCAPE) {
                prompt = Prompt.NONE;
            } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                confirmPrompt();
            } else if (prompt != Prompt.DISCARD) {
                promptField.textboxKeyTyped(typedChar, keyCode);
            }
            updateButtons();
            return;
        }
        if (menuOpen && keyCode == Keyboard.KEY_ESCAPE) {
            menuOpen = false;
            return;
        }
        if (ClientState.SHEET_KEY.isActiveAndMatches(keyCode)) {
            // The sheet opens over the altar and returns to it; the altar session and its staged
            // build stay on the server, and the sheet shows the applied build only.
            openingSheet = true;
            SheetScreen.open(this);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        int mouseX = Mouse.getEventX() * width / mc.displayWidth;
        if (!presetsPage && mouseX >= guiLeft + BUILDS_X && mouseX < guiLeft + BUILDS_X + BUILDS_WIDTH) {
            buildScroll += wheel > 0 ? -1 : 1;
            updateButtons();
            return;
        }
        if (!presetsPage && !rowsHidden() && mouseX >= guiLeft + DIVIDER_X && mouseX < guiLeft + xSize) {
            attrScroll += wheel > 0 ? -1 : 1;
            updateButtons();
            return;
        }
        int left = guiLeft + previewLeft();
        if (previewVisible() && mouseX >= left && mouseX < left + previewWidth()) {
            if (wheel > 0) {
                previewScroll = Math.max(0, previewScroll - 1);
            } else if (previewMoreBelow) {
                previewScroll++;
            }
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        // The prompt and the menu take every click while open, so nothing under them is pressed.
        if (prompt != Prompt.NONE) {
            if (prompt != Prompt.DISCARD) {
                promptField.mouseClicked(mouseX, mouseY, mouseButton);
                promptField.setFocused(true);
            }
            if (mouseButton == 0 && promptOk.mousePressed(mc, mouseX, mouseY)) {
                promptOk.playPressSound(mc.getSoundHandler());
                confirmPrompt();
            } else if (mouseButton == 0 && promptCancel.mousePressed(mc, mouseX, mouseY)) {
                promptCancel.playPressSound(mc.getSoundHandler());
                prompt = Prompt.NONE;
                pendingBuild = -1;
            }
            updateButtons();
            return;
        }
        if (menuOpen) {
            for (GuiButton item : menuButtons) {
                if (mouseButton == 0 && item.mousePressed(mc, mouseX, mouseY)) {
                    item.playPressSound(mc.getSoundHandler());
                    menuAction(item.id);
                    break;
                }
            }
            // A click outside the menu only closes it.
            menuOpen = false;
            updateButtons();
            return;
        }
        AltarViewMessage clickedView = ClientState.altarView();
        int build = mouseButton == 0 ? buildAt(clickedView, mouseX, mouseY) : -1;
        if (build >= 0) {
            chooseBuild(clickedView, build);
            updateButtons();
            return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (pendingPage != null) {
            hiddenStatusView = ClientState.altarView();
            presetsPage = pendingPage;
            pendingPage = null;
            page = 0;
            previewScroll = 0;
            updateButtons();
        }
        if (pendingSelect != null) {
            selected = pendingSelect;
            pendingSelect = null;
            previewScroll = 0;
            updateButtons();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        boolean covered = menuOpen || prompt != Prompt.NONE;
        // Under an open menu or prompt no button lights up.
        super.drawScreen(covered ? -1000 : mouseX, covered ? -1000 : mouseY, partialTicks);
        GlStateManager.disableLighting();
        if (menuOpen) {
            drawMenu(mouseX, mouseY, partialTicks);
            return;
        }
        if (prompt != Prompt.NONE) {
            drawPrompt(mouseX, mouseY, partialTicks);
            return;
        }
        drawDescription(mouseX, mouseY);
        for (GuiButton button : buttonList) {
            if (button.visible && button.isMouseOver()) {
                List<String> lines = hover(button);
                if (lines != null) {
                    drawHoveringText(lines, mouseX, mouseY);
                }
                return;
            }
        }
        AltarViewMessage hoverView = ClientState.altarView();
        if (hoverView != null && inArea(levelArea, mouseX, mouseY)) {
            drawHoveringText(levelHover(hoverView), mouseX, mouseY);
            return;
        }
        if (hoverView != null && inArea(pointsArea, mouseX, mouseY)) {
            drawHoveringText(pointsHover(hoverView), mouseX, mouseY);
            return;
        }
        int build = buildAt(hoverView, mouseX, mouseY);
        if (build >= 0) {
            drawHoveringText(buildHover(hoverView, build), mouseX, mouseY);
            return;
        }
        for (int i = 0; i < previewAreas.size(); i++) {
            int[] area = previewAreas.get(i);
            int x = mouseX - guiLeft - area[0];
            int y = mouseY - guiTop - area[1];
            if (x >= 0 && x < area[2] && y >= 0 && y < area[3] && previewHovers.get(i) != null) {
                drawHoveringText(previewHovers.get(i), mouseX, mouseY);
                return;
            }
        }
    }

    /** The Preset actions menu: labelled buttons on a dark backing, over everything else. */
    private void drawMenu(int mouseX, int mouseY, float partialTicks) {
        GuiButton first = menuButtons.get(0);
        GuiButton last = menuButtons.get(menuButtons.size() - 1);
        Gui.drawRect(first.x - 2, first.y - 2, first.x + first.width + 2, last.y + last.height + 2, 0xF0100010);
        for (GuiButton item : menuButtons) {
            item.drawButton(mc, mouseX, mouseY, partialTicks);
        }
    }

    /** The name prompt over a dimmed altar: title, name box with a hint, confirm and Cancel. */
    private void drawPrompt(int mouseX, int mouseY, float partialTicks) {
        Gui.drawRect(0, 0, width, height, 0x80000000);
        int left = guiLeft + (xSize - PROMPT_WIDTH) / 2;
        int top = guiTop + 60;
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(BACKGROUND);
        // The altar panel's texture, cut to the prompt's size at its right and bottom edges.
        drawTexturedModalRect(left, top, 0, 0, PROMPT_WIDTH - 4, PROMPT_HEIGHT - 4);
        drawTexturedModalRect(left + PROMPT_WIDTH - 4, top, 248 - 4, 0, 4, PROMPT_HEIGHT - 4);
        drawTexturedModalRect(left, top + PROMPT_HEIGHT - 4, 0, TEXTURE_HEIGHT - 4, PROMPT_WIDTH - 4, 4);
        drawTexturedModalRect(left + PROMPT_WIDTH - 4, top + PROMPT_HEIGHT - 4, 248 - 4, TEXTURE_HEIGHT - 4, 4, 4);
        String title = I18n.format(prompt == Prompt.RENAME ? "gui.yourlevelingsystem.altar.prompt.rename"
                : prompt == Prompt.DISCARD ? "gui.yourlevelingsystem.altar.prompt.discard" : "gui.yourlevelingsystem.altar.prompt.save");
        fontRenderer.drawString(title, left + 10, top + 9, 0x404040);
        if (prompt == Prompt.DISCARD) {
            AltarViewMessage view = ClientState.altarView();
            int index = view == null ? 0 : selectedBuild(view);
            String name = view == null || index == 0 ? I18n.format("gui.yourlevelingsystem.altar.current_build")
                    : view.presets().get(index - 1).name();
            List<String> lines = fontRenderer.listFormattedStringToWidth(
                    I18n.format("gui.yourlevelingsystem.altar.discard.detail", shorten(name, 80)), PROMPT_WIDTH - 20);
            for (int i = 0; i < lines.size() && i < 2; i++) {
                fontRenderer.drawString(lines.get(i), left + 10, top + 23 + i * 10, 0x404040);
            }
            promptOk.drawButton(mc, mouseX, mouseY, partialTicks);
            promptCancel.drawButton(mc, mouseX, mouseY, partialTicks);
            return;
        }
        promptField.drawTextBox();
        if (promptField.getText().isEmpty()) {
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.name_hint"), promptField.x + 10, promptField.y + 5, 0x707070);
        }
        promptOk.drawButton(mc, mouseX, mouseY, partialTicks);
        promptCancel.drawButton(mc, mouseX, mouseY, partialTicks);
    }

    /** The hover text of a button: what it does and, when it is unavailable, why. */
    private List<String> hover(GuiButton button) {
        AltarViewMessage view = ClientState.altarView();
        int id = button.id;
        boolean off = !button.enabled;
        if (id >= ADD && id < ADD + ATTR_VISIBLE || id >= REMOVE && id < REMOVE + ATTR_VISIBLE) {
            boolean add = id < REMOVE;
            int index = attrScroll + id - (add ? ADD : REMOVE);
            if (view == null || index >= view.rows().size()) {
                return null;
            }
            AltarViewMessage.Row row = view.rows().get(index);
            String name = row.displayName();
            if (!add) {
                List<String> lines = hover("remove", I18n.format("gui.yourlevelingsystem.hover.remove.detail", name), off ? "remove.unavailable" : null);
                lines.add(TextFormatting.GRAY + text("shift.remove"));
                return lines;
            }
            List<String> lines = hover("add", I18n.format("gui.yourlevelingsystem.hover.add.detail", name), null);
            lines.add(TextFormatting.GRAY + text("shift.add"));
            lines.addAll(nextPointLines(view, row.id()));
            if (off) {
                lines.add(TextFormatting.RED + text("add.unavailable"));
            }
            return lines;
        }
        if (id >= PRESET_ROW && id < PRESET_ROW + ROWS_PER_PAGE) {
            int index = page * ROWS_PER_PAGE + id - PRESET_ROW;
            if (view == null || index >= view.presets().size()) {
                return null;
            }
            return hover("select_preset", text("select_preset.detail"), null);
        }
        String title = button.displayString;
        switch (id) {
            case APPLY: {
                String reason = !off ? null : respecWaits(view)
                        ? I18n.format("gui.yourlevelingsystem.hover.reset.cooldown", clock(respecStatus(view).ticks)) : text("nothing_staged");
                return HoverText.of(fontRenderer, I18n.format("gui.yourlevelingsystem.altar.apply"), text("apply.detail"), reason);
            }
            case RESET: {
                title = I18n.format("gui.yourlevelingsystem.altar.reset");
                RespecStatus status = view == null ? null : respecStatus(view);
                String cooldown = status != null && status.kind == RespecStatus.Kind.COOLDOWN
                        ? I18n.format("gui.yourlevelingsystem.hover.reset.cooldown", clock(status.ticks)) : null;
                String reason = cooldown != null ? cooldown : off && view != null ? text("reset.nothing") : null;
                return HoverText.of(fontRenderer, title, text("reset.detail"), reason);
            }
            case PRESETS:
                return HoverText.of(fontRenderer, title, text("presets.detail"), null);
            case PREVIOUS:
                return HoverText.of(fontRenderer, text("previous"), pageText(view), off ? text("first_page") : null);
            case NEXT:
                return HoverText.of(fontRenderer, text("next"), pageText(view), off ? text("last_page") : null);
            case BUILDS_UP:
                return HoverText.of(fontRenderer, text("scroll_up"), text("builds_scroll.detail"), off ? text("nothing_above") : null);
            case BUILDS_DOWN:
                return HoverText.of(fontRenderer, text("scroll_down"), text("builds_scroll.detail"), off ? text("nothing_below") : null);
            case PREVIEW_UP:
                return HoverText.of(fontRenderer, text("scroll_up"), text("scroll.detail"), off ? text("nothing_above") : null);
            case PREVIEW_DOWN:
                return HoverText.of(fontRenderer, text("scroll_down"), text("scroll.detail"), off ? text("nothing_below") : null);
            case PREVIEW_TOGGLE:
                return previewShown
                        ? HoverText.of(fontRenderer, title, text("points.detail"), null)
                        : HoverText.of(fontRenderer, title, text("preview.detail"), null);
            case SAVE_NEW:
                return HoverText.of(fontRenderer, title, text("save_new.detail"), off ? text("presets_full") : null);
            case REVIEW:
                return HoverText.of(fontRenderer, title, text("review.detail"), null);
            case ATTR_UP:
            case ATTR_DOWN:
                return HoverText.of(fontRenderer, text("attributes_scroll"), text("attributes_scroll.detail"), null);
            case MORE:
                return HoverText.of(fontRenderer, text("preset_actions"), text("preset_actions.detail"), null);
            case BACK:
                return HoverText.of(fontRenderer, title, text(listHidden() ? "back_list.detail" : "back.detail"), null);
            default:
                return null;
        }
    }

    /** "Page 1 of 2": the page number lives in the arrows' hover text, so it never covers a button. */
    private String pageText(AltarViewMessage view) {
        int count = view == null ? 0 : presetsPage ? view.presets().size() : view.rows().size();
        return I18n.format("gui.yourlevelingsystem.hover.page", page + 1, pageCount(count));
    }

    private List<String> hover(String key, String detail, String reasonKey) {
        return HoverText.of(fontRenderer, text(key), detail, reasonKey == null ? null : text(reasonKey));
    }

    private static String text(String key) {
        return I18n.format("gui.yourlevelingsystem.hover." + key);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(BACKGROUND);
        int top = TEXTURE_HEIGHT - TEXTURE_BOTTOM;
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, top);
        drawTexturedModalRect(guiLeft, guiTop + top, 0, 30, xSize, ySize - TEXTURE_HEIGHT);
        drawTexturedModalRect(guiLeft, guiTop + ySize - TEXTURE_BOTTOM, 0, top, xSize, TEXTURE_BOTTOM);
        // The preview panel's background goes here, under the buttons, so its scroll arrows stay bright.
        if (previewVisible()) {
            int left = guiLeft + previewLeft();
            Gui.drawRect(left, guiTop + previewTop(), left + previewWidth(), guiTop + previewBottom(), 0xC0101010);
        }
    }

    /** The panel's bottom, relative to the altar's top: the altar panel's height, or above the status line. */
    private int previewBottom() {
        return !compact ? ySize : presetsPage ? PRESET_STATUS_Y - 2 : STATUS_Y - 2;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        AltarViewMessage view = ClientState.altarView();
        if (presetsPage && view != null) {
            // "Build presets", and the saved count beside it in lighter grey.
            String title = I18n.format("gui.yourlevelingsystem.altar.presets_title");
            fontRenderer.drawString(title, 8, 6, 0x404040);
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.preset_total", view.presets().size(), view.maxPresets()),
                    8 + fontRenderer.getStringWidth(title) + 6, 6, 0x808080);
        }
        if (view == null) {
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.waiting"), 8, 18, 0x404040);
            return;
        }
        drawProgress(view);
        if (previewVisible()) {
            drawPreview(view);
        }
        if (presetsPage) {
            if (!listHidden()) {
                drawPresets(view);
            }
        } else {
            drawBuilds(view, mouseX, mouseY);
            if (!rowsHidden()) {
                drawRows(view);
            }
        }
        String status = statusText(view);
        if (status != null && view != hiddenStatusView) {
            boolean ok = view.result() == BuildCheck.OK;
            // The points page's status sits under the attribute rows, beside Manage... .
            int statusX = presetsPage ? 8 : NAME_X;
            fontRenderer.drawString(fontRenderer.trimStringToWidth(status, xSize - 8 - statusX), statusX,
                    presetsPage ? PRESET_STATUS_Y : STATUS_Y, ok ? 0x207020 : 0xA02020);
        }
    }

    private static RespecStatus respecStatus(AltarViewMessage view) {
        PlayerStateMessage state = ClientState.playerState();
        if (state != null) {
            return RespecStatus.of(ClientState.playerStateTicksLeft(state.cooldownTicksLeft()));
        }
        return RespecStatus.of(ClientState.ticksLeft(view.cooldownTicksLeft()));
    }

    /**
     * Points page: "Level 7" at the top left and the unspent points at the top right, each with hover
     * text (the XP; the allocated points). Presets page: level and XP in lighter gray under the title.
     */
    private void drawProgress(AltarViewMessage view) {
        PlayerStateMessage state = ClientState.playerState();
        if (presetsPage) {
            String level;
            if (state == null) {
                level = I18n.format("gui.yourlevelingsystem.altar.level", view.level());
            } else if (state.atCap()) {
                level = I18n.format("gui.yourlevelingsystem.altar.xp_max", view.level());
            } else {
                level = I18n.format("gui.yourlevelingsystem.altar.xp", view.level(), state.xpIntoLevel(), state.xpForNextLevel());
            }
            fontRenderer.drawString(level, 8, 18, 0x808080);
            levelArea[2] = levelArea[0];
            pointsArea[2] = pointsArea[0];
            return;
        }
        String level = I18n.format("gui.yourlevelingsystem.altar.level", view.level());
        fontRenderer.drawString(level, 8, 6, 0x404040);
        setArea(levelArea, 8, 6, fontRenderer.getStringWidth(level));
        int appliedTotal = appliedTotal(view);
        int stagedTotal = 0;
        for (AltarViewMessage.Row row : view.rows()) {
            stagedTotal += row.result();
        }
        boolean changes = view.appliedUnspent() != view.unspent();
        String points = changes
                ? I18n.format("gui.yourlevelingsystem.altar.unspent_points_change", view.appliedUnspent(), view.unspent())
                : I18n.format("gui.yourlevelingsystem.altar.unspent_points", view.unspent());
        int x = xSize - 8 - fontRenderer.getStringWidth(points);
        // Green when the build gains points, red when it loses them (a respec), as the attribute rows.
        fontRenderer.drawString(points, x, 6, changes ? changeColor(appliedTotal, stagedTotal) : 0x404040);
        setArea(pointsArea, x, 6, fontRenderer.getStringWidth(points));
    }

    private static void setArea(int[] area, int x, int y, int width) {
        area[0] = x;
        area[1] = y - 1;
        area[2] = x + width;
        area[3] = y + 9;
    }

    private boolean inArea(int[] area, int mouseX, int mouseY) {
        int x = mouseX - guiLeft;
        int y = mouseY - guiTop;
        return area[2] > area[0] && x >= area[0] && x < area[2] && y >= area[1] && y < area[3];
    }

    /** The level's hover: the XP to the next level, or the maximum level. */
    private List<String> levelHover(AltarViewMessage view) {
        PlayerStateMessage state = ClientState.playerState();
        String title = I18n.format("gui.yourlevelingsystem.altar.level", view.level());
        if (state == null) {
            return HoverText.of(fontRenderer, title, null, null);
        }
        String detail = state.atCap() ? text("level.max")
                : I18n.format("gui.yourlevelingsystem.hover.level.detail", state.xpIntoLevel(), state.xpForNextLevel());
        return HoverText.of(fontRenderer, title, detail, null);
    }

    /** The unspent points' hover: the allocated points, now and after Apply. */
    private List<String> pointsHover(AltarViewMessage view) {
        int appliedTotal = appliedTotal(view);
        int stagedTotal = 0;
        for (AltarViewMessage.Row row : view.rows()) {
            stagedTotal += row.result();
        }
        String detail = appliedTotal == stagedTotal
                ? I18n.format("gui.yourlevelingsystem.hover.unspent.detail", appliedTotal)
                : I18n.format("gui.yourlevelingsystem.hover.unspent.change", appliedTotal, stagedTotal);
        return HoverText.of(fontRenderer, text("unspent.title"), detail, null);
    }

    /** Ticks as h:mm:ss or m:ss, rounded up, so 0:00 shows only when the timer has ended. */
    static String clock(long ticks) {
        long seconds = (ticks + 19) / 20;
        long hours = seconds / 3600;
        long minutes = seconds / 60 % 60;
        long rest = seconds % 60;
        return hours > 0
                ? String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, rest)
                : String.format(Locale.ROOT, "%d:%02d", minutes, rest);
    }

    /** Where the names start: right of an icon column when any attribute has an icon, so the names line up. */
    private static int nameX(AltarViewMessage view) {
        for (AltarViewMessage.Row row : view.rows()) {
            if (AttributeIcons.has(row.id())) {
                return NAME_X + AttributeIcons.SIZE + 2;
            }
        }
        return NAME_X;
    }

    /** The attribute rows: icon, name, and the points (now, or now → after Apply). No heading. */
    private void drawRows(AltarViewMessage view) {
        List<AltarViewMessage.Row> rows = view.rows();
        if (rows.isEmpty()) {
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.none"), NAME_X, ROW_TOP + 4, 0x404040);
        }
        int nameX = nameX(view);
        int nameWidth = VALUE_RIGHT - VALUE_ROOM - nameX;
        for (int i = 0; i < ATTR_VISIBLE; i++) {
            int index = attrScroll + i;
            if (index >= rows.size()) {
                break;
            }
            AltarViewMessage.Row row = rows.get(index);
            int top = ROW_TOP + i * ATTR_ROW;
            int y = top + (ATTR_ROW - 8) / 2;
            if (AttributeIcons.has(row.id())) {
                AttributeIcons.draw(row.id(), NAME_X, top);
            }
            String name = row.known() ? row.displayName() : row.displayName() + " " + I18n.format("gui.yourlevelingsystem.altar.removed");
            fontRenderer.drawString(shorten(name, nameWidth), nameX, y, row.known() ? 0x404040 : 0xA02020);
            // Points applied now, and after Apply when the staged build changes them.
            boolean changes = row.result() != row.current();
            String points = changes
                    ? I18n.format("gui.yourlevelingsystem.altar.change", row.current(), row.result())
                    : String.valueOf(row.current());
            fontRenderer.drawString(points, VALUE_RIGHT - fontRenderer.getStringWidth(points), y,
                    changes ? changeColor(row.current(), row.result()) : 0x404040);
        }
    }

    /** Green for a gain, red for a loss, as the stat preview colours its changes. */
    static int changeColor(int before, int after) {
        return after >= before ? 0x207020 : 0xA02020;
    }

    /**
     * The preview panel, right of the altar panel: the held and hotbar weapons' bonus and next-point
     * gains, then the live and proposed value of each stat the staged build changes.
     */
    private void drawPreview(AltarViewMessage view) {
        int left = previewLeft();
        int top = previewTop();
        // On the presets page the Review build button takes the panel's bottom.
        int bottom = previewBottom() - (reviewButton.visible ? 26 : 0);
        int x = left + 5;
        int width = previewWidth() - 10;
        fontRenderer.drawString(presetsPage ? detailsTitle(view) : I18n.format("gui.yourlevelingsystem.altar.preview.title"),
                x, top + 6, 0xFFFFFF);
        List<PanelEntry> entries = panelEntries(view, width);
        previewMoreBelow = false;
        previewAreas.clear();
        previewHovers.clear();
        previewScroll = Math.max(0, Math.min(previewScroll, entries.size() - 1));
        int y = top + 20;
        if (previewScroll > 0) {
            fontRenderer.drawString(fontRenderer.trimStringToWidth(
                    I18n.format("gui.yourlevelingsystem.altar.preview.above", previewScroll), width), x, y, 0xA0A0A0);
            y += PREVIEW_LINE + 4;
        }
        for (int index = previewScroll; index < entries.size(); index++) {
            PanelEntry entry = entries.get(index);
            int height = entry.texts.size() * PREVIEW_LINE;
            boolean last = index == entries.size() - 1;
            // Keep a line free for the "more below" hint unless this is the last entry.
            if (index > previewScroll && y + height + (last ? 0 : PREVIEW_LINE) > bottom - 4) {
                fontRenderer.drawString(fontRenderer.trimStringToWidth(
                        I18n.format("gui.yourlevelingsystem.altar.preview.more", entries.size() - index), width), x, y, 0xA0A0A0);
                previewMoreBelow = true;
                return;
            }
            previewAreas.add(new int[] {x, y, width, Math.min(height, bottom - 4 - y)});
            previewHovers.add(entry.hover);
            for (int i = 0; i < entry.texts.size(); i++) {
                // One entry taller than the panel: draw what fits and say that more is cut.
                if (y + (i + 2) * PREVIEW_LINE > bottom - 4 && i < entry.texts.size() - 1) {
                    fontRenderer.drawString(fontRenderer.trimStringToWidth(
                            I18n.format("gui.yourlevelingsystem.altar.preview.cut"), width), x, y + i * PREVIEW_LINE, 0xA0A0A0);
                    previewMoreBelow = index < entries.size() - 1;
                    return;
                }
                fontRenderer.drawString(entry.texts.get(i), x, y + i * PREVIEW_LINE, entry.colors.get(i));
            }
            y += height + entry.gap;
        }
    }

    /** One block of the preview panel: its lines, already fitted to the panel, and their colours. */
    private static final class PanelEntry {

        final List<String> texts = new ArrayList<String>();
        final List<Integer> colors = new ArrayList<Integer>();
        /** What the entry's lines mean, shown when the pointer is on it; null for none. */
        List<String> hover;
        /** The space below the entry: 0 keeps it with the next one, as lines of one list. */
        int gap = 4;

        void add(String text, int color) {
            texts.add(text);
            colors.add(color);
        }
    }

    private List<PanelEntry> panelEntries(AltarViewMessage view, int width) {
        if (presetsPage) {
            return presetEntries(view, width);
        }
        List<PanelEntry> entries = new ArrayList<PanelEntry>();
        addWeaponEntries(view, width, entries);
        List<AltarViewMessage.PreviewRow> previews = view.previews();
        // The hint only while nothing is staged; a staged change with no stat lines shows the weapons alone.
        if (previews.isEmpty() && !differs(view)) {
            PanelEntry hint = new PanelEntry();
            for (String line : fontRenderer.listFormattedStringToWidth(I18n.format("gui.yourlevelingsystem.altar.preview.none"), width)) {
                hint.add(line, 0xA0A0A0);
            }
            entries.add(hint);
        }
        for (AltarViewMessage.PreviewRow preview : previews) {
            PanelEntry entry = new PanelEntry();
            entry.add(fontRenderer.trimStringToWidth(preview.displayName(), width), 0xFFFFFF);
            double difference = preview.proposed() - preview.live();
            String values = I18n.format("gui.yourlevelingsystem.altar.preview.values",
                    PreviewText.number(preview.live()), PreviewText.number(preview.proposed()), PreviewText.signed(difference));
            entry.add(fontRenderer.trimStringToWidth(values, width), PreviewText.valueColor(difference, preview.higherIsBetter(), preview.fallback()));
            // A long label wraps, so the "with the current weapon" part is never cut off.
            String label = modeLabel(preview);
            if (label != null) {
                for (String line : fontRenderer.listFormattedStringToWidth(label, width)) {
                    entry.add(line, 0xA0A0A0);
                }
            }
            entry.hover = HoverText.of(fontRenderer, preview.displayName(), text("stat.detail"), null);
            entries.add(entry);
        }
        return entries;
    }

    /**
     * One entry per configured weapon in the main hand and the hotbar, the held one first, each item
     * once: its bonus now and after Apply, and the gain and tier of one more point in each of its
     * attributes on top of the staged build. Computed with the server's synced rules; display only.
     */
    private void addWeaponEntries(AltarViewMessage view, int width, List<PanelEntry> entries) {
        RulesSyncMessage rules = ClientState.rules();
        if (rules == null || mc.player == null) {
            return;
        }
        WeaponRules weapons = rules.weapons();
        Map<String, Integer> appliedPoints = new LinkedHashMap<String, Integer>();
        Map<String, Integer> stagedPoints = new LinkedHashMap<String, Integer>();
        for (AltarViewMessage.Row row : view.rows()) {
            if (row.known()) {
                appliedPoints.put(row.id(), row.current());
                stagedPoints.put(row.id(), row.result());
            }
        }
        Allocation applied = Allocation.of(appliedPoints);
        Allocation staged = Allocation.of(stagedPoints);
        List<ItemStack> stacks = hotbarStacks();
        Set<Item> shown = Collections.newSetFromMap(new IdentityHashMap<Item, Boolean>());
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            WeaponRule rule = ClientState.weaponRule(stack);
            if (rule == null || !shown.add(stack.getItem())) {
                continue;
            }
            PanelEntry entry = new PanelEntry();
            // A long name is cut before the " (held)" mark, so the mark always shows.
            String held = I18n.format("gui.yourlevelingsystem.altar.weapon.held", "");
            String name = i == 0
                    ? fontRenderer.trimStringToWidth(stack.getDisplayName(), width - fontRenderer.getStringWidth(held)) + held
                    : fontRenderer.trimStringToWidth(stack.getDisplayName(), width);
            entry.add(name, 0xFFFFFF);
            double now = weapons.bonusPercent(rule, applied);
            double after = weapons.bonusPercent(rule, staged);
            double difference = after - now;
            String bonus = difference == 0
                    ? I18n.format("gui.yourlevelingsystem.altar.weapon.bonus", PreviewText.number(now))
                    : I18n.format("gui.yourlevelingsystem.altar.weapon.bonus_change", PreviewText.number(now),
                            PreviewText.number(after), PreviewText.signed(difference));
            int bonusColor = PreviewText.directionColor(difference, true);
            for (String line : fontRenderer.listFormattedStringToWidth(bonus, width)) {
                entry.add(line, bonusColor);
            }
            entry.hover = HoverText.of(fontRenderer, entry.texts.get(0), text("weapon.detail"), null);
            entries.add(entry);
        }
    }

    /** What one more point in the attribute adds to each hotbar weapon it scales, for the + hover. */
    private List<String> nextPointLines(AltarViewMessage view, String attributeId) {
        List<String> lines = new ArrayList<String>();
        RulesSyncMessage rules = ClientState.rules();
        if (rules == null || mc.player == null) {
            return lines;
        }
        Map<String, Integer> stagedPoints = new LinkedHashMap<String, Integer>();
        for (AltarViewMessage.Row row : view.rows()) {
            if (row.known()) {
                stagedPoints.put(row.id(), row.result());
            }
        }
        Allocation staged = Allocation.of(stagedPoints);
        Set<Item> shown = Collections.newSetFromMap(new IdentityHashMap<Item, Boolean>());
        for (ItemStack stack : hotbarStacks()) {
            WeaponRule rule = ClientState.weaponRule(stack);
            if (rule == null || !shown.add(stack.getItem())) {
                continue;
            }
            NextPointGain gain = rules.weapons().nextPoint(rule, staged, attributeId);
            if (gain == null) {
                continue;
            }
            if (lines.isEmpty()) {
                lines.add(TextFormatting.GRAY + text("add.next_title"));
            }
            String line = I18n.format("gui.yourlevelingsystem.hover.add.next", stack.getDisplayName(), PreviewText.signed(gain.percent()));
            if (gain.tier() == GainTier.REDUCED) {
                line += " " + I18n.format("gui.yourlevelingsystem.hover.add.reduced");
            }
            boolean colors = rules.gainTierColorsEnabled();
            lines.add((gain.tier() == GainTier.REDUCED && colors ? TextFormatting.YELLOW : TextFormatting.GREEN) + line);
        }
        return lines;
    }

    /** The held item first, then the rest of the hotbar. */
    private List<ItemStack> hotbarStacks() {
        InventoryPlayer inventory = mc.player.inventory;
        List<ItemStack> stacks = new ArrayList<ItemStack>();
        stacks.add(inventory.getCurrentItem());
        for (int slot = 0; slot < InventoryPlayer.getHotbarSize(); slot++) {
            if (slot != inventory.currentItem) {
                stacks.add(inventory.mainInventory.get(slot));
            }
        }
        return stacks;
    }

    /**
     * The selected preset's details: its points and what stays unspent, its points per attribute
     * against the applied build, and only the stats and weapon bonuses it would change. Nothing is staged.
     */
    private List<PanelEntry> presetEntries(AltarViewMessage view, int width) {
        List<PanelEntry> entries = new ArrayList<PanelEntry>();
        AltarViewMessage.PresetRow preset = presetNamed(view, selected);
        if (preset == null) {
            entries.add(wrapped(I18n.format(view.presets().isEmpty()
                    ? "gui.yourlevelingsystem.altar.details.empty" : "gui.yourlevelingsystem.altar.details.none"), width, 0xA0A0A0));
            return entries;
        }
        int unspentAfter = view.budget() - preset.points();
        PanelEntry summary = wrapped(I18n.format("gui.yourlevelingsystem.altar.details.points", preset.points(), Math.max(0, unspentAfter)), width, 0xA0A0A0);
        if (unspentAfter < 0) {
            for (String line : fontRenderer.listFormattedStringToWidth(I18n.format("gui.yourlevelingsystem.altar.details.over_budget", -unspentAfter), width)) {
                summary.add(line, 0xFF5555);
            }
        } else if (preset.fit() != BuildCheck.OK) {
            for (String line : fontRenderer.listFormattedStringToWidth(I18n.format("gui.yourlevelingsystem.altar.details.unknown_attribute"), width)) {
                summary.add(line, 0xFF5555);
            }
        }
        // Loading a preset is a respec: say so here, before Review build, while the cooldown runs.
        RespecStatus status = respecStatus(view);
        if (status.kind == RespecStatus.Kind.COOLDOWN && !matchesApplied(view, preset)) {
            for (String line : fontRenderer.listFormattedStringToWidth(
                    I18n.format("gui.yourlevelingsystem.altar.details.waits", clock(status.ticks)), width)) {
                summary.add(line, 0xFF5555);
            }
        }
        entries.add(summary);

        // Points per attribute: the applied value, and the preset's when it differs.
        Map<String, Integer> applied = new LinkedHashMap<String, Integer>();
        Map<String, String> names = new LinkedHashMap<String, String>();
        for (AltarViewMessage.Row row : view.rows()) {
            applied.put(row.id(), row.current());
            names.put(row.id(), row.displayName());
        }
        List<String> ids = new ArrayList<String>(names.keySet());
        for (String id : preset.allocation().keySet()) {
            if (!ids.contains(id)) {
                ids.add(id);
            }
        }
        PanelEntry points = new PanelEntry();
        points.add(I18n.format("gui.yourlevelingsystem.altar.details.allocation"), 0xFFFFFF);
        boolean same = true;
        for (String id : ids) {
            int now = applied.containsKey(id) ? applied.get(id) : 0;
            int then = preset.allocation().containsKey(id) ? preset.allocation().get(id) : 0;
            if (now == 0 && then == 0) {
                continue;
            }
            same &= now == then;
            String value = now == then ? String.valueOf(then) : I18n.format("gui.yourlevelingsystem.altar.change", now, then);
            String name = names.containsKey(id) ? names.get(id) : id;
            points.add(shorten(name, width - fontRenderer.getStringWidth(value) - 6) + " " + value,
                    now == then ? 0xE0E0E0 : PreviewText.directionColor(then - now, true));
        }
        if (points.texts.size() == 1) {
            points.add(I18n.format("gui.yourlevelingsystem.altar.details.no_points"), 0xA0A0A0);
        }
        entries.add(points);

        if (same) {
            entries.add(wrapped(I18n.format("gui.yourlevelingsystem.altar.details.same"), width, 0xE0E0E0));
            return entries;
        }
        PanelEntry heading = new PanelEntry();
        heading.add(I18n.format("gui.yourlevelingsystem.altar.details.changes"), 0xFFFFFF);
        heading.gap = 0;
        entries.add(heading);
        int before = entries.size();
        if (unspentAfter >= 0 && unspentAfter != view.appliedUnspent()) {
            PanelEntry unspent = new PanelEntry();
            unspent.add(I18n.format("gui.yourlevelingsystem.altar.details.unspent", view.appliedUnspent(), unspentAfter),
                    PreviewText.directionColor(unspentAfter - view.appliedUnspent(), true));
            unspent.gap = 0;
            entries.add(unspent);
        }
        addWeaponChanges(view, preset, width, entries);
        for (AltarViewMessage.PreviewRow change : preset.changes()) {
            double difference = change.proposed() - change.live();
            String key = "gui.yourlevelingsystem.altar.details.stat";
            String values = I18n.format(key, "", PreviewText.number(change.live()), PreviewText.number(change.proposed()));
            PanelEntry line = new PanelEntry();
            line.add(I18n.format(key, shorten(change.displayName(), width - fontRenderer.getStringWidth(values)),
                    PreviewText.number(change.live()), PreviewText.number(change.proposed())),
                    PreviewText.valueColor(difference, change.higherIsBetter(), change.fallback()));
            line.gap = 0;
            entries.add(line);
        }
        if (entries.size() == before) {
            entries.add(wrapped(I18n.format("gui.yourlevelingsystem.altar.details.no_shown"), width, 0xA0A0A0));
        }
        return entries;
    }

    /** Whether the preset has the applied build's points in every attribute. */
    private static boolean matchesApplied(AltarViewMessage view, AltarViewMessage.PresetRow preset) {
        for (AltarViewMessage.Row row : view.rows()) {
            Integer then = preset.allocation().get(row.id());
            if (row.current() != (then == null ? 0 : then)) {
                return false;
            }
        }
        for (Map.Entry<String, Integer> entry : preset.allocation().entrySet()) {
            boolean known = false;
            for (AltarViewMessage.Row row : view.rows()) {
                known |= row.id().equals(entry.getKey());
            }
            if (!known && entry.getValue() > 0) {
                return false;
            }
        }
        return true;
    }

    /** "Iron Sword damage +5% → +13%" for each weapon in the hotbar whose bonus the preset changes. */
    private void addWeaponChanges(AltarViewMessage view, AltarViewMessage.PresetRow preset, int width, List<PanelEntry> entries) {
        RulesSyncMessage rules = ClientState.rules();
        if (rules == null || mc.player == null) {
            return;
        }
        Map<String, Integer> appliedPoints = new LinkedHashMap<String, Integer>();
        for (AltarViewMessage.Row row : view.rows()) {
            if (row.known()) {
                appliedPoints.put(row.id(), row.current());
            }
        }
        Allocation applied = Allocation.of(appliedPoints);
        Allocation then = Allocation.of(preset.allocation());
        Set<Item> shown = Collections.newSetFromMap(new IdentityHashMap<Item, Boolean>());
        for (ItemStack stack : hotbarStacks()) {
            WeaponRule rule = ClientState.weaponRule(stack);
            if (rule == null || !shown.add(stack.getItem())) {
                continue;
            }
            double now = rules.weapons().bonusPercent(rule, applied);
            double after = rules.weapons().bonusPercent(rule, then);
            if (now == after) {
                continue;
            }
            String key = "gui.yourlevelingsystem.altar.details.weapon";
            String values = I18n.format(key, "", PreviewText.number(now), PreviewText.number(after));
            PanelEntry line = new PanelEntry();
            line.add(I18n.format(key, shorten(stack.getDisplayName(), width - fontRenderer.getStringWidth(values)),
                    PreviewText.number(now), PreviewText.number(after)), PreviewText.directionColor(after - now, true));
            line.gap = 0;
            entries.add(line);
        }
    }

    private PanelEntry wrapped(String text, int width, int color) {
        PanelEntry entry = new PanelEntry();
        for (String line : fontRenderer.listFormattedStringToWidth(text, width)) {
            entry.add(line, color);
        }
        return entry;
    }

    private static String modeLabel(AltarViewMessage.PreviewRow preview) {
        return StatLabels.of(preview.mode(), preview.fallback(), preview.valueName());
    }

    /** The list heading beside Save current build, and the empty-list text; the rows are buttons. */
    private void drawPresets(AltarViewMessage view) {
        fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.saved_presets"), 8, LIST_HEAD_Y + 6, 0x404040);
        if (view.presets().isEmpty()) {
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.no_presets"), 8, LIST_TOP + 6, 0x404040);
        }
    }

    /** What the last request did, or the staged respec, or null when there is nothing to say. */
    private String statusText(AltarViewMessage view) {
        if (view.result() != BuildCheck.OK) {
            String key = "gui.yourlevelingsystem.altar.result." + view.result().name().toLowerCase(Locale.ROOT);
            return view.result() == BuildCheck.PRESET_NAME_INVALID
                    ? I18n.format(key, PresetList.NAME_MAX_LENGTH)
                    : I18n.format(key);
        }
        switch (view.event()) {
            case APPLIED:
                // A successful Apply plays a sound instead of a message.
                return null;
            case PRESETS_CHANGED:
                // Names the action and its preset, as the client sent it.
                return presetFeedback != null ? presetFeedback : I18n.format("gui.yourlevelingsystem.altar.presets_changed");
            default:
                break;
        }
        return null;
    }

    private void drawDescription(int mouseX, int mouseY) {
        AltarViewMessage view = ClientState.altarView();
        if (view == null || presetsPage || rowsHidden() || mouseX < guiLeft + NAME_X || mouseX >= guiLeft + VALUE_RIGHT) {
            return;
        }
        int slot = (mouseY - guiTop - ROW_TOP) / ATTR_ROW;
        int index = attrScroll + slot;
        if (mouseY < guiTop + ROW_TOP || slot >= ATTR_VISIBLE || index >= view.rows().size()) {
            return;
        }
        // The full name first, so a name cut to fit the row can still be read, then the description.
        AltarViewMessage.Row row = view.rows().get(index);
        drawHoveringText(HoverText.of(fontRenderer, row.displayName(),
                row.description().isEmpty() ? null : row.description(), null), mouseX, mouseY);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
        if (openingSheet) {
            openingSheet = false;
        } else {
            ClientState.clearAltarView();
        }
    }

    private enum Prompt {
        NONE,
        SAVE,
        RENAME,
        DISCARD
    }

    /** A preset row. The selected one stays highlighted, with a white outline, after the pointer leaves it. */
    private static final class PresetButton extends GuiButton {

        boolean selected;

        PresetButton(int id, int x, int y, int width) {
            super(id, x, y, width, 20, "");
        }

        @Override
        protected int getHoverState(boolean mouseOver) {
            return selected && enabled ? 2 : super.getHoverState(mouseOver);
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
            int color = packedFGColour;
            if (selected) {
                packedFGColour = 0xFFFFA0;
            }
            super.drawButton(mc, mouseX, mouseY, partialTicks);
            packedFGColour = color;
            if (visible && selected) {
                Gui.drawRect(x, y, x + width, y + 1, 0xFFFFFFFF);
                Gui.drawRect(x, y + height - 1, x + width, y + height, 0xFFFFFFFF);
                Gui.drawRect(x, y + 1, x + 1, y + height - 1, 0xFFFFFFFF);
                Gui.drawRect(x + width - 1, y + 1, x + width, y + height - 1, 0xFFFFFFFF);
            }
        }
    }

    /** The client half of the altar session. It has no slots; the server holds the staged build. */
    private static final class ScreenContainer extends Container {

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }
}
