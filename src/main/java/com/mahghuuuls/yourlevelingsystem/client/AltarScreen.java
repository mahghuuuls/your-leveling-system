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
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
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
 * The functional altar screen. The build page shows each attribute with its points in the staged
 * base and the points staged on top, and offers Apply, Clear, Reset and Undo. The presets page
 * lists the saved presets and offers Load, Overwrite, Delete, Save and Rename. It shows what the
 * server sends and sends intent only; the server decides every outcome, so Reset and Load stay
 * enabled during a cooldown and the server's refusal says why. The timers it shows count
 * down from the server's last view for display only. Cancel and Escape close the screen, which
 * discards the staged build on the server. Every button has hover text that says what it does and,
 * when it is unavailable, why. Vanilla look.
 */
public final class AltarScreen extends GuiContainer {

    /** True while the sheet replaces this screen, so the altar view is kept for the return. */
    private boolean openingSheet;
    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/demo_background.png");
    static final int ROWS_PER_PAGE = 5;
    private static final int ROW_TOP = 40;
    private static final int ROW_HEIGHT = 20;
    private static final int NAME_WIDTH = 136;
    private static final int STATUS_Y = 142;
    private static final int BUTTONS_Y = 154;
    private static final int BUTTONS_Y2 = 176;
    /** The vanilla panel texture's height; the panel is stretched by repeating a plain middle band. */
    private static final int TEXTURE_HEIGHT = 166;
    private static final int TEXTURE_BOTTOM = 36;
    /** The stat preview panel right of the altar panel. */
    private static final int PREVIEW_GAP = 4;
    private static final int PREVIEW_WIDTH = 170;
    private static final int PREVIEW_LINE = 10;

    private static final int APPLY = 1;
    private static final int CANCEL = 2;
    private static final int PREVIOUS = 3;
    private static final int NEXT = 4;
    private static final int RESET = 5;
    private static final int UNDO = 6;
    private static final int CLEAR = 7;
    private static final int PRESETS = 8;
    private static final int LOAD = 9;
    private static final int OVERWRITE = 10;
    private static final int DELETE = 11;
    private static final int SAVE = 12;
    private static final int RENAME = 13;
    private static final int BACK = 14;
    private static final int PREVIEW_UP = 15;
    private static final int PREVIEW_DOWN = 16;
    private static final int PREVIEW_TOGGLE = 17;
    private static final int ADD = 100;
    private static final int REMOVE = 200;
    private static final int PRESET_ROW = 300;

