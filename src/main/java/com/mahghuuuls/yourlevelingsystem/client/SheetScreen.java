package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.core.build.Favorites;
import com.mahghuuuls.yourlevelingsystem.network.AltarViewMessage;
import com.mahghuuuls.yourlevelingsystem.network.FavoriteToggleMessage;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import com.mahghuuuls.yourlevelingsystem.network.SheetOpenMessage;
import com.mahghuuuls.yourlevelingsystem.network.StatSnapshotMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The functional character sheet: Overview (level, XP progress, allocated and unspent points,
 * respec status, favorite stats), Attributes and Stats. It shows the applied build only and has no
 * control that changes points, presets or timers; the only request it sends besides the snapshot is
 * pinning or unpinning a favorite. Every button has hover text; the shown page's tab is yellow. Vanilla look.
 */
public final class SheetScreen extends GuiScreen {

    static final int OVERVIEW = 1;
    static final int ATTRIBUTES = 2;
    static final int STATS = 3;
    static final int CLOSE = 4;
    static final int SCROLL_UP = 15;
    static final int SCROLL_DOWN = 16;
    /** Pin buttons of the visible stat rows: this plus the row's place on the page. */
    static final int PIN_FIRST = 100;

    private static final int PANEL_WIDTH = 280;
    private static final int LINE = 10;
    private static final int GAP = 4;
    private static final int PIN_WIDTH = 44;

    /** The screen to return to, the altar, or null for the world. */
    private final GuiScreen parent;
    private int page = OVERVIEW;
    private int scroll;
    private boolean moreBelow;
    private final List<String> pinIds = new ArrayList<String>();
    /** True while this sheet returns to its parent; any other close also ends the parent altar's view. */
    private boolean returningToParent;

    private SheetScreen(GuiScreen parent) {
        this.parent = parent;
    }

    /** Asks the server for a fresh snapshot and shows the sheet over {@code parent}, or the world when null. */
    static void open(GuiScreen parent) {
        ClientState.clearStatSnapshot();
        YlsNetwork.CHANNEL.sendToServer(new SheetOpenMessage());
        Minecraft.getMinecraft().displayGuiScreen(new SheetScreen(parent));
    }

    private int left() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int top() {
        return 20;
    }

    private int contentTop() {
        return top() + 30;
    }

    private int contentBottom() {
        return height - 34;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        int x = left();
        buttonList.add(new GuiButton(OVERVIEW, x, top(), 90, 20, I18n.format("gui.yourlevelingsystem.sheet.overview")));
        buttonList.add(new GuiButton(ATTRIBUTES, x + 95, top(), 90, 20, I18n.format("gui.yourlevelingsystem.sheet.attributes")));
        buttonList.add(new GuiButton(STATS, x + 190, top(), 90, 20, I18n.format("gui.yourlevelingsystem.sheet.stats")));
        buttonList.add(new GuiButton(CLOSE, x + PANEL_WIDTH - 90, height - 26, 90, 20, I18n.format("gui.yourlevelingsystem.sheet.close")));
        GuiButton up = new SymbolButton(SCROLL_UP, x, height - 26, 20, 20, SymbolButton.Symbol.UP);
        GuiButton down = new SymbolButton(SCROLL_DOWN, x + 24, height - 26, 20, 20, SymbolButton.Symbol.DOWN);
        buttonList.add(up);
        buttonList.add(down);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        if (!returningToParent && parent instanceof AltarScreen) {
            // The server closed the altar under the sheet (distance, block broken): its view ends too.
            ClientState.clearAltarView();
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == OVERVIEW || button.id == ATTRIBUTES || button.id == STATS) {
            page = button.id;
            scroll = 0;
        } else if (button.id == CLOSE) {
            close();
        } else if (button.id == SCROLL_UP) {
            scroll = Math.max(0, scroll - 1);
        } else if (button.id == SCROLL_DOWN && moreBelow) {
            scroll++;
        } else if (button.id >= PIN_FIRST && button.id - PIN_FIRST < pinIds.size()) {
            YlsNetwork.CHANNEL.sendToServer(new FavoriteToggleMessage(pinIds.get(button.id - PIN_FIRST)));
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE || ClientState.SHEET_KEY.isActiveAndMatches(keyCode)) {
            close();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel > 0) {
            scroll = Math.max(0, scroll - 1);
        } else if (wheel < 0 && moreBelow) {
            scroll++;
        }
    }

