package eakerzt.jiv.config.gui.screenlist;

import eakerzt.jiv.config.gui.ConfigClientUtil;
import eakerzt.jiv.config.gui.ConfigGuiColors;
import eakerzt.jiv.config.gui.EakerConfigScreen;
import eakerzt.jiv.config.gui.config.ConfigGuiOptions;
import eakerzt.jiv.config.gui.entries.ConfigEntryWidget;
import eakerzt.jiv.config.gui.input.InputType;
import eakerzt.jiv.config.gui.input.UserInput;
import eakerzt.jiv.config.gui.util.ConfigLocale;
import eakerzt.jiv.config.gui.util.ImmutableRect2i;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import xyz.eaker.etlib.ui.core.Align;
import xyz.eaker.etlib.ui.core.ObservableList;
import xyz.eaker.etlib.ui.core.State;
import xyz.eaker.etlib.ui.core.UICursor;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.api.ui.GuiGraphicsCanvas;
import xyz.eaker.etlib.ui.widget.Label;
import xyz.eaker.etlib.ui.widget.TextField;
import xyz.eaker.etlib.api.ui.ETUI;
import xyz.eaker.etlib.ui.widget.VirtualScrollList;
import xyz.eaker.etlib.ui.widget.WindowFrame;

import java.util.List;

/**
 * Screen for choosing one of the config screens discovered for the current mod loader.
 * Powered by ET-UILib ({@link WindowFrame}, {@link TextField}, {@link VirtualScrollList}).
 */
public final class ConfigScreenListScreen extends EakerConfigScreen {
	private static final Component TITLE = Component.translatable("jiv_config.config.screen.list.title");
	private static final Component SEARCH = Component.translatable("jiv_config.config.screen.list.search");
	private static final Component EMPTY = Component.translatable("jiv_config.config.screen.list.empty");
	private static final int ROW_HEIGHT = 42;
	private static final int ROW_GAP = 2;
	private static final int ROW_PADDING = 5;
	private static final int ICON_SIZE = 32;

	private final List<ConfigScreenListEntry> allEntries;
	private final State<String> searchState = State.of("");
	private final ObservableList<ConfigScreenListEntry> visibleEntries = new ObservableList<>();

	@Nullable
	private final Screen parent;

	private ConfigScreenListScreen(
		@Nullable Screen parent,
		List<ConfigScreenListEntry> entries
	) {
		super(TITLE);
		this.parent = parent;
		this.allEntries = List.copyOf(entries);
		this.searchState.subscribe(this::filterEntries);
	}

	public static Screen create(
		@Nullable Screen parent,
		List<ConfigScreenFactoryEntry> factoryEntries,
		ConfigScreenOwnerMetadataProvider metadataProvider
	) {
		return create(parent, ConfigScreenListEntry.create(factoryEntries, metadataProvider));
	}

	public static Screen create(@Nullable Screen parent, List<ConfigScreenListEntry> entries) {
		return new ConfigScreenListScreen(parent, entries);
	}

	private void filterEntries(String rawSearch) {
		String query = ConfigLocale.toLowercase(rawSearch != null ? rawSearch : "");
		List<ConfigScreenListEntry> preferred = ConfigScreenListEntry.applyPreferences(allEntries);
		if (query.isEmpty()) {
			visibleEntries.setAll(preferred);
		} else {
			visibleEntries.setAll(preferred.stream()
				.filter(entry -> entry.matches(query))
				.toList());
		}
	}

	@Override
	protected void init() {
		super.init();
		filterEntries(searchState.peek());
		mountUiRoot(buildWindowFrame());
	}

	private WindowFrame buildWindowFrame() {
		int panelW = Math.min(360, Math.max(220, this.width - 48));
		int listH = Math.max(88, Math.min(240, this.height - 96));
		int innerW = panelW - 16;

		TextField searchField = ETUI.textField(searchState)
			.placeholder(SEARCH.getString())
			.maxLength(64);
		searchField.size(innerW, 18);

		VirtualScrollList<ConfigScreenListEntry> list = ETUI.virtualScrollList(visibleEntries, (idx, entry) -> {
			UIElement row = new UIElement()
				.size(innerW - 2, ROW_HEIGHT)
				.cursor(UICursor.POINTER);
			row.background((canvas, r) -> {
				boolean hovered = uiRoot != null && uiRoot.hoveredElement() == row;
				canvas.fillRect(r.x(), r.y(), r.width(), r.height(),
					ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.SCREEN_LIST_ROW_BACKGROUND));
				if (hovered) {
					canvas.fillRect(r.x(), r.y(), r.width(), r.height(),
						ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.SCREEN_LIST_ROW_HOVER));
				}
				canvas.fillRect(r.x(), r.bottom() - 1, r.width(), 1,
					ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.SCREEN_LIST_ROW_DIVIDER));

				int iconX = r.x() + ROW_PADDING;
				int iconY = r.y() + (r.height() - ICON_SIZE) / 2;
				if (canvas instanceof GuiGraphicsCanvas ggc) {
					entry.icon().draw(ggc.raw(), this.font, new ImmutableRect2i(iconX, iconY, ICON_SIZE, ICON_SIZE));
				}
				int textX = iconX + ICON_SIZE + ROW_PADDING;
				int textY = r.y() + (r.height() - canvas.fontHeight()) / 2;
				canvas.drawRichText(entry.title(), textX, textY, ConfigEntryWidget.getConfiguredTextColor(), false);
			});
			row.onClick(click -> {
				if (click.button() == 0) {
					if (uiRoot != null) uiRoot.playClickSound();
					openEntry(entry);
					click.consume();
				}
			});
			return row;
		});
		list.columns(1)
			.rowHeight(ROW_HEIGHT)
			.gap(0, ROW_GAP)
			.scrollStep(Math.max(12, ConfigGuiOptions.getScrollSpeed()))
			.size(innerW, listH)
			.padding(1)
			.background((canvas, r) -> {
				canvas.fillRect(r.x(), r.y(), r.width(), r.height(),
					ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.SCREEN_LIST_BACKGROUND));
				canvas.drawBorder(r.x(), r.y(), r.width(), r.height(),
					ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.SCREEN_LIST_INSET_BORDER_DARK));
			});

		Label emptyLabel = ETUI.richLabel(EMPTY)
			.color(ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.SCREEN_LIST_EMPTY_TEXT));
		emptyLabel.visibleWhen(() -> visibleEntries.isEmpty());

		UIElement listStack = ETUI.stack(list, emptyLabel).align(Align.CENTER);

		UIElement scrollEar = ETUI.scrollBarEar(list, listH)
			.visibleWhen(list::canScroll);

		UIElement body = ETUI.column(
			c -> c.gap(6).padding(8),
			searchField,
			listStack
		);

		return ETUI.window(w -> w
			.richTitleTab(TITLE)
			.rightAttachment(scrollEar, 32)
			.body(body)
		);
	}

	private void openEntry(ConfigScreenListEntry entry) {
		if (minecraft != null) {
			ConfigClientUtil.setScreen(entry.factory().create(this));
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (super.keyPressed(event)) {
			return true;
		}
		if (uiRoot == null || uiRoot.focusedElement() == null) {
			UserInput input = UserInput.fromVanilla(event.key(), event.scancode(), event.modifiers(), InputType.IMMEDIATE);
			if (input.is(Minecraft.getInstance().options.keyInventory)) {
				onClose();
				return true;
			}
		}
		return false;
	}

	@Override
	public void onClose() {
		if (minecraft != null) {
			ConfigClientUtil.setScreen(parent);
		}
	}
}
