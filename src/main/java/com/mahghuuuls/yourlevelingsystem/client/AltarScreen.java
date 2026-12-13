package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildSlots;
import com.mahghuuuls.yourlevelingsystem.core.build.StagedBuild;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.core.weapon.HitScaling;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;
import com.mahghuuuls.yourlevelingsystem.network.AltarApplyMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarEditMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarViewMessage;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import com.mahghuuuls.yourlevelingsystem.network.RulesSyncMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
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
 * The functional altar screen: the build slots on the left, each attribute with its points now and
 * after Apply, and Apply and Reset. Clicking a slot stages its build; Apply saves the staged build
 * into the staged slot and makes it the applied build. It shows what the server sends and sends
 * intent only; the server decides every outcome. During a respec cooldown, Reset is unavailable and
 * Apply waits when the staged build lowers an applied attribute; the cooldown time counts down from
 * the server's last view for display only. Escape closes the screen, which discards the staged
 * build on the server. Vanilla look.
 */
public final class AltarScreen extends GuiContainer {

    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/demo_background.png");
    /** The build slots | divider | the attributes, under a heading row, above one footer row. */
    private static final int BODY_TOP = 20;
    /** The attribute rows: no heading, 16 high, scrolled. */
    private static final int ROW_TOP = 24;
    private static final int ATTR_ROW = 16;
    private static final int ATTR_VISIBLE = 8;
    private static final int NAME_X = 8;
    /** The points column's right edge: the values are right-aligned to it. */
    private static final int VALUE_RIGHT = 164;
    /** Room kept for the widest value ("10 → 12") left of {@link #VALUE_RIGHT}. */
    private static final int VALUE_ROOM = 40;
    private static final int MINUS_X = 168;
    private static final int PLUS_X = 184;
    private static final int SMALL = 14;
    private static final int STATUS_Y = 160;
    private static final int BUTTONS_Y = 176;
    /** The build tabs on the panel's left edge (RD-14): how far they stick out, their size and gap. */
    private static final int TAB_OUT = 22;
    private static final int TAB_HEIGHT = 22;
    private static final int TAB_TOP = 22;
    private static final int TAB_GAP = 2;
    private static final int MARK_SIZE = 3;
    /** Shift with + or −: up to this many points at once. */
    private static final int SHIFT_POINTS = 5;
    /** The vanilla panel texture's height; the panel is stretched by repeating a plain middle band. */
    private static final int TEXTURE_HEIGHT = 166;
    private static final int TEXTURE_WIDTH = 248;
    private static final int TEXTURE_BOTTOM = 36;
    /** The stat preview panel right of the altar panel. */
    private static final int PREVIEW_GAP = 4;
    private static final int PREVIEW_WIDTH = 196;
    private static final int PREVIEW_LINE = 10;
    private static final int STAR_SIZE = 7;
    /** The star's pixels, top to bottom; symmetric left to right. */
    private static final String[] STAR = {
            "...#...",
            "...#...",
            "#######",
            ".#####.",
            "..###..",
            ".##.##.",
            ".#...#."};

    private static final int APPLY = 1;
    private static final int RESET = 5;
    private static final int PREVIEW_UP = 15;
    private static final int PREVIEW_DOWN = 16;
    private static final int PREVIEW_TOGGLE = 17;
    private static final int ATTR_UP = 28;
    private static final int ATTR_DOWN = 29;
    /** The discard prompt's size; it opens over the altar panel. */
    private static final int PROMPT_WIDTH = 200;
    private static final int PROMPT_HEIGHT = 74;
    private static final int PROMPT_OK = 24;
    private static final int PROMPT_CANCEL = 25;
    private static final int ADD = 100;
    private static final int REMOVE = 200;

    private final GuiButton[] addButtons = new GuiButton[ATTR_VISIBLE];
    private final GuiButton[] removeButtons = new GuiButton[ATTR_VISIBLE];
    private GuiButton applyButton;
    private GuiButton previewUpButton;
    private GuiButton previewDownButton;
    private GuiButton previewToggleButton;
    /** The screen is too narrow for the preview beside the altar panel; it shows in the rows' place. */
    private boolean compact;
    /** In compact mode: the preview is shown in place of the attribute rows. */
    private boolean previewShown;
    private GuiButton resetButton;
    private GuiButton attrUpButton;
    private GuiButton attrDownButton;
    /** The first attribute row shown. */
    private int attrScroll;
    /** The last altar view checked for a successful Apply, so its sound plays once. */
    private AltarViewMessage soundedView;
    /** The slot a click asked for while edits would be lost; the discard prompt decides. -1: no prompt open. */
    private int pendingBuild = -1;
    /** Where the level and the unspent points are drawn, for their hover text (left, top, right, bottom). */
    private final int[] levelArea = new int[4];
    private final int[] pointsArea = new int[4];
    private GuiButton promptOk;
    private GuiButton promptCancel;
    /** The first stat the preview panel shows; the mouse wheel over the panel moves it. */
    private int previewScroll;
    /** Whether the last drawn preview left stats below the panel's bottom. */
    private boolean previewMoreBelow;
    /** The drawn preview entries, {x, y, width, height} relative to the panel, and their hover text. */
    private final List<int[]> previewAreas = new ArrayList<int[]>();
    private final List<List<String>> previewHovers = new ArrayList<List<String>>();