    private void close() {
        returningToParent = true;
        mc.displayGuiScreen(parent);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int x = left();
        drawRect(x - 6, top() + 24, x + PANEL_WIDTH + 6, contentBottom() + 4, 0xC0101010);
        List<Entry> entries = entries();
        layout(entries, x);
        int y = contentTop();
        if (scroll > 0) {
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.preview.above", scroll), x, y, 0xA0A0A0);
            y += LINE + GAP;
        }
        for (Entry entry : visible(entries)) {
            // The icon column sits left of the title; the title and details move right of it.
            int textX = x;
            int titleY = y;
            if (entry.iconColumn) {
                if (entry.iconAttribute != null) {
                    AttributeIcons.draw(entry.iconAttribute, x, y);
                }
                textX = x + AttributeIcons.SIZE + 4;
                titleY = y + (AttributeIcons.SIZE - 8) / 2;
            }
            fontRenderer.drawString(entry.title, textX, titleY, entry.titleColor);
            for (int i = 0; i < entry.details.size(); i++) {
                fontRenderer.drawString(entry.details.get(i), textX, titleY + (i + 1) * LINE, i == 0 ? entry.firstDetailColor : 0xA0A0A0);
            }
            y += entry.height() + GAP;
        }
        if (moreBelow) {
            fontRenderer.drawString(I18n.format("gui.yourlevelingsystem.altar.preview.more", entries.size() - scroll - visible(entries).size()),
                    x, contentBottom() - LINE, 0xA0A0A0);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
        for (GuiButton button : buttonList) {
            if (button.visible && button.isMouseOver()) {
                List<String> lines = hover(button, entries);
                if (lines != null) {
                    drawHoveringText(lines, mouseX, mouseY);
                }
                break;
            }
        }
    }

    /** The hover text of a button: what it does and, when it is unavailable, why. */
    private List<String> hover(GuiButton button, List<Entry> entries) {
        String title = button.displayString;
        boolean off = !button.enabled;
        switch (button.id) {
            case OVERVIEW:
                return HoverText.of(fontRenderer, title, text("overview.detail") + shown(button), null);
            case ATTRIBUTES:
                return HoverText.of(fontRenderer, title, text("attributes.detail") + shown(button), null);
            case STATS:
                return HoverText.of(fontRenderer, title, text("stats.detail") + shown(button), null);
            case CLOSE:
                return HoverText.of(fontRenderer, title, text(parent instanceof AltarScreen ? "close.altar" : "close.detail"), null);
            case SCROLL_UP:
                return HoverText.of(fontRenderer, text("scroll_up"), text("scroll.detail"), off ? text("nothing_above") : null);
            case SCROLL_DOWN:
                return HoverText.of(fontRenderer, text("scroll_down"), text("scroll.detail"), off ? text("nothing_below") : null);
            default:
                break;
        }
        int pin = button.id - PIN_FIRST;
        if (pin < 0 || pin >= pinIds.size()) {
            return null;
        }
        String name = statName(pinIds.get(pin));
        boolean pinned = favorites().contains(pinIds.get(pin));
        return HoverText.of(fontRenderer, title,
                I18n.format(pinned ? "gui.yourlevelingsystem.hover.unpin.detail" : "gui.yourlevelingsystem.hover.pin.detail", name),
                off ? I18n.format("gui.yourlevelingsystem.sheet.pin_full", Favorites.MAX) : null);
    }

    private String shown(GuiButton tab) {
        return tab.id == page ? " " + text("tab_shown") : "";
    }

    private static String statName(String id) {
        StatSnapshotMessage snapshot = ClientState.statSnapshot();
        StatSnapshotMessage.StatRow row = snapshot == null ? null : find(snapshot, id);
        return row == null ? id : row.displayName();
    }

    private static String text(String key) {
        return I18n.format("gui.yourlevelingsystem.hover." + key);
    }

    /** Places the pin buttons of the visible stat rows and sets {@link #moreBelow}. */
    private void layout(List<Entry> entries, int x) {
        List<Entry> shown = visible(entries);
        moreBelow = scroll + shown.size() < entries.size();
        buttonList.removeIf(button -> button.id >= PIN_FIRST);
        pinIds.clear();
        int y = contentTop() + (scroll > 0 ? LINE + GAP : 0);
        for (Entry entry : shown) {
            if (entry.pinId != null) {
                Favorites favorites = favorites();
                boolean pinned = favorites.contains(entry.pinId);
                String label = I18n.format(pinned ? "gui.yourlevelingsystem.sheet.unpin" : "gui.yourlevelingsystem.sheet.pin");
                GuiButton pin = new GuiButton(PIN_FIRST + pinIds.size(), x + PANEL_WIDTH - PIN_WIDTH, y, PIN_WIDTH, 16, label);
                pin.enabled = pinned || favorites.size() < Favorites.MAX;
                buttonList.add(pin);
                pinIds.add(entry.pinId);
            }
            y += entry.height() + GAP;
        }
        for (GuiButton button : buttonList) {
            if (button.id == SCROLL_UP) {
                button.enabled = scroll > 0;
            } else if (button.id == SCROLL_DOWN) {
                button.enabled = moreBelow;
            } else if (button.id == OVERVIEW || button.id == ATTRIBUTES || button.id == STATS) {
                // The shown page's tab stays bright, with a yellow label: selected, not unavailable.
                button.enabled = true;
                button.packedFGColour = button.id == page ? 0xFFFF55 : 0;
            }
        }
    }

    /** The entries from the scroll position that fit, keeping a line free for the "more below" hint. */
    private List<Entry> visible(List<Entry> entries) {
        scroll = Math.max(0, Math.min(scroll, Math.max(0, entries.size() - 1)));
        List<Entry> shown = new ArrayList<Entry>();
        int y = contentTop() + (scroll > 0 ? LINE + GAP : 0);
        for (int i = scroll; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            boolean last = i == entries.size() - 1;
            if (!shown.isEmpty() && y + entry.height() + (last ? 0 : LINE + GAP) > contentBottom()) {
                break;
            }
            shown.add(entry);
            y += entry.height() + GAP;
        }
        return shown;
    }

    private static Favorites favorites() {
        PlayerStateMessage state = ClientState.playerState();
        return state == null ? Favorites.none() : state.favorites();
    }

    private List<Entry> entries() {
        PlayerStateMessage state = ClientState.playerState();
        StatSnapshotMessage snapshot = ClientState.statSnapshot();
        if (state == null || (page != OVERVIEW && snapshot == null)) {
            return Collections.singletonList(new Entry(I18n.format("gui.yourlevelingsystem.sheet.loading"), 0xFFFFFF));
        }
        if (page == ATTRIBUTES) {
            return attributeEntries(snapshot);
        }
        if (page == STATS) {
            return statEntries(snapshot, false);
        }
        return overviewEntries(state, snapshot);
    }

    private List<Entry> overviewEntries(PlayerStateMessage state, StatSnapshotMessage snapshot) {
        List<Entry> entries = new ArrayList<Entry>();
        entries.add(new Entry(I18n.format(state.atCap() ? "gui.yourlevelingsystem.sheet.level_max" : "gui.yourlevelingsystem.sheet.level",
                state.level()), 0xFFFFFF)
                .detail(state.atCap() ? I18n.format("gui.yourlevelingsystem.sheet.xp_max")
                        : I18n.format("gui.yourlevelingsystem.sheet.xp", state.xpIntoLevel(), state.xpForNextLevel()), 0xA0A0A0));
        entries.add(new Entry(I18n.format("gui.yourlevelingsystem.sheet.points", state.applied().total(), state.unspent()), 0xFFFFFF));
        AltarViewMessage altar = ClientState.altarView();
        if (parent instanceof AltarScreen && altar != null && AltarScreen.staged(altar)) {
            entries.add(new Entry(I18n.format("gui.yourlevelingsystem.sheet.staged_note"), 0xA0A0A0));
        }
        RespecStatus status = RespecStatus.of(ClientState.playerStateTicksLeft(state.cooldownTicksLeft()));
        Entry respec;
        if (status.kind == RespecStatus.Kind.COOLDOWN) {
            respec = new Entry(I18n.format("gui.yourlevelingsystem.sheet.respec_cooldown", AltarScreen.clock(status.ticks)), 0xFFFF55);
        } else {
            respec = new Entry(I18n.format("gui.yourlevelingsystem.sheet.respec_available"), 0x55FF55);
        }
        entries.add(respec);
        entries.add(new Entry(I18n.format("gui.yourlevelingsystem.sheet.favorites"), 0xFFFFFF));
        Favorites favorites = state.favorites();
        if (favorites.size() == 0) {
            entries.add(new Entry(I18n.format("gui.yourlevelingsystem.sheet.no_favorites"), 0xA0A0A0));
        } else if (snapshot == null) {
            entries.add(new Entry(I18n.format("gui.yourlevelingsystem.sheet.loading"), 0xA0A0A0));
        } else {
            entries.addAll(statEntries(snapshot, true));
            for (String id : favorites.asList()) {
                if (find(snapshot, id) == null) {
                    entries.add(new Entry(id, 0xA0A0A0).detail(I18n.format("gui.yourlevelingsystem.sheet.unavailable"), 0xA0A0A0).pin(id));
                }
            }
        }
        return entries;
    }

    private static StatSnapshotMessage.StatRow find(StatSnapshotMessage snapshot, String id) {
        for (StatSnapshotMessage.StatRow row : snapshot.stats()) {
            if (row.id().equals(id)) {
                return row;
            }
        }
        return null;
    }

    private List<Entry> attributeEntries(StatSnapshotMessage snapshot) {
        List<Entry> entries = new ArrayList<Entry>();
        // When any attribute has an icon, every name moves into one column, as on the altar.
        boolean iconColumn = false;
        for (StatSnapshotMessage.AttributeRow row : snapshot.attributes()) {
            iconColumn |= AttributeIcons.has(row.id());
        }
        for (StatSnapshotMessage.AttributeRow row : snapshot.attributes()) {
            Entry entry = new Entry(I18n.format("gui.yourlevelingsystem.sheet.attribute", row.displayName(), row.points()), 0xFFFFFF);
            if (iconColumn) {
                entry.iconColumn(AttributeIcons.has(row.id()) ? row.id() : null);
            }
            if (!row.description().isEmpty()) {
                for (String line : fontRenderer.listFormattedStringToWidth(row.description(), PANEL_WIDTH)) {
                    entry.detail(line, 0xA0A0A0);
                }
            }
            entries.add(entry);
        }
        if (entries.isEmpty()) {
            entries.add(new Entry(I18n.format("gui.yourlevelingsystem.sheet.no_attributes"), 0xA0A0A0));
        }
        return entries;
    }

    /** One entry per stat, or per favorite stat in pinned order when {@code favoritesOnly}. */
    private List<Entry> statEntries(StatSnapshotMessage snapshot, boolean favoritesOnly) {
        List<Entry> entries = new ArrayList<Entry>();
        if (favoritesOnly) {
            for (String id : favorites().asList()) {
                StatSnapshotMessage.StatRow row = find(snapshot, id);
                if (row != null) {
                    entries.add(statEntry(row));
                }
            }
            return entries;
        }
        for (StatSnapshotMessage.StatRow row : snapshot.stats()) {
            entries.add(statEntry(row));
        }
        if (entries.isEmpty()) {
            entries.add(new Entry(I18n.format("gui.yourlevelingsystem.sheet.no_stats"), 0xA0A0A0));
        }
        return entries;
    }

    private Entry statEntry(StatSnapshotMessage.StatRow row) {
        Entry entry = new Entry(fontRenderer.trimStringToWidth(row.displayName(), PANEL_WIDTH - PIN_WIDTH - 4), 0xFFFFFF)
                .detail(PreviewText.number(row.value()), 0xFFFFFF).pin(row.id());
        String label = StatLabels.of(row.mode(), row.fallback(), row.valueName());
        if (label != null) {
            for (String line : fontRenderer.listFormattedStringToWidth(label, PANEL_WIDTH - PIN_WIDTH - 4)) {
                entry.detail(line, 0xA0A0A0);
            }
        }
        return entry;
    }

    /** One block of text: a title and the lines under it, and the stat a pin button acts on, if any. */
    private static final class Entry {
        final String title;
        final int titleColor;
        final List<String> details = new ArrayList<String>();
        int firstDetailColor = 0xA0A0A0;
        String pinId;
        /** True when the title starts right of an icon column. */
        boolean iconColumn;
        /** The attribute whose icon is drawn in the icon column, or null. */
        String iconAttribute;

        Entry(String title, int titleColor) {
            this.title = title;
            this.titleColor = titleColor;
        }

        Entry detail(String text, int color) {
            if (details.isEmpty()) {
                firstDetailColor = color;
            }
            details.add(text);
            return this;
        }

        Entry pin(String statId) {
            this.pinId = statId;
            return this;
        }

        /** Starts the title right of an icon column, with the attribute's icon in it, or none for null. */
        Entry iconColumn(String attributeId) {
            this.iconColumn = true;
            this.iconAttribute = attributeId;
            return this;
        }

        int height() {
            int text = (1 + details.size()) * LINE;
            if (iconColumn) {
                text += (AttributeIcons.SIZE - 8) / 2;
            }
            return Math.max(text, pinId == null && !iconColumn ? 0 : 16);
        }
    }
}