    private final GuiButton[] addButtons = new GuiButton[ROWS_PER_PAGE];
    private final GuiButton[] removeButtons = new GuiButton[ROWS_PER_PAGE];
    private final GuiButton[] presetButtons = new GuiButton[ROWS_PER_PAGE];
    private GuiButton applyButton;
    private GuiButton previewUpButton;
    private GuiButton previewDownButton;
    private GuiButton previewToggleButton;
    /** The screen is too narrow for the preview beside the altar panel; it shows in the rows' place. */
    private boolean compact;
    /** In compact mode: the preview is shown in place of the attribute rows. */
    private boolean previewShown;
    private GuiButton clearButton;
    private GuiButton cancelButton;
    private GuiButton resetButton;
    private GuiButton undoButton;
    private GuiButton presetsButton;
    private GuiButton loadButton;
    private GuiButton overwriteButton;
    private GuiButton deleteButton;
    private GuiButton saveButton;
    private GuiButton renameButton;
    private GuiButton backButton;
    private GuiButton previousButton;
    private GuiButton nextButton;
    private GuiTextField nameField;
    private boolean presetsPage;
    /** The page a button asked for, shown once the click is handled; null when none. */
    private Boolean pendingPage;
    private String selected = "";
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
    /** The last request sent was Undo, so a refusal is worded for Undo. */
    private boolean undoSent;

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
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            int y = guiTop + ROW_TOP + i * ROW_HEIGHT;
            removeButtons[i] = addButton(new SymbolButton(REMOVE + i, guiLeft + 196, y, 20, 20, SymbolButton.Symbol.MINUS));
            addButtons[i] = addButton(new SymbolButton(ADD + i, guiLeft + 220, y, 20, 20, SymbolButton.Symbol.PLUS));
            presetButtons[i] = addButton(new GuiButton(PRESET_ROW + i, guiLeft + 8, y, 150, 20, ""));
        }
        applyButton = addButton(new GuiButton(APPLY, guiLeft + 8, guiTop + BUTTONS_Y, 56, 20, I18n.format("gui.yourlevelingsystem.altar.apply")));
        clearButton = addButton(new GuiButton(CLEAR, guiLeft + 68, guiTop + BUTTONS_Y, 56, 20, I18n.format("gui.yourlevelingsystem.altar.clear")));
        cancelButton = addButton(new GuiButton(CANCEL, guiLeft + 128, guiTop + BUTTONS_Y, 56, 20, I18n.format("gui.yourlevelingsystem.altar.cancel")));
        resetButton = addButton(new GuiButton(RESET, guiLeft + 8, guiTop + BUTTONS_Y2, 56, 20, I18n.format("gui.yourlevelingsystem.altar.reset")));
        undoButton = addButton(new GuiButton(UNDO, guiLeft + 68, guiTop + BUTTONS_Y2, 56, 20, I18n.format("gui.yourlevelingsystem.altar.undo")));
        presetsButton = addButton(new GuiButton(PRESETS, guiLeft + 128, guiTop + BUTTONS_Y2, 56, 20, I18n.format("gui.yourlevelingsystem.altar.presets")));
        loadButton = addButton(new GuiButton(LOAD, guiLeft + 8, guiTop + BUTTONS_Y, 56, 20, I18n.format("gui.yourlevelingsystem.altar.load")));
        overwriteButton = addButton(new GuiButton(OVERWRITE, guiLeft + 68, guiTop + BUTTONS_Y, 56, 20, I18n.format("gui.yourlevelingsystem.altar.overwrite")));
        deleteButton = addButton(new GuiButton(DELETE, guiLeft + 128, guiTop + BUTTONS_Y, 56, 20, I18n.format("gui.yourlevelingsystem.altar.delete")));
        saveButton = addButton(new GuiButton(SAVE, guiLeft + 112, guiTop + BUTTONS_Y2, 40, 20, I18n.format("gui.yourlevelingsystem.altar.save")));
        renameButton = addButton(new GuiButton(RENAME, guiLeft + 156, guiTop + BUTTONS_Y2, 44, 20, I18n.format("gui.yourlevelingsystem.altar.rename")));
        backButton = addButton(new GuiButton(BACK, guiLeft + 204, guiTop + BUTTONS_Y2, 36, 20, I18n.format("gui.yourlevelingsystem.altar.back")));
        previousButton = addButton(new SymbolButton(PREVIOUS, guiLeft + 196, guiTop + BUTTONS_Y, 20, 20, SymbolButton.Symbol.LEFT));
        nextButton = addButton(new SymbolButton(NEXT, guiLeft + 220, guiTop + BUTTONS_Y, 20, 20, SymbolButton.Symbol.RIGHT));
        int previewRight = guiLeft + previewLeft() + previewWidth();
        previewUpButton = addButton(new SymbolButton(PREVIEW_UP, previewRight - 32, guiTop + previewTop() + 2, 14, 14, SymbolButton.Symbol.UP));
        previewDownButton = addButton(new SymbolButton(PREVIEW_DOWN, previewRight - 16, guiTop + previewTop() + 2, 14, 14, SymbolButton.Symbol.DOWN));
        previewToggleButton = addButton(new GuiButton(PREVIEW_TOGGLE, guiLeft + 188, guiTop + BUTTONS_Y2, 52, 20, ""));
        previewUpButton.visible = false;
        previewDownButton.visible = false;
        String text = nameField == null ? "" : nameField.getText();
        nameField = new GuiTextField(0, fontRenderer, guiLeft + 9, guiTop + BUTTONS_Y2 + 1, 98, 18);
        nameField.setMaxStringLength(PresetList.NAME_MAX_LENGTH);
        nameField.setText(text);
        updateButtons();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        nameField.updateCursorCounter();
        updateButtons();
    }

    private void updateButtons() {
        AltarViewMessage view = ClientState.altarView();
        boolean build = !presetsPage;
        int count = view == null ? 0 : presetsPage ? view.presets().size() : view.rows().size();
        int pages = pageCount(count);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            int index = page * ROWS_PER_PAGE + i;
            boolean present = index < count;
            AltarViewMessage.Row row = build && present && !rowsHidden() ? view.rows().get(index) : null;
            addButtons[i].visible = row != null && row.known();
            removeButtons[i].visible = row != null && row.known();
            if (row != null) {
                addButtons[i].enabled = view.unspent() > 0;
                removeButtons[i].enabled = row.staged() > 0;
            }
            presetButtons[i].visible = presetsPage && present;
            if (presetsPage && present) {
                String name = view.presets().get(index).name();
                String label = fontRenderer.trimStringToWidth(name, 110) + " (" + view.presets().get(index).points() + ")";
                presetButtons[i].displayString = name.equals(selected) ? "> " + label + " <" : label;
            }
        }
        boolean timersKnown = view != null;
        boolean selectedPresent = timersKnown && hasPreset(view, selected);
        String typed = nameField.getText().trim();

        applyButton.visible = build;
        clearButton.visible = build;
        cancelButton.visible = build;
        resetButton.visible = build;
        undoButton.visible = build;
        presetsButton.visible = build;
        applyButton.enabled = timersKnown && (staged(view) || view.baseKind() != StagedBuild.BaseKind.APPLIED);
        clearButton.enabled = applyButton.enabled;
        // Nothing to respec with no points allocated; the server refuses a respec during the cooldown.
        resetButton.enabled = timersKnown && appliedTotal(view) > 0 && respecStatus(view).kind != RespecStatus.Kind.COOLDOWN;
        // The server value decides; the local countdown is only for the timer text.
        undoButton.enabled = timersKnown && view.trialTicksLeft() > 0;
        presetsButton.enabled = timersKnown;

        loadButton.visible = presetsPage;
        overwriteButton.visible = presetsPage;
        deleteButton.visible = presetsPage;
        saveButton.visible = presetsPage;
        renameButton.visible = presetsPage;
        backButton.visible = presetsPage;
        nameField.setVisible(presetsPage);
        // Loading a preset is a respec, which the server refuses during the cooldown.
        loadButton.enabled = selectedPresent && respecStatus(view).kind != RespecStatus.Kind.COOLDOWN;
        overwriteButton.enabled = selectedPresent;
        deleteButton.enabled = selectedPresent;
        saveButton.enabled = timersKnown && !typed.isEmpty();
        renameButton.enabled = selectedPresent && !typed.isEmpty();

        // The arrows show only when the preview does not fit; the mouse wheel over the panel does the same.
        boolean scrolls = previewVisible() && (previewScroll > 0 || previewMoreBelow);
        previewUpButton.visible = scrolls;
        previewDownButton.visible = scrolls;
        previewUpButton.enabled = previewScroll > 0;
        previewDownButton.enabled = previewMoreBelow;

        previewToggleButton.visible = compact && build;
        previewToggleButton.displayString = I18n.format(previewShown
                ? "gui.yourlevelingsystem.altar.points" : "gui.yourlevelingsystem.altar.preview");

        previousButton.visible = pages > 1 && !rowsHidden();
        nextButton.visible = pages > 1 && !rowsHidden();
        previousButton.enabled = page > 0;
        nextButton.enabled = page < pages - 1;
    }

    /** Whether the preview is drawn: always beside the panel, or in compact mode when shown. */
    private boolean previewVisible() {
        return !compact || previewShown && !presetsPage;
    }

    /** Whether the attribute rows give their place to the preview (compact mode only). */
    private boolean rowsHidden() {
        return compact && previewShown && !presetsPage;
    }

    /** The preview's left edge, top, width and bottom, relative to the altar panel. */
    private int previewLeft() {
        return compact ? 4 : xSize + PREVIEW_GAP;
    }

    private int previewTop() {
        return compact ? ROW_TOP - 2 : 0;
    }

    private int previewWidth() {
        return compact ? xSize - 8 : PREVIEW_WIDTH;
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
        String typed = nameField.getText().trim();
        if (sendsRequest(button.id)) {
            undoSent = button.id == UNDO;
        }
        switch (button.id) {
            case APPLY:
                YlsNetwork.CHANNEL.sendToServer(new AltarApplyMessage());
                break;
            case CANCEL:
                mc.player.closeScreen();
                break;
            case PREVIOUS:
                page = Math.max(0, page - 1);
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
            case CLEAR:
                edit(AltarEditMessage.Action.CLEAR_STAGED, "");
                break;
            case UNDO:
                act(AltarActionMessage.Action.UNDO, "", "");
                break;
            case PRESETS:
                showPresets(true);
                break;
            case BACK:
                showPresets(false);
                break;
            case LOAD:
                edit(AltarEditMessage.Action.STAGE_PRESET, selected);
                showPresets(false);
                break;
            case OVERWRITE:
                act(AltarActionMessage.Action.PRESET_OVERWRITE, selected, "");
                break;
            case DELETE:
                act(AltarActionMessage.Action.PRESET_DELETE, selected, "");
                break;
            case SAVE:
                act(AltarActionMessage.Action.PRESET_SAVE, typed, "");
                break;
            case RENAME:
                act(AltarActionMessage.Action.PRESET_RENAME, selected, typed);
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
        if (id >= ADD && id < ADD + ROWS_PER_PAGE) {
            attributeEdit(view, AltarEditMessage.Action.ADD_POINT, id - ADD);
        } else if (id >= REMOVE && id < REMOVE + ROWS_PER_PAGE) {
            attributeEdit(view, AltarEditMessage.Action.REMOVE_POINT, id - REMOVE);
        } else if (id >= PRESET_ROW && id < PRESET_ROW + ROWS_PER_PAGE) {
            int index = page * ROWS_PER_PAGE + id - PRESET_ROW;
            if (index < view.presets().size()) {
                selected = view.presets().get(index).name();
                nameField.setText(selected);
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

    private void attributeEdit(AltarViewMessage view, AltarEditMessage.Action action, int slot) {
        int index = page * ROWS_PER_PAGE + slot;
        if (index < view.rows().size()) {
            edit(action, view.rows().get(index).id());
        }
    }

    /** Whether a button sends a request to the server; page, scroll and view buttons do not. */
    private static boolean sendsRequest(int id) {
        return id != PREVIOUS && id != NEXT && id != PREVIEW_UP && id != PREVIEW_DOWN
                && id != PREVIEW_TOGGLE && id != PRESETS && id != BACK && id != CANCEL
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
        if (nameField.getVisible() && nameField.isFocused() && keyCode != Keyboard.KEY_ESCAPE) {
            nameField.textboxKeyTyped(typedChar, keyCode);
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
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (pendingPage != null) {
            hiddenStatusView = ClientState.altarView();
            presetsPage = pendingPage;
            pendingPage = null;
            page = 0;
            updateButtons();
        }
        nameField.mouseClicked(mouseX, mouseY, mouseButton);
        // On the presets page the keyboard always goes to the name field, so a typed 'e' is a letter.
        nameField.setFocused(presetsPage);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        GlStateManager.disableLighting();
        nameField.drawTextBox();
        if (presetsPage && nameField.getText().isEmpty()) {
            // A grey hint in the empty box, so the box says what it is for.
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.name_hint"), nameField.x + 10, nameField.y + 5, 0x707070);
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

    /** The hover text of a button: what it does and, when it is unavailable, why. */
    private List<String> hover(GuiButton button) {
        AltarViewMessage view = ClientState.altarView();
        int id = button.id;
        boolean off = !button.enabled;
        if (id >= ADD && id < ADD + ROWS_PER_PAGE || id >= REMOVE && id < REMOVE + ROWS_PER_PAGE) {
            boolean add = id < REMOVE;
            int index = page * ROWS_PER_PAGE + id - (add ? ADD : REMOVE);
            if (view == null || index >= view.rows().size()) {
                return null;
            }
            String name = view.rows().get(index).displayName();
            return add
                    ? hover("add", I18n.format("gui.yourlevelingsystem.hover.add.detail", name), off ? "add.unavailable" : null)
                    : hover("remove", I18n.format("gui.yourlevelingsystem.hover.remove.detail", name), off ? "remove.unavailable" : null);
        }
        if (id >= PRESET_ROW && id < PRESET_ROW + ROWS_PER_PAGE) {
            int index = page * ROWS_PER_PAGE + id - PRESET_ROW;
            if (view == null || index >= view.presets().size()) {
                return null;
            }
            return hover("select_preset", I18n.format("gui.yourlevelingsystem.hover.select_preset.detail", view.presets().get(index).points()), null);
        }
        String title = button.displayString;
        switch (id) {
            case APPLY:
                return HoverText.of(fontRenderer, title, text("apply.detail"), off ? text("nothing_staged") : null);
            case CLEAR:
                return HoverText.of(fontRenderer, title, text("clear.detail"), off ? text("nothing_staged") : null);
            case CANCEL:
                return HoverText.of(fontRenderer, title, text("cancel.detail"), null);
            case RESET: {
                RespecStatus status = view == null ? null : respecStatus(view);
                String cooldown = status != null && status.kind == RespecStatus.Kind.COOLDOWN
                        ? I18n.format("gui.yourlevelingsystem.hover.reset.cooldown", clock(status.ticks)) : null;
                String reason = cooldown != null ? cooldown : off && view != null ? text("reset.nothing") : null;
                return HoverText.of(fontRenderer, title, text("reset.detail"), reason);
            }
            case UNDO: {
                RespecStatus status = view == null ? null : respecStatus(view);
                String detail = text("undo.detail");
                if (!off && status != null && status.kind == RespecStatus.Kind.TRIAL) {
                    detail += " " + I18n.format("gui.yourlevelingsystem.hover.undo.time", clock(status.ticks));
                }
                return HoverText.of(fontRenderer, title, detail, off ? text("undo.unavailable") : null);
            }
            case PRESETS:
                return HoverText.of(fontRenderer, title, text("presets.detail"), null);
            case PREVIOUS:
                return HoverText.of(fontRenderer, text("previous"), pageText(view), off ? text("first_page") : null);
            case NEXT:
                return HoverText.of(fontRenderer, text("next"), pageText(view), off ? text("last_page") : null);
            case PREVIEW_UP:
                return HoverText.of(fontRenderer, text("scroll_up"), text("scroll.detail"), off ? text("nothing_above") : null);
            case PREVIEW_DOWN:
                return HoverText.of(fontRenderer, text("scroll_down"), text("scroll.detail"), off ? text("nothing_below") : null);
            case PREVIEW_TOGGLE:
                return previewShown
                        ? HoverText.of(fontRenderer, title, text("points.detail"), null)
                        : HoverText.of(fontRenderer, title, text("preview.detail"), null);
            case LOAD: {
                RespecStatus status = view == null ? null : respecStatus(view);
                // No selection is the first thing to fix; the cooldown matters only once a preset is selected.
                boolean selectedPresent = view != null && hasPreset(view, selected);
                String reason = !off ? null : !selectedPresent ? text("select_first")
                        : I18n.format("gui.yourlevelingsystem.hover.reset.cooldown", clock(status.ticks));
                return HoverText.of(fontRenderer, title, text("load.detail"), reason);
            }
            case OVERWRITE:
                return HoverText.of(fontRenderer, title, text("overwrite.detail"), off ? text("select_first") : null);
            case DELETE:
                return HoverText.of(fontRenderer, title, text("delete.detail"), off ? text("select_first") : null);
            case SAVE:
                return HoverText.of(fontRenderer, title, text("save.detail"), off ? text("type_name") : null);
            case RENAME:
                return HoverText.of(fontRenderer, title, text("rename.detail"), off ? text("select_and_type") : null);
            case BACK:
                return HoverText.of(fontRenderer, title, text("back.detail"), null);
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
        return compact ? STATUS_Y - 2 : ySize;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.title"), 8, 6, 0x404040);
        AltarViewMessage view = ClientState.altarView();
        if (view == null) {
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.waiting"), 8, 18, 0x404040);
            return;
        }
        drawRespec(view);
        drawProgress(view);
        if (previewVisible()) {
            drawPreview(view);
        }
        if (presetsPage) {
            drawPresets(view);
        } else if (!rowsHidden()) {
            drawRows(view);
        }
        String status = statusText(view);
        if (status != null && view != hiddenStatusView) {
            boolean ok = view.result() == BuildCheck.OK;
            fontRenderer.drawString(fontRenderer.trimStringToWidth(status, xSize - 16), 8, STATUS_Y, ok ? 0x207020 : 0xA02020);
        }
    }

    /** The respec status at the top right, from the player state (sent again at each phase end). */
    private void drawRespec(AltarViewMessage view) {
        RespecStatus status = respecStatus(view);
        String text;
        int color;
        if (status.kind == RespecStatus.Kind.TRIAL) {
            text = I18n.format("gui.yourlevelingsystem.altar.respec.trial", clock(status.ticks));
            color = 0x705000;
        } else if (status.kind == RespecStatus.Kind.COOLDOWN) {
            text = I18n.format("gui.yourlevelingsystem.altar.respec.cooldown", clock(status.ticks));
            color = 0x404040;
        } else {
            text = I18n.format("gui.yourlevelingsystem.altar.respec.available");
            color = 0x207020;
        }
        fontRenderer.drawString(text, xSize - 8 - fontRenderer.getStringWidth(text), 6, color);
    }

    private static RespecStatus respecStatus(AltarViewMessage view) {
        PlayerStateMessage state = ClientState.playerState();
        if (state != null) {
            return RespecStatus.of(ClientState.playerStateTicksLeft(state.trialTicksLeft()),
                    ClientState.playerStateTicksLeft(state.cooldownTicksLeft()));
        }
        return RespecStatus.of(ClientState.ticksLeft(view.trialTicksLeft()), ClientState.ticksLeft(view.cooldownTicksLeft()));
    }

    /** Level and XP on the second line; allocated and unspent points, applied and staged, on the third. */
    private void drawProgress(AltarViewMessage view) {
        PlayerStateMessage state = ClientState.playerState();
        String level;
        if (state == null) {
            level = I18n.format("gui.yourlevelingsystem.altar.level", view.level());
        } else if (state.atCap()) {
            level = I18n.format("gui.yourlevelingsystem.altar.xp_max", view.level());
        } else {
            level = I18n.format("gui.yourlevelingsystem.altar.xp", view.level(), state.xpIntoLevel(), state.xpForNextLevel());
        }
        fontRenderer.drawString(level, 8, 18, 0x404040);
        int appliedTotal = 0;
        int stagedTotal = 0;
        for (AltarViewMessage.Row row : view.rows()) {
            appliedTotal += row.current();
            stagedTotal += row.result();
        }
        boolean allocatedChanges = appliedTotal != stagedTotal;
        String allocated = allocatedChanges
                ? I18n.format("gui.yourlevelingsystem.altar.allocated_change", appliedTotal, stagedTotal)
                : I18n.format("gui.yourlevelingsystem.altar.allocated", appliedTotal);
        boolean unspentChanges = view.appliedUnspent() != view.unspent();
        String unspent = unspentChanges
                ? I18n.format("gui.yourlevelingsystem.altar.unspent_short_change", view.appliedUnspent(), view.unspent())
                : I18n.format("gui.yourlevelingsystem.altar.unspent_short", view.unspent());
        // Green when the build gains points, red when it loses them (a respec); Unspent follows.
        int change = changeColor(appliedTotal, stagedTotal);
        fontRenderer.drawString(allocated, 8, 28, allocatedChanges ? change : 0x404040);
        fontRenderer.drawString(unspent, 124, 28, unspentChanges ? change : 0x404040);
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

    private void drawRows(AltarViewMessage view) {
        int pages = pageCount(view.rows().size());
        if (pages > 1) {
            String pageText = I18n.format("gui.yourlevelingsystem.altar.page", page + 1, pages);
            fontRenderer.drawString(pageText, xSize - 8 - fontRenderer.getStringWidth(pageText), 18, 0x404040);
        }
        List<AltarViewMessage.Row> rows = view.rows();
        if (rows.isEmpty()) {
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.none"), 8, ROW_TOP + 6, 0x404040);
        }
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            int index = page * ROWS_PER_PAGE + i;
            if (index >= rows.size()) {
                break;
            }
            AltarViewMessage.Row row = rows.get(index);
            int y = ROW_TOP + i * ROW_HEIGHT + 6;
            String name = row.known() ? row.displayName() : row.displayName() + " " + I18n.format("gui.yourlevelingsystem.altar.removed");
            fontRenderer.drawString(fontRenderer.trimStringToWidth(name, NAME_WIDTH), 8, y, row.known() ? 0x404040 : 0xA02020);
            // Points applied now, and after Apply when the staged build changes them.
            boolean changes = row.result() != row.current();
            String points = changes
                    ? I18n.format("gui.yourlevelingsystem.altar.change", row.current(), row.result())
                    : String.valueOf(row.current());
            fontRenderer.drawString(points, 148, y, changes ? changeColor(row.current(), row.result()) : 0x404040);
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
        int bottom = previewBottom();
        int x = left + 5;
        int width = previewWidth() - 10;
        fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.preview.title"), x, top + 6, 0xFFFFFF);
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
            y += height + 4;
        }
    }

    /** One block of the preview panel: its lines, already fitted to the panel, and their colours. */
    private static final class PanelEntry {

        final List<String> texts = new ArrayList<String>();
        final List<Integer> colors = new ArrayList<Integer>();
        /** What the entry's lines mean, shown when the pointer is on it; null for none. */
        List<String> hover;

        void add(String text, int color) {
            texts.add(text);
            colors.add(color);
        }
    }

    private List<PanelEntry> panelEntries(AltarViewMessage view, int width) {
        List<PanelEntry> entries = new ArrayList<PanelEntry>();
        addWeaponEntries(view, width, entries);
        List<AltarViewMessage.PreviewRow> previews = view.previews();
        // The hint asks for staging, which only the points page offers.
        if (previews.isEmpty() && !presetsPage) {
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
        InventoryPlayer inventory = mc.player.inventory;
        List<ItemStack> stacks = new ArrayList<ItemStack>();
        stacks.add(inventory.getCurrentItem());
        for (int slot = 0; slot < InventoryPlayer.getHotbarSize(); slot++) {
            if (slot != inventory.currentItem) {
                stacks.add(inventory.mainInventory.get(slot));
            }
        }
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
            for (String attributeId : rule.weights().keySet()) {
                NextPointGain gain = weapons.nextPoint(rule, staged, attributeId);
                if (gain == null) {
                    continue;
                }
                String tier = I18n.format(gain.tier() == GainTier.REDUCED
                        ? "gui.yourlevelingsystem.altar.weapon.tier.reduced" : "gui.yourlevelingsystem.altar.weapon.tier.full");
                String text = I18n.format("gui.yourlevelingsystem.altar.weapon.next", ClientState.attributeName(attributeId),
                        PreviewText.signed(gain.percent()), tier);
                int color = PreviewText.tierColor(gain.tier(), rules.gainTierColorsEnabled());
                for (String line : fontRenderer.listFormattedStringToWidth(text, width)) {
                    entry.add(line, color);
                }
            }
            entry.hover = HoverText.of(fontRenderer, entry.texts.get(0), text("weapon.detail"), null);
            entries.add(entry);
        }
    }

    private static String modeLabel(AltarViewMessage.PreviewRow preview) {
        return StatLabels.of(preview.mode(), preview.fallback(), preview.valueName());
    }

    private void drawPresets(AltarViewMessage view) {
        String countText = I18n.format("gui.yourlevelingsystem.altar.preset_count", view.presets().size(), view.maxPresets());
        fontRenderer.drawString(countText, xSize - 8 - fontRenderer.getStringWidth(countText), 18, 0x404040);
        List<AltarViewMessage.PresetRow> presets = view.presets();
        if (presets.isEmpty()) {
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.no_presets"), 8, ROW_TOP + 6, 0x404040);
        }
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            int index = page * ROWS_PER_PAGE + i;
            if (index >= presets.size()) {
                break;
            }
            BuildCheck fit = presets.get(index).fit();
            if (fit != BuildCheck.OK) {
                String text = I18n.format("gui.yourlevelingsystem.altar.fit." + fit.name().toLowerCase(Locale.ROOT));
                fontRenderer.drawString(fontRenderer.trimStringToWidth(text, 76), 164, ROW_TOP + i * ROW_HEIGHT + 6, 0xA02020);
            }
        }
    }

    /** What the last request did, or the staged respec, or null when there is nothing to say. */
    private String statusText(AltarViewMessage view) {
        if (view.result() != BuildCheck.OK) {
            // An Undo the current settings no longer allow (an attribute removed, fewer points):
            // say so, instead of the messages written for Apply.
            if (undoSent && (view.result() == BuildCheck.UNKNOWN_ATTRIBUTE || view.result() == BuildCheck.OVER_BUDGET)) {
                return I18n.format("gui.yourlevelingsystem.altar.undo_no_fit");
            }
            String key = "gui.yourlevelingsystem.altar.result." + view.result().name().toLowerCase(Locale.ROOT);
            return view.result() == BuildCheck.PRESET_NAME_INVALID
                    ? I18n.format(key, PresetList.NAME_MAX_LENGTH)
                    : I18n.format(key);
        }
        switch (view.event()) {
            case APPLIED:
                return I18n.format("gui.yourlevelingsystem.altar.applied");
            case UNDONE:
                return I18n.format("gui.yourlevelingsystem.altar.undone");
            case PRESETS_CHANGED:
                return I18n.format("gui.yourlevelingsystem.altar.presets_changed");
            default:
                break;
        }
        if (view.baseKind() == StagedBuild.BaseKind.RESET) {
            return I18n.format("gui.yourlevelingsystem.altar.staged_reset");
        }
        if (view.baseKind() == StagedBuild.BaseKind.PRESET) {
            // A long preset name is shortened so the whole sentence fits the line.
            String key = "gui.yourlevelingsystem.altar.staged_preset";
            int room = xSize - 16 - fontRenderer.getStringWidth(I18n.format(key, ""));
            String name = view.presetName();
            if (fontRenderer.getStringWidth(name) > room) {
                name = fontRenderer.trimStringToWidth(name, room - fontRenderer.getStringWidth("...")) + "...";
            }
            return I18n.format(key, name);
        }
        return null;
    }

    private void drawDescription(int mouseX, int mouseY) {
        AltarViewMessage view = ClientState.altarView();
        if (view == null || presetsPage || rowsHidden() || mouseX < guiLeft + 8 || mouseX >= guiLeft + 8 + NAME_WIDTH) {
            return;
        }
        int slot = (mouseY - guiTop - ROW_TOP) / ROW_HEIGHT;
        int index = page * ROWS_PER_PAGE + slot;
        if (mouseY < guiTop + ROW_TOP || slot >= ROWS_PER_PAGE || index >= view.rows().size()) {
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

    /** The client half of the altar session. It has no slots; the server holds the staged build. */
    private static final class ScreenContainer extends Container {

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }
}
