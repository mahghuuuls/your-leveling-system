package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.network.AltarApplyMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarEditMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarViewMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.util.ResourceLocation;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * The functional altar screen: each configured attribute with its applied and staged points, and
 * the points left. It shows what the server sends and sends intent only; the server decides every
 * outcome. Cancel and Escape close the screen, which discards the staged build on the server.
 * Temporary vanilla look; the final layout is approved later.
 */
public final class AltarScreen extends GuiContainer {

    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/demo_background.png");
    static final int ROWS_PER_PAGE = 5;
    private static final int ROW_TOP = 30;
    private static final int ROW_HEIGHT = 20;
    private static final int NAME_WIDTH = 136;

    private static final int APPLY = 1;
    private static final int CANCEL = 2;
    private static final int PREVIOUS = 3;
    private static final int NEXT = 4;
    private static final int ADD = 100;
    private static final int REMOVE = 200;

    private final GuiButton[] addButtons = new GuiButton[ROWS_PER_PAGE];
    private final GuiButton[] removeButtons = new GuiButton[ROWS_PER_PAGE];
    private GuiButton applyButton;
    private GuiButton previousButton;
    private GuiButton nextButton;
    private int page;

    AltarScreen() {
        super(new ScreenContainer());
        xSize = 248;
        ySize = 166;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.clear();
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            int y = guiTop + ROW_TOP + i * ROW_HEIGHT;
            removeButtons[i] = addButton(new GuiButton(REMOVE + i, guiLeft + 196, y, 20, 20, "-"));
            addButtons[i] = addButton(new GuiButton(ADD + i, guiLeft + 220, y, 20, 20, "+"));
        }
        applyButton = addButton(new GuiButton(APPLY, guiLeft + 8, guiTop + 142, 70, 20, I18n.format("gui.yourlevelingsystem.altar.apply")));
        addButton(new GuiButton(CANCEL, guiLeft + 82, guiTop + 142, 70, 20, I18n.format("gui.yourlevelingsystem.altar.cancel")));
        previousButton = addButton(new GuiButton(PREVIOUS, guiLeft + 196, guiTop + 142, 20, 20, "<"));
        nextButton = addButton(new GuiButton(NEXT, guiLeft + 220, guiTop + 142, 20, 20, ">"));
        updateButtons();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        updateButtons();
    }

    private void updateButtons() {
        AltarViewMessage view = ClientState.altarView();
        List<AltarViewMessage.Row> rows = view == null ? Collections.<AltarViewMessage.Row>emptyList() : view.rows();
        int pages = pageCount(rows.size());
        page = Math.min(page, pages - 1);
        boolean staged = false;
        for (AltarViewMessage.Row row : rows) {
            staged |= row.staged() > 0;
        }
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            int index = page * ROWS_PER_PAGE + i;
            boolean present = index < rows.size();
            addButtons[i].visible = present;
            removeButtons[i].visible = present;
            if (present) {
                addButtons[i].enabled = view.unspent() > 0;
                removeButtons[i].enabled = rows.get(index).staged() > 0;
            }
        }
        applyButton.enabled = staged;
        previousButton.visible = pages > 1;
        nextButton.visible = pages > 1;
        previousButton.enabled = page > 0;
        nextButton.enabled = page < pages - 1;
    }

    private static int pageCount(int rows) {
        return Math.max(1, (rows + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        AltarViewMessage view = ClientState.altarView();
        if (button.id == APPLY) {
            YlsNetwork.CHANNEL.sendToServer(new AltarApplyMessage());
        } else if (button.id == CANCEL) {
            mc.player.closeScreen();
        } else if (button.id == PREVIOUS) {
            page = Math.max(0, page - 1);
        } else if (button.id == NEXT) {
            page++;
        } else if (view != null && button.id >= ADD && button.id < ADD + ROWS_PER_PAGE) {
            send(view, AltarEditMessage.Action.ADD_POINT, button.id - ADD);
        } else if (view != null && button.id >= REMOVE && button.id < REMOVE + ROWS_PER_PAGE) {
            send(view, AltarEditMessage.Action.REMOVE_POINT, button.id - REMOVE);
        }
        updateButtons();
    }

    private void send(AltarViewMessage view, AltarEditMessage.Action action, int slot) {
        int index = page * ROWS_PER_PAGE + slot;
        if (index < view.rows().size()) {
            YlsNetwork.CHANNEL.sendToServer(new AltarEditMessage(action, view.rows().get(index).id()));
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawDescription(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(BACKGROUND);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.title"), 8, 6, 0x404040);
        AltarViewMessage view = ClientState.altarView();
        if (view == null) {
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.waiting"), 8, 18, 0x404040);
            return;
        }
        fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.level", view.level()) + "   "
                + I18n.format("gui.yourlevelingsystem.altar.unspent", view.unspent()), 8, 18, 0x404040);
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
            fontRenderer.drawString(fontRenderer.trimStringToWidth(row.displayName(), NAME_WIDTH), 8, y, 0x404040);
            String points = String.valueOf(row.applied());
            if (row.staged() > 0) {
                points += " " + I18n.format("gui.yourlevelingsystem.altar.staged", row.staged());
            }
            fontRenderer.drawString(points, 148, y, row.staged() > 0 ? 0x207020 : 0x404040);
        }
        if (pageCount(rows.size()) > 1) {
            String pages = I18n.format("gui.yourlevelingsystem.altar.page", page + 1, pageCount(rows.size()));
            fontRenderer.drawString(pages, 190 - fontRenderer.getStringWidth(pages), 148, 0x404040);
        }
        String status = statusText(view);
        if (status != null) {
            boolean ok = view.result() == BuildCheck.OK;
            fontRenderer.drawString(status, 8, 132, ok ? 0x207020 : 0xA02020);
        }
    }

    /** What the last request did, or null when there is nothing to say. */
    private static String statusText(AltarViewMessage view) {
        if (view.result() != BuildCheck.OK) {
            return I18n.format("gui.yourlevelingsystem.altar.result." + view.result().name().toLowerCase(Locale.ROOT));
        }
        if (view.event() == AltarViewMessage.Event.APPLIED) {
            return I18n.format("gui.yourlevelingsystem.altar.applied");
        }
        return null;
    }

    private void drawDescription(int mouseX, int mouseY) {
        AltarViewMessage view = ClientState.altarView();
        if (view == null || mouseX < guiLeft + 8 || mouseX >= guiLeft + 8 + NAME_WIDTH) {
            return;
        }
        int slot = (mouseY - guiTop - ROW_TOP) / ROW_HEIGHT;
        int index = page * ROWS_PER_PAGE + slot;
        if (mouseY < guiTop + ROW_TOP || slot >= ROWS_PER_PAGE || index >= view.rows().size()) {
            return;
        }
        AltarViewMessage.Row row = view.rows().get(index);
        if (!row.description().isEmpty()) {
            drawHoveringText(fontRenderer.listFormattedStringToWidth(row.description(), 200), mouseX, mouseY);
        }
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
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