    AltarScreen() {
        super(new ScreenContainer());
        xSize = 204;
        ySize = 200;
    }

    @Override
    public void initGui() {
        super.initGui();
        // Centre the altar panel and the preview panel together. On a screen too narrow for both
        // (a 320-wide screen), centre the altar panel alone; the preview then opens in the rows' place.
        // The build tabs stick out left of the panel; they count in the width to centre.
        compact = width < TAB_OUT + xSize + PREVIEW_GAP + PREVIEW_WIDTH;
        int whole = TAB_OUT + (compact ? xSize : xSize + PREVIEW_GAP + PREVIEW_WIDTH);
        guiLeft = Math.max(TAB_OUT, (width - whole) / 2 + TAB_OUT);
        Keyboard.enableRepeatEvents(true);
        buttonList.clear();
        for (int i = 0; i < ATTR_VISIBLE; i++) {
            int y = guiTop + ROW_TOP + i * ATTR_ROW + (ATTR_ROW - SMALL) / 2;
            removeButtons[i] = addButton(new SymbolButton(REMOVE + i, guiLeft + MINUS_X, y, SMALL, SMALL, SymbolButton.Symbol.MINUS));
            addButtons[i] = addButton(new SymbolButton(ADD + i, guiLeft + PLUS_X, y, SMALL, SMALL, SymbolButton.Symbol.PLUS));
        }
        // The attribute rows scroll: these arrows sit in the footer under the − and + columns.
        attrUpButton = addButton(new SymbolButton(ATTR_UP, guiLeft + MINUS_X, guiTop + BUTTONS_Y + 3, SMALL, SMALL, SymbolButton.Symbol.UP));
        attrDownButton = addButton(new SymbolButton(ATTR_DOWN, guiLeft + PLUS_X, guiTop + BUTTONS_Y + 3, SMALL, SMALL, SymbolButton.Symbol.DOWN));
        // One footer row. Apply is wider: during the cooldown it shows the time left ("Apply in 29:59").
        // Escape closes the altar, as in vanilla, so there is no Cancel button.
        applyButton = addButton(new GuiButton(APPLY, guiLeft + 8, guiTop + BUTTONS_Y, 76, 20, I18n.format("gui.yourlevelingsystem.altar.apply")));
        // Reset is an icon; its hover names it.
        resetButton = addButton(new SymbolButton(RESET, guiLeft + 88, guiTop + BUTTONS_Y, 20, 20, SymbolButton.Symbol.RESET));
        int previewRight = guiLeft + previewLeft() + previewWidth();
        previewUpButton = addButton(new SymbolButton(PREVIEW_UP, previewRight - 32, guiTop + previewBottom() - SMALL - 2, SMALL, SMALL, SymbolButton.Symbol.UP));
        previewDownButton = addButton(new SymbolButton(PREVIEW_DOWN, previewRight - 16, guiTop + previewBottom() - SMALL - 2, SMALL, SMALL, SymbolButton.Symbol.DOWN));
        // Compact mode: Preview / Points sits in the footer, right of Reset.
        previewToggleButton = addButton(new GuiButton(PREVIEW_TOGGLE, guiLeft + 112, guiTop + BUTTONS_Y, 52, 20, ""));
        previewUpButton.visible = false;
        previewDownButton.visible = false;
        int promptLeft = guiLeft + (xSize - PROMPT_WIDTH) / 2;
        int promptTop = guiTop + 60;
        promptOk = new GuiButton(PROMPT_OK, promptLeft + 10, promptTop + 46, 86, 20, I18n.format("gui.yourlevelingsystem.altar.discard"));
        promptCancel = new GuiButton(PROMPT_CANCEL, promptLeft + PROMPT_WIDTH - 96, promptTop + 46, 86, 20,
                I18n.format("gui.yourlevelingsystem.altar.keep_editing"));
        updateButtons();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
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
        int attributes = view == null ? 0 : view.rows().size();
        attrScroll = Math.max(0, Math.min(attrScroll, attributes - ATTR_VISIBLE));
        for (int i = 0; i < ATTR_VISIBLE; i++) {
            int index = attrScroll + i;
            AltarViewMessage.Row row = index < attributes && !rowsHidden() ? view.rows().get(index) : null;
            addButtons[i].visible = row != null && row.known();
            removeButtons[i].visible = row != null && row.known();
            if (row != null) {
                addButtons[i].enabled = view.unspent() > 0;
                removeButtons[i].enabled = row.staged() > 0;
            }
        }
        attrUpButton.visible = !rowsHidden() && attributes > ATTR_VISIBLE;
        attrDownButton.visible = attrUpButton.visible;
        attrUpButton.enabled = attrScroll > 0;
        attrDownButton.enabled = attrScroll < attributes - ATTR_VISIBLE;
        boolean viewKnown = view != null;

        // Something to apply only when the staged build differs from the applied one, or when it
        // switches to another slot: Apply then also selects that slot.
        boolean changes = viewKnown && (differs(view) || view.stagedSlot() != view.selectedSlot());
        // A respec waits for the cooldown; new points can be applied at any time.
        boolean respecWaits = changes && respecWaits(view);
        applyButton.enabled = changes && !respecWaits;
        applyButton.displayString = applyLabel(view, respecWaits);
        // Nothing to respec with no points allocated; the server refuses a respec during the cooldown.
        resetButton.enabled = viewKnown && appliedTotal(view) > 0 && respecStatus(view).kind != RespecStatus.Kind.COOLDOWN;

        // The arrows show only when the preview does not fit; the mouse wheel over the panel does the same.
        boolean scrolls = previewVisible() && (previewScroll > 0 || previewMoreBelow);
        previewUpButton.y = guiTop + previewBottom() - SMALL - 2;
        previewDownButton.y = previewUpButton.y;
        previewUpButton.visible = scrolls;
        previewDownButton.visible = scrolls;
        previewUpButton.enabled = previewScroll > 0;
        previewDownButton.enabled = previewMoreBelow;

        previewToggleButton.visible = compact;
        previewToggleButton.displayString = I18n.format(previewShown
                ? "gui.yourlevelingsystem.altar.points" : "gui.yourlevelingsystem.altar.preview");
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

    /** Hand edits on top of the staged slot: added points, or a staged reset. Switching slots drops them. */
    private static boolean edited(AltarViewMessage view) {
        return view.edited() || view.baseKind() == StagedBuild.BaseKind.RESET;
    }

    /** The build tab under the pointer, or -1. No tabs when the server turned build slots off. */
    private int buildAt(AltarViewMessage view, int mouseX, int mouseY) {
        if (view == null || view.slots().isEmpty()) {
            return -1;
        }
        int x = mouseX - guiLeft;
        int y = mouseY - guiTop - TAB_TOP;
        if (x < -TAB_OUT || x >= 0 || y < 0 || y % (TAB_HEIGHT + TAB_GAP) >= TAB_HEIGHT) {
            return -1;
        }
        int index = y / (TAB_HEIGHT + TAB_GAP);
        return index < BuildSlots.COUNT ? index : -1;
    }

    /** A slot row clicked: stages it, or asks first when hand edits would be lost. */
    private void chooseBuild(AltarViewMessage view, int index) {
        if (index == view.stagedSlot() && !edited(view)) {
            return;
        }
        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        if (edited(view)) {
            pendingBuild = index;
            return;
        }
        switchBuild(index);
    }

    /** Stages the slot's build; the applied slot drops every staged change. */
    private void switchBuild(int index) {
        edit(AltarEditMessage.Action.STAGE_SLOT, String.valueOf(index));
        previewScroll = 0;
    }

    /**
     * The build tabs on the panel's left edge, numbered 1 to 3 (RD-14). The staged tab is light and
     * joins the panel; the others sit a little behind it. A gold bar marks the applied slot and a dot
     * a staged slot with hand edits. No tabs when the server turned build slots off.
     */
    private void drawBuilds(AltarViewMessage view, int mouseX, int mouseY) {
        if (view.slots().isEmpty()) {
            return;
        }
        boolean edited = edited(view);
        int hovered = pendingBuild < 0 ? buildAt(view, mouseX, mouseY) : -1;
        for (int index = 0; index < BuildSlots.COUNT; index++) {
            int top = TAB_TOP + index * (TAB_HEIGHT + TAB_GAP);
            boolean staged = index == view.stagedSlot();
            int left = staged ? -TAB_OUT : -TAB_OUT + 3;
            int right = staged ? 3 : 0;
            int bottom = top + TAB_HEIGHT;
            int fill = staged ? 0xFFC6C6C6 : index == hovered ? 0xFFB4B4B4 : 0xFF9A9A9A;
            Gui.drawRect(left, top, right, bottom, 0xFF000000);
            Gui.drawRect(left + 1, top + 1, right - (staged ? 0 : 1), bottom - 1, fill);
            Gui.drawRect(left + 1, top + 1, right - (staged ? 0 : 1), top + 2, 0xFFFFFFFF);
            Gui.drawRect(left + 1, top + 1, left + 2, bottom - 1, 0xFFFFFFFF);
            Gui.drawRect(left + 2, bottom - 2, right - (staged ? 0 : 1), bottom - 1, 0xFF555555);
            if (index == view.selectedSlot()) {
                Gui.drawRect(left + 3, top + 4, left + 5, bottom - 4, 0xFFE0B030);
            }
            if (staged && edited) {
                int markLeft = right - 4 - MARK_SIZE;
                Gui.drawRect(markLeft, top + 4, markLeft + MARK_SIZE, top + 4 + MARK_SIZE, 0xFF404040);
            }
            boolean fits = index >= view.slots().size() || view.slots().get(index).fit() == BuildCheck.OK;
            String number = String.valueOf(index + 1);
            int center = (left + 1 + right - (staged ? 0 : 1)) / 2;
            fontRenderer.drawString(number, center - fontRenderer.getStringWidth(number) / 2 + 1, top + (TAB_HEIGHT - 8) / 2,
                    fits ? 0x404040 : 0xA02020);
        }
    }

    private static String slotName(int index) {
        return I18n.format("gui.yourlevelingsystem.altar.slot", index + 1);
    }

    /** The hover text of a slot row: its points, whether it is applied, and the modified mark. */
    private List<String> buildHover(AltarViewMessage view, int index) {
        int points = index < view.slots().size() ? view.slots().get(index).points() : 0;
        StringBuilder detail = new StringBuilder();
        if (index == view.selectedSlot()) {
            detail.append(text("slot.applied")).append(' ');
        }
        detail.append(points == 0 ? text("slot.empty") : I18n.format("gui.yourlevelingsystem.hover.slot.detail", points));
        if (index == view.stagedSlot() && edited(view)) {
            detail.append(' ').append(text("build.modified"));
        }
        String reason = index < view.slots().size() && view.slots().get(index).fit() != BuildCheck.OK
                ? I18n.format("gui.yourlevelingsystem.altar.result." + view.slots().get(index).fit().name().toLowerCase(Locale.ROOT)) : null;
        return hoverText(slotName(index), detail.toString(), reason);
    }

    /** A staged respec (it lowers an applied attribute) waits while the respec cooldown runs. */
    private static boolean respecWaits(AltarViewMessage view) {
        return view != null && view.respec() && respecStatus(view).kind == RespecStatus.Kind.COOLDOWN;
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

    /** The text cut to the width, ending in "..." when it was cut. */
    private String shorten(String text, int width) {
        if (fontRenderer.getStringWidth(text) <= width) {
            return text;
        }
        return fontRenderer.trimStringToWidth(text, Math.max(0, width - fontRenderer.getStringWidth("..."))) + "...";
    }

    /** Whether the preview is drawn: beside the panel; in compact mode, when shown. */
    private boolean previewVisible() {
        return !compact || previewShown;
    }

    /** Whether the attribute rows give their place to the preview (compact mode only). */
    private boolean rowsHidden() {
        return compact && previewShown;
    }

    /** The preview's left edge, top, width and bottom, relative to the altar panel. */
    private int previewLeft() {
        return !compact ? xSize + PREVIEW_GAP : 4;
    }

    private int previewTop() {
        return !compact ? 0 : ROW_TOP - 2;
    }

    private int previewWidth() {
        return !compact ? PREVIEW_WIDTH : xSize - 8;
    }

    private static int appliedTotal(AltarViewMessage view) {
        int total = 0;
        for (AltarViewMessage.Row row : view.rows()) {
            total += row.current();
        }
        return total;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        AltarViewMessage view = ClientState.altarView();
        switch (button.id) {
            case APPLY:
                YlsNetwork.CHANNEL.sendToServer(new AltarApplyMessage());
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
            case RESET:
                edit(AltarEditMessage.Action.STAGE_RESET, "");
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
        }
    }

    /** Discard: drops the hand edits and stages the slot the click asked for. */
    private void confirmPrompt() {
        if (pendingBuild >= 0) {
            switchBuild(pendingBuild);
        }
        pendingBuild = -1;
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

    private static void edit(AltarEditMessage.Action action, String target) {
        YlsNetwork.CHANNEL.sendToServer(new AltarEditMessage(action, target));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (pendingBuild >= 0) {
            // Escape closes the prompt, not the altar; Enter discards.
            if (keyCode == Keyboard.KEY_ESCAPE) {
                pendingBuild = -1;
            } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                confirmPrompt();
            }
            updateButtons();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0 || pendingBuild >= 0) {
            return;
        }
        int mouseX = Mouse.getEventX() * width / mc.displayWidth;
        if (!rowsHidden() && mouseX >= guiLeft && mouseX < guiLeft + xSize) {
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
        // The prompt takes every click while open, so nothing under it is pressed.
        if (pendingBuild >= 0) {
            if (mouseButton == 0 && promptOk.mousePressed(mc, mouseX, mouseY)) {
                promptOk.playPressSound(mc.getSoundHandler());
                confirmPrompt();
            } else if (mouseButton == 0 && promptCancel.mousePressed(mc, mouseX, mouseY)) {
                promptCancel.playPressSound(mc.getSoundHandler());
                pendingBuild = -1;
            }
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
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        boolean covered = pendingBuild >= 0;
        // Under the open prompt no button lights up.
        super.drawScreen(covered ? -1000 : mouseX, covered ? -1000 : mouseY, partialTicks);
        GlStateManager.disableLighting();
        if (covered) {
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

    /** The discard prompt over a dimmed altar: title, what is lost, Discard and Keep editing. */
    private void drawPrompt(int mouseX, int mouseY, float partialTicks) {
        // Lifted above the item icons and drawn without the depth test, so the icons are dimmed too.
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, 0.0F, 300.0F);
        GlStateManager.disableDepth();
        Gui.drawRect(0, 0, width, height, 0x80000000);
        GlStateManager.enableDepth();
        int left = guiLeft + (xSize - PROMPT_WIDTH) / 2;
        int top = guiTop + 60;
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(BACKGROUND);
        // The altar panel's texture, cut to the prompt's size at its right and bottom edges.
        drawTexturedModalRect(left, top, 0, 0, PROMPT_WIDTH - 4, PROMPT_HEIGHT - 4);
        drawTexturedModalRect(left + PROMPT_WIDTH - 4, top, TEXTURE_WIDTH - 4, 0, 4, PROMPT_HEIGHT - 4);
        drawTexturedModalRect(left, top + PROMPT_HEIGHT - 4, 0, TEXTURE_HEIGHT - 4, PROMPT_WIDTH - 4, 4);
        drawTexturedModalRect(left + PROMPT_WIDTH - 4, top + PROMPT_HEIGHT - 4, TEXTURE_WIDTH - 4, TEXTURE_HEIGHT - 4, 4, 4);
        fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.prompt.discard"), left + 10, top + 9, 0x404040);
        AltarViewMessage view = ClientState.altarView();
        String name = slotName(view == null ? 0 : view.stagedSlot());
        List<String> lines = fontRenderer.listFormattedStringToWidth(
                I18n.format("gui.yourlevelingsystem.altar.discard.detail", name), PROMPT_WIDTH - 20);
        for (int i = 0; i < lines.size() && i < 2; i++) {
            fontRenderer.drawString(lines.get(i), left + 10, top + 23 + i * 10, 0x404040);
        }
        promptOk.drawButton(mc, mouseX, mouseY, partialTicks);
        promptCancel.drawButton(mc, mouseX, mouseY, partialTicks);
        GlStateManager.popMatrix();
    }

    /** The hover text of a button: what it does and, when it is unavailable, why. */
    private List<String> hover(GuiButton button) {
        AltarViewMessage view = ClientState.altarView();
        int id = button.id;
        boolean off = !button.enabled;
        if (id >= ADD && id < ADD + ATTR_VISIBLE || id >= REMOVE && id < REMOVE + ATTR_VISIBLE) {
            // + and − need no words; the attribute's own hover says what it is.
            return null;
        }
        String title = button.displayString;
        switch (id) {
            case APPLY: {
                String reason = !off ? null : respecWaits(view)
                        ? I18n.format("gui.yourlevelingsystem.hover.reset.cooldown", clock(respecStatus(view).ticks)) : text("nothing_staged");
                return hoverText(I18n.format("gui.yourlevelingsystem.altar.apply"), text("apply.detail"), reason);
            }
            case RESET: {
                title = I18n.format("gui.yourlevelingsystem.altar.reset");
                RespecStatus status = view == null ? null : respecStatus(view);
                String cooldown = status != null && status.kind == RespecStatus.Kind.COOLDOWN
                        ? I18n.format("gui.yourlevelingsystem.hover.reset.cooldown", clock(status.ticks)) : null;
                String reason = cooldown != null ? cooldown : off && view != null ? text("reset.nothing") : null;
                return hoverText(title, text("reset.detail"), reason);
            }
            case PREVIEW_UP:
                return hoverText(text("scroll_up"), text("scroll.detail"), off ? text("nothing_above") : null);
            case PREVIEW_DOWN:
                return hoverText(text("scroll_down"), text("scroll.detail"), off ? text("nothing_below") : null);
            case PREVIEW_TOGGLE:
                return previewShown
                        ? hoverText(title, text("points.detail"), null)
                        : hoverText(title, text("preview.detail"), null);
            case ATTR_UP:
            case ATTR_DOWN:
                return hoverText(text("attributes_scroll"), text("attributes_scroll.detail"), null);
            default:
                return null;
        }
    }

    private List<String> hover(String key, String detail, String reasonKey) {
        return hoverText(text(key), detail, reasonKey == null ? null : text(reasonKey));
    }

    private List<String> hoverText(String title, String detail, String reason) {
        return HoverText.of(fontRenderer, title, detail, reason, HoverText.widthFor(this.width));
    }

    private static String text(String key) {
        return I18n.format("gui.yourlevelingsystem.hover." + key);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(BACKGROUND);
        int top = TEXTURE_HEIGHT - TEXTURE_BOTTOM;
        // The texture is wider than the panel: its left part, then its own 4-pixel right edge.
        int body = xSize - 4;
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, body, top);
        drawTexturedModalRect(guiLeft, guiTop + top, 0, 30, body, ySize - TEXTURE_HEIGHT);
        drawTexturedModalRect(guiLeft, guiTop + ySize - TEXTURE_BOTTOM, 0, top, body, TEXTURE_BOTTOM);
        drawTexturedModalRect(guiLeft + body, guiTop, TEXTURE_WIDTH - 4, 0, 4, top);
        drawTexturedModalRect(guiLeft + body, guiTop + top, TEXTURE_WIDTH - 4, 30, 4, ySize - TEXTURE_HEIGHT);
        drawTexturedModalRect(guiLeft + body, guiTop + ySize - TEXTURE_BOTTOM, TEXTURE_WIDTH - 4, top, 4, TEXTURE_BOTTOM);
        // The preview panel's background goes here, under the buttons, so its scroll arrows stay bright.
        if (previewVisible()) {
            int left = guiLeft + previewLeft();
            Gui.drawRect(left, guiTop + previewTop(), left + previewWidth(), guiTop + previewBottom(), 0xC0101010);
        }
    }

    /** The panel's bottom, relative to the altar's top: the altar panel's height, or above the status line. */
    private int previewBottom() {
        return !compact ? ySize : STATUS_Y - 2;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        AltarViewMessage view = ClientState.altarView();
        if (view == null) {
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.waiting"), 8, 18, 0x404040);
            return;
        }
        drawProgress(view);
        if (previewVisible()) {
            drawPreview(view);
        }
        drawBuilds(view, mouseX, mouseY);
        if (!rowsHidden()) {
            drawRows(view);
        }
        String status = statusText(view);
        if (status != null) {
            // The status sits under the attribute rows.
            fontRenderer.drawString(fontRenderer.trimStringToWidth(status, xSize - 8 - NAME_X), NAME_X, STATUS_Y, 0xA02020);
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
     * "Level 7" at the top left and the unspent points at the top right, each with hover text (the
     * XP; the allocated points).
     */
    private void drawProgress(AltarViewMessage view) {
        String level = I18n.format("gui.yourlevelingsystem.altar.level", view.level());
        fontRenderer.drawString(level, 8, 6, 0x404040);
        setArea(levelArea, 8, 6, fontRenderer.getStringWidth(level));
        int appliedTotal = appliedTotal(view);
        int stagedTotal = 0;
        for (AltarViewMessage.Row row : view.rows()) {
            stagedTotal += row.result();
        }
        boolean changes = view.appliedUnspent() != view.unspent();
        // A star and the points left after the staged changes; the hover gives the rest.
        String points = String.valueOf(view.unspent());
        int numberX = xSize - 8 - fontRenderer.getStringWidth(points);
        int starX = numberX - STAR_SIZE - 2;
        drawStar(starX, 6);
        // Green when the build gains points, red when it loses them (a respec), as the attribute rows.
        fontRenderer.drawString(points, numberX, 6, changes ? changeColor(appliedTotal, stagedTotal) : 0x404040);
        setArea(pointsArea, starX, 6, xSize - 8 - starX);
    }

    /** The skill point star, 7 pixels square, in gold with a darker shadow, at the text's top. */
    private static void drawStar(int x, int y) {
        for (int pass = 1; pass >= 0; pass--) {
            int color = pass == 1 ? 0xFF6B4A0A : 0xFFFFC21A;
            for (int row = 0; row < STAR.length; row++) {
                String line = STAR[row];
                for (int column = 0; column < line.length(); column++) {
                    if (line.charAt(column) == '#') {
                        Gui.drawRect(x + column + pass, y + row + pass, x + column + pass + 1, y + row + pass + 1, color);
                    }
                }
            }
        }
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
            return hoverText(title, null, null);
        }
        String detail = state.atCap() ? text("level.max")
                : I18n.format("gui.yourlevelingsystem.hover.level.detail", state.xpIntoLevel(), state.xpForNextLevel());
        return hoverText(title, detail, null);
    }

    /**
     * The penalty hover of a weapon whose requirement the staged build misses: each missed
     * requirement with the points it needs and has, then the penalty. Null when all are met.
     */
    private String missedRequirements(AltarViewMessage view, WeaponRule rule, Allocation staged, WeaponRules weapons) {
        StringBuilder needs = new StringBuilder();
        for (Map.Entry<String, Integer> requirement : rule.requirements().entrySet()) {
            if (rule.meets(requirement.getKey(), staged)) {
                continue;
            }
            String name = requirement.getKey();
            for (AltarViewMessage.Row row : view.rows()) {
                if (row.id().equals(requirement.getKey())) {
                    name = row.displayName();
                }
            }
            needs.append(needs.length() == 0 ? "" : ", ").append(I18n.format("gui.yourlevelingsystem.hover.weapon.need",
                    name, requirement.getValue(), staged.points(requirement.getKey())));
        }
        return needs.length() == 0 ? null : I18n.format("gui.yourlevelingsystem.hover.weapon.penalty",
                needs.toString(), PreviewText.number(weapons.requirementPenalty() * 100));
    }

    /** The unspent points' hover: the allocated points, now and after Apply. */
    private List<String> pointsHover(AltarViewMessage view) {
        int appliedTotal = appliedTotal(view);
        int stagedTotal = 0;
        for (AltarViewMessage.Row row : view.rows()) {
            stagedTotal += row.result();
        }
        boolean changes = appliedTotal != stagedTotal;
        String detail = changes
                ? I18n.format("gui.yourlevelingsystem.hover.unspent.points_change", view.appliedUnspent(), view.unspent())
                : null;
        List<String> lines = hoverText(text("unspent.title"), detail, null);
        String allocated = changes
                ? I18n.format("gui.yourlevelingsystem.hover.unspent.change", appliedTotal, stagedTotal)
                : I18n.format("gui.yourlevelingsystem.hover.unspent.detail", appliedTotal);
        lines.add(TextFormatting.GRAY + allocated);
        return lines;
    }

    /** Ticks as h:mm:ss or m:ss, rounded up, so 0:00 shows only when the timer has ended. */
    private static String clock(long ticks) {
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
                return NAME_X + AttributeIcons.SIZE + 3;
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
                AttributeIcons.draw(row.id(), NAME_X, y);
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
     * The preview panel, right of the altar panel: the held and hotbar weapons' bonus now and after
     * Apply, then the live and proposed value of each stat the staged build changes.
     */
    private void drawPreview(AltarViewMessage view) {
        int left = previewLeft();
        int top = previewTop();
        int bottom = previewBottom();
        int x = left + 5;
        int width = previewWidth() - 10;
        List<PanelEntry> entries = panelEntries(view, width);
        // The scroll arrows sit at the panel's bottom; the lines stop above them.
        bottom -= SMALL + 4;
        previewMoreBelow = false;
        previewAreas.clear();
        previewHovers.clear();
        previewScroll = Math.max(0, Math.min(previewScroll, entries.size() - 1));
        int y = top + 6;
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
                String right = entry.rights.get(i);
                if (right != null) {
                    fontRenderer.drawString(right, x + width - fontRenderer.getStringWidth(right), y + i * PREVIEW_LINE, entry.rightColors.get(i));
                }
            }
            y += height + entry.gap;
        }
    }

    /** One block of the preview panel: its lines, already fitted to the panel, and their colours. */
    private static final class PanelEntry {

        final List<String> texts = new ArrayList<String>();
        final List<Integer> colors = new ArrayList<Integer>();
        /** Text drawn at the right end of each line, or null. */
        final List<String> rights = new ArrayList<String>();
        final List<Integer> rightColors = new ArrayList<Integer>();
        /** What the entry's lines mean, shown when the pointer is on it; null for none. */
        List<String> hover;
        /** The space below the entry. */
        int gap = 2;

        void add(String text, int color) {
            texts.add(text);
            colors.add(color);
            rights.add(null);
            rightColors.add(0);
        }

        /** One line: a white name at the left, already fitted, and {@code value} at the right. */
        void addPair(String name, String value, int valueColor) {
            texts.add(name);
            colors.add(0xFFFFFF);
            rights.add(value);
            rightColors.add(valueColor);
        }
    }

    private List<PanelEntry> panelEntries(AltarViewMessage view, int width) {
        List<PanelEntry> entries = new ArrayList<PanelEntry>();
        addWeaponEntries(view, width, entries);
        List<AltarViewMessage.PreviewRow> previews = view.previews();
        // The hint only while nothing is staged; a staged change with no stat lines shows the weapons alone.
        if (previews.isEmpty() && !differs(view)) {
            PanelEntry hint = new PanelEntry();
            hint.gap = 4;
            for (String line : fontRenderer.listFormattedStringToWidth(I18n.format("gui.yourlevelingsystem.altar.preview.none"), width)) {
                hint.add(line, 0xA0A0A0);
            }
            entries.add(hint);
        }
        for (AltarViewMessage.PreviewRow preview : previews) {
            // One line: the name, then "now → after"; what the numbers mean is in the hover.
            PanelEntry entry = new PanelEntry();
            double difference = preview.proposed() - preview.live();
            String values = I18n.format("gui.yourlevelingsystem.altar.preview.values",
                    PreviewText.number(preview.live()), PreviewText.number(preview.proposed()));
            entry.addPair(shorten(preview.displayName(), width - fontRenderer.getStringWidth(values) - 4), values,
                    PreviewText.valueColor(difference, preview.higherIsBetter(), preview.fallback()));
            String label = modeLabel(preview);
            String detail = label == null ? text("stat.detail") : label + ". " + text("stat.detail");
            entry.hover = hoverText(preview.displayName(), detail, null);
            entries.add(entry);
        }
        return entries;
    }

    /**
     * One entry per configured weapon in the main hand and the hotbar, the held one first, each item
     * once: its bonus now and after Apply. Computed with the server's synced rules; display only.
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
            // The damage change the hit gets, as the server computes it: the attribute bonus, or the
            // requirement penalty when a requirement is missed.
            HitScaling nowHit = weapons.hit(rule, applied);
            HitScaling afterHit = weapons.hit(rule, staged);
            double now = (nowHit.multiplier() - 1) * 100;
            double after = (afterHit.multiplier() - 1) * 100;
            double difference = after - now;
            // Each value has its own colour: red only when a requirement is missed (the penalty); the
            // value after Apply is otherwise green or red by direction, as the stat lines; the arrow is gray.
            TextFormatting nowColor = nowHit.penalized() ? TextFormatting.RED : TextFormatting.WHITE;
            TextFormatting afterColor = afterHit.penalized() ? TextFormatting.RED
                    : difference > 0 ? TextFormatting.GREEN : difference < 0 ? TextFormatting.RED : TextFormatting.WHITE;
            String damage = difference == 0
                    ? nowColor + I18n.format("gui.yourlevelingsystem.altar.weapon.damage", PreviewText.signed(now))
                    : I18n.format("gui.yourlevelingsystem.altar.weapon.damage_change",
                            nowColor + PreviewText.signed(now) + TextFormatting.GRAY, afterColor + PreviewText.signed(after) + TextFormatting.GRAY);
            // The " (held)" mark shows only when the whole name fits with it; the hotbar shows the held slot too.
            String held = i == 0 ? I18n.format("gui.yourlevelingsystem.altar.weapon.held", "") : "";
            int nameRoom = width - fontRenderer.getStringWidth(damage) - 4;
            String name = stack.getDisplayName();
            String label = fontRenderer.getStringWidth(name + held) <= nameRoom ? name + held : shorten(name, Math.max(0, nameRoom));
            entry.addPair(label, damage, 0xAAAAAA);
            entry.hover = hoverText(stack.getDisplayName(), text("weapon.detail"), missedRequirements(view, rule, staged, weapons));
            entries.add(entry);
        }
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

    private static String modeLabel(AltarViewMessage.PreviewRow preview) {
        return StatLabels.of(preview.mode(), preview.fallback(), preview.valueName());
    }

    /** Why the last request was refused, or null: a successful Apply plays a sound instead of a message. */
    private String statusText(AltarViewMessage view) {
        if (view.result() == BuildCheck.OK) {
            return null;
        }
        return I18n.format("gui.yourlevelingsystem.altar.result." + view.result().name().toLowerCase(Locale.ROOT));
    }

    private void drawDescription(int mouseX, int mouseY) {
        AltarViewMessage view = ClientState.altarView();
        if (view == null || rowsHidden() || mouseX < guiLeft + NAME_X || mouseX >= guiLeft + VALUE_RIGHT) {
            return;
        }
        int slot = (mouseY - guiTop - ROW_TOP) / ATTR_ROW;
        int index = attrScroll + slot;
        if (mouseY < guiTop + ROW_TOP || slot >= ATTR_VISIBLE || index >= view.rows().size()) {
            return;
        }
        // The full name first, so a name cut to fit the row can still be read, then the description.
        AltarViewMessage.Row row = view.rows().get(index);
        drawHoveringText(hoverText(row.displayName(),
                row.description().isEmpty() ? null : row.description(), null), mouseX, mouseY);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
        ClientState.clearAltarView();
    }

    /** The client half of the altar session. It has no slots; the server holds the staged build. */
    private static final class ScreenContainer extends Container {

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }
}
