package eakerzt.jiv.config.gui;

import eakerzt.jiv.config.api.schema.ConfigSchemaType;
import eakerzt.jiv.config.api.schema.IConfigSchema;
import eakerzt.jiv.config.api.value.editor.ConfigValueRestartRequirement;
import eakerzt.jiv.config.gui.api.ConfigInfo;
import eakerzt.jiv.config.gui.api.ConfigValueApplyMode;
import eakerzt.jiv.config.gui.api.ConfigValueEditorType;
import eakerzt.jiv.config.gui.api.ConfigValueLocalization;
import eakerzt.jiv.config.gui.api.IConfigScreenValue;
import eakerzt.jiv.config.gui.api.IConfigValueEditorFactory;
import eakerzt.jiv.config.gui.config.ConfigGuiOptions;
import eakerzt.jiv.config.gui.input.InputType;
import eakerzt.jiv.config.gui.input.UserInput;
import eakerzt.jiv.config.gui.model.ConfigScreenHistory;
import eakerzt.jiv.config.gui.model.ConfigValueChange;
import eakerzt.jiv.config.gui.model.PendingConfigChange;
import eakerzt.jiv.config.gui.remote.RemoteConfigEditor;
import eakerzt.jiv.config.gui.screenlist.ConfigScreenListEntry;
import eakerzt.jiv.config.gui.util.ConfigLocale;
import eakerzt.jiv.config.gui.util.ImmutableRect2i;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import xyz.eaker.etuilib.core.Align;
import xyz.eaker.etuilib.core.Constraints;
import xyz.eaker.etuilib.core.OverlayEntry;
import xyz.eaker.etuilib.core.OverlayLayer;
import xyz.eaker.etuilib.core.Rect;
import xyz.eaker.etuilib.core.Size;
import xyz.eaker.etuilib.core.State;
import xyz.eaker.etuilib.core.UICursor;
import xyz.eaker.etuilib.core.UIElement;
import xyz.eaker.etuilib.layout.Column;
import xyz.eaker.etuilib.layout.Row;
import xyz.eaker.etuilib.layout.ScrollView;
import xyz.eaker.etuilib.neoforge.GuiGraphicsCanvas;
import xyz.eaker.etuilib.render.IDrawable;
import xyz.eaker.etuilib.render.IUICanvas;
import xyz.eaker.etuilib.widget.Button;
import xyz.eaker.etuilib.widget.DynamicTabController;
import xyz.eaker.etuilib.widget.Label;
import xyz.eaker.etuilib.widget.TabEntry;
import xyz.eaker.etuilib.widget.TextField;
import xyz.eaker.etuilib.widget.UI;
import xyz.eaker.etuilib.widget.WindowFrame;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Main in-game config screen powered by ET-UILib ({@link WindowFrame}, {@link ScrollView},
 * {@link TextField}, {@link EakerConfigEntryBuilder}).
 */
public class ConfigScreen extends EakerConfigScreen {

	static Screen create(
		@Nullable Screen parent,
		String modId,
		Component title,
		ConfigScreenSchema clientSchema,
		ConfigChangesHandler changesHandler,
		Map<ConfigValueEditorType<?>, IConfigValueEditorFactory<?>> valueEditorFactories,
		ConfigScreenNavigation navigation
	) {
		if (isConfigScreenOpen(parent)) {
			return parent;
		}
		return new ConfigScreen(parent, modId, title, clientSchema, changesHandler, navigation);
	}

	public static boolean isConfigScreenOpen(@Nullable Screen screen) {
		return screen instanceof ConfigScreen || screen instanceof PendingChangesScreen;
	}

	public static boolean isCapturingKeyBinding(Screen screen) {
		return false;
	}

	private final String modId;
	private final ConfigScreenSchema schema;
	private final ConfigChangesHandler changesHandler;
	private final ConfigScreenNavigation navigation;
	private final List<ConfigScreenCategory> categories;

	@Nullable
	private final Screen parent;

	private final State<String> searchState = State.of("");
	private final State<Integer> activeCategoryIndex = State.of(0);
	private final State<ConfigInfo> hoveredInfoState = State.of(null);

	private final Map<Object, ConfigValueChange<?>> pendingChanges = new LinkedHashMap<>();
	private final State<Integer> pendingCountState = State.of(0);
	private boolean changeRequestPending = false;

	@Nullable
	private Column entriesColumn;
	@Nullable
	private WindowFrame windowFrame;
	private int entriesRowWidth = 220;

	private ConfigScreen(
		@Nullable Screen parent,
		String modId,
		Component title,
		ConfigScreenSchema clientSchema,
		ConfigChangesHandler changesHandler,
		ConfigScreenNavigation navigation
	) {
		super(title);
		this.parent = parent;
		this.modId = modId;
		this.schema = clientSchema;
		this.changesHandler = changesHandler;
		this.navigation = navigation;
		this.categories = List.copyOf(clientSchema.getCategories());

		int initialCat = Math.max(0, Math.min(Math.max(0, categories.size() - 1),
			ConfigScreenHistory.getInitialCategoryIndex(modId, categories)));
		this.activeCategoryIndex.set(initialCat);

		this.searchState.subscribe(s -> rebuildEntries());
		this.activeCategoryIndex.subscribe(idx -> {
			if (idx >= 0 && idx < categories.size()) {
				ConfigScreenHistory.rememberCategory(modId, categories.get(idx));
			}
			rebuildEntries();
		});
	}

	@Override
	protected void init() {
		super.init();
		mountUiRoot(buildWindowFrame());
		rebuildEntries();
	}

	private WindowFrame buildWindowFrame() {
		int totalW = Math.min(352, Math.max(256, this.width - 84));
		int totalH = Math.min(264, Math.max(160, this.height - 44));
		int navW = Math.min(92, Math.max(74, totalW / 4));
		int rightW = totalW - navW - 22;
		int infoH = 32;
		int topBarH = 18;
		int listH = Math.max(64, totalH - topBarH - infoH - 28);

		// 1. Left category navigation list (custom Button subclass reproducing original flat list style)
		Column navCol = UI.column(c -> c.gap(0).width(navW - 4));
		for (int i = 0; i < categories.size(); i++) {
			int idx = i;
			ConfigScreenCategory cat = categories.get(i);
			CategoryNavListItem navItem = new CategoryNavListItem(cat.getLocalizedName(), navW - 4);
			navItem.selectedWhen(() -> Objects.equals(activeCategoryIndex.get(), idx))
				.selectionMode(true)
				.onClick(e -> activeCategoryIndex.set(idx));
			navCol.addChild(navItem);
		}
		ScrollView navScroll = UI.scrollView(sv -> sv.scrollStep(18).size(navW, listH + topBarH + 6), navCol);
		navScroll.padding(2).background((canvas, r) -> {
			canvas.drawSlotBackground(r.x(), r.y(), r.width(), r.height());
		});

		// 2. Top search & action bar
		int searchW = Math.max(60, rightW - 110);
		TextField searchField = UI.textField(searchState)
			.placeholder(Component.translatable("jiv_config.config.screen.search").getString())
			.maxLength(64);
		searchField.size(searchW, topBarH);

		Button applyBtn = UI.button("");
		applyBtn.text(() -> {
			int count = pendingCountState.get();
			String base = Component.translatable("jiv_config.config.screen.apply").getString();
			return count > 0 ? base + " (" + count + ")" : base;
		}).enabledWhen(() -> !changeRequestPending && pendingCountState.get() > 0)
			.size(58, topBarH)
			.onClick(e -> applyPendingChanges(() -> {}, () -> {}));

		Button discardBtn = UI.button("↺").style(Button.Style.ICON);
		discardBtn.size(18, topBarH)
			.enabledWhen(() -> !changeRequestPending && pendingCountState.get() > 0)
			.richTooltip(() -> List.of(Component.translatable("jiv_config.config.screen.discard")))
			.onClick(e -> discardPendingChanges());

		Row topBar = UI.row(r -> r.alignCross(Align.CENTER).gap(4), searchField, applyBtn, discardBtn);
		if (navigation.canOpenScreenList(parent)) {
			Button modsBtn = UI.button("≡").style(Button.Style.ICON);
			modsBtn.size(18, topBarH)
				.richTooltip(() -> List.of(Component.translatable("jiv_config.config.screen.list.title")))
				.onClick(e -> requestLeave(() -> ConfigClientUtil.setScreen(navigation.createScreenList(parent))));
			topBar.addChild(modsBtn);
		}

		// 3. Center scrollable entries container
		this.entriesRowWidth = Math.max(120, rightW - 6);
		this.entriesColumn = UI.column(c -> c.gap(2).width(this.entriesRowWidth));
		ScrollView contentScroll = UI.scrollView(
			sv -> sv.scrollStep(Math.max(12, ConfigGuiOptions.getScrollSpeed())).size(rightW, listH),
			this.entriesColumn
		);
		contentScroll.padding(3).background((canvas, r) -> {
			canvas.drawSlotBackground(r.x(), r.y(), r.width(), r.height());
		});

		// 4. Bottom hovered description bar
		Label infoLabel = UI.richLabel(() -> {
			ConfigInfo info = hoveredInfoState.get();
			if (info == null || info.lines().isEmpty()) {
				return Component.translatable("jiv_config.config.screen.search");
			}
			return info.lines().getFirst();
		}).wrap(true);
		infoLabel.width(rightW - 8);
		UIElement infoBox = UI.column(c -> c.padding(4).size(rightW, infoH), infoLabel);
		infoBox.background((canvas, r) -> {
			canvas.drawSlotBackground(r.x(), r.y(), r.width(), r.height());
		});

		Column rightCol = UI.column(c -> c.gap(5), topBar, contentScroll, infoBox);
		Row mainRow = UI.row(r -> r.gap(6).padding(8), navScroll, rightCol);

		UIElement scrollEar = UI.scrollBarEar(contentScroll, listH)
			.visibleWhen(contentScroll::canScroll);

		// 5. Standard ET-UILib leftTabs for external Mod Tabs (keeping 36x32 tab size & 24x24 icon size)
		WindowFrame frame = UI.window(w -> w
			.richTitleTab(this.title)
			.rightAttachment(scrollEar, 34)
			.body(mainRow)
		);
		DynamicTabController modTabController = buildModTabController();
		if (modTabController != null) {
			frame.leftTabSize(36, 32)
				.leftTabIconSize(24, 24)
				.leftTabGap(2)
				.leftTabOffsetY(6)
				.leftTabs(modTabController);
		}
		this.windowFrame = frame;
		return frame;
	}

	@Nullable
	private DynamicTabController buildModTabController() {
		List<ConfigScreenListEntry> modEntries = navigation.getScreenListEntries();
		if (modEntries.isEmpty()) {
			return null;
		}
		DynamicTabController controller = new DynamicTabController();
		Map<String, ConfigScreenListEntry> byId = new LinkedHashMap<>();
		for (ConfigScreenListEntry entry : modEntries) {
			byId.put(entry.modId(), entry);
			IDrawable icon = (canvas, r) -> {
				if (canvas instanceof GuiGraphicsCanvas ggc) {
					entry.icon().draw(ggc.raw(), ConfigScreen.this.font,
						new ImmutableRect2i(r.x(), r.y(), r.width(), r.height()));
				}
			};
			controller.addTab(TabEntry.ofRich(entry.modId(), entry.title(), icon, UIElement::new));
		}
		controller.select(this.modId);
		controller.activeTabId().subscribe(nextId -> {
			if (nextId == null || Objects.equals(nextId, this.modId)) {
				return;
			}
			ConfigScreenListEntry target = byId.get(nextId);
			if (target == null) {
				return;
			}
			// Revert selection if user cancels leaving in PendingChangesScreen
			controller.select(this.modId);
			requestLeave(() -> ConfigClientUtil.setScreen(target.factory().create(parent)));
		});
		return controller;
	}

	private void rebuildEntries() {
		if (entriesColumn == null) return;
		entriesColumn.clearChildren();

		int rowW = this.entriesRowWidth;
		String query = ConfigLocale.toLowercase(searchState.peek() != null ? searchState.peek() : "");
		EakerConfigEntryBuilder.ValueSink sink = createValueSink();

		if (query.isEmpty()) {
			int catIdx = activeCategoryIndex.peek();
			if (catIdx >= 0 && catIdx < categories.size()) {
				addCategoryValues(categories.get(catIdx), rowW, sink);
			}
		} else {
			for (ConfigScreenCategory category : categories) {
				List<IConfigScreenValue<?>> matching = new ArrayList<>();
				for (IConfigScreenValue<?> val : category.getConfigValues()) {
					String name = ConfigLocale.toLowercase(ConfigValueLocalization.getName(val).getString());
					String desc = ConfigLocale.toLowercase(ConfigValueLocalization.getDescription(val).getString());
					if (name.contains(query) || desc.contains(query)) {
						matching.add(val);
					}
				}
				if (!matching.isEmpty()) {
					Label header = UI.richLabel(category.getLocalizedName())
						.shadow(true);
					header.padding(2);
					entriesColumn.addChild(header);
					for (IConfigScreenValue<?> val : matching) {
						addValueRow(val, rowW, sink);
					}
				}
			}
		}

		if (uiRoot != null) {
			uiRoot.markLayoutDirty();
		}
	}

	private void addCategoryValues(ConfigScreenCategory category, int rowW, EakerConfigEntryBuilder.ValueSink sink) {
		for (IConfigScreenValue<?> val : category.getConfigValues()) {
			addValueRow(val, rowW, sink);
		}
	}

	private <T> void addValueRow(IConfigScreenValue<T> val, int rowW, EakerConfigEntryBuilder.ValueSink sink) {
		Optional<IConfigSchema> backing = schema.findBackingSchema(val);
		UIElement row = EakerConfigEntryBuilder.buildRow(
			val,
			rowW,
			() -> !changeRequestPending && backing.map(RemoteConfigEditor.getInstance()::isEditable).orElse(true),
			sink
		);
		entriesColumn.addChild(row);
	}

	private EakerConfigEntryBuilder.ValueSink createValueSink() {
		return new EakerConfigEntryBuilder.ValueSink() {
			@Override
			@SuppressWarnings("unchecked")
			public <T> T currentValue(IConfigScreenValue<T> configValue) {
				ConfigValueChange<?> staged = pendingChanges.get(configValue.getIdentityKey());
				if (staged != null) {
					return (T) staged.value();
				}
				return configValue.getValue();
			}

			@Override
			public <T> void onValueEdited(IConfigScreenValue<T> configValue, T newValue) {
				Optional<IConfigSchema> backing = schema.findBackingSchema(configValue);
				boolean serverValue = backing.map(s -> s.getType() == ConfigSchemaType.SERVER).orElse(false);
				ConfigValueApplyMode mode = serverValue ? ConfigValueApplyMode.ON_APPLY : configValue.getApplyMode();
				if (mode == ConfigValueApplyMode.IMMEDIATE) {
					changesHandler.applyChanges(List.of(new ConfigValueChange<>(configValue, newValue)));
					return;
				}
				if (Objects.equals(configValue.getValue(), newValue)) {
					pendingChanges.remove(configValue.getIdentityKey());
				} else {
					pendingChanges.put(configValue.getIdentityKey(), new ConfigValueChange<>(configValue, newValue));
				}
				pendingCountState.set(pendingChanges.size());
			}

			@Override
			public void onHoverInfo(@Nullable ConfigInfo info) {
				if (!Objects.equals(hoveredInfoState.peek(), info)) {
					hoveredInfoState.set(info);
				}
			}
		};
	}

	private void discardPendingChanges() {
		pendingChanges.clear();
		pendingCountState.set(0);
		rebuildEntries();
	}

	private void applyPendingChanges(Runnable successAction, Runnable failureAction) {
		if (changeRequestPending) return;
		if (pendingChanges.isEmpty()) {
			successAction.run();
			return;
		}
		List<ConfigValueChange<?>> batch = List.copyOf(pendingChanges.values());
		changeRequestPending = true;
		CompletableFuture<ConfigChangesResult> future = changesHandler.applyChanges(batch);
		future.whenComplete((result, throwable) -> runOnClientThread(() -> {
			changeRequestPending = false;
			if (throwable == null && result != null && result.succeeded()) {
				pendingChanges.clear();
				pendingCountState.set(0);
				rebuildEntries();
				successAction.run();
			} else {
				failureAction.run();
			}
		}));
	}

	private void runOnClientThread(Runnable task) {
		Minecraft mc = this.minecraft;
		if (mc == null || mc.isSameThread()) {
			task.run();
		} else {
			mc.execute(task);
		}
	}

	private void requestLeave(Runnable leaveAction) {
		if (pendingChanges.isEmpty()) {
			leaveAction.run();
			return;
		}
		List<PendingConfigChange> summary = buildPendingSummaries();
		ConfigValueRestartRequirement req = ConfigValueChange.getRestartRequirement(List.copyOf(pendingChanges.values()));
		PendingChangesScreen confirm = new PendingChangesScreen(
			apply -> {
				if (apply) {
					ConfigClientUtil.setScreen(this);
					applyPendingChanges(leaveAction, () -> {});
				} else {
					discardPendingChanges();
					leaveAction.run();
				}
			},
			() -> ConfigClientUtil.setScreen(this),
			req,
			summary
		);
		ConfigClientUtil.setScreen(confirm);
	}

	@SuppressWarnings("unchecked")
	private List<PendingConfigChange> buildPendingSummaries() {
		List<PendingConfigChange> list = new ArrayList<>(pendingChanges.size());
		for (ConfigValueChange<?> change : pendingChanges.values()) {
			list.add(toPendingSummary((ConfigValueChange<Object>) change));
		}
		return list;
	}

	private static <T> PendingConfigChange toPendingSummary(ConfigValueChange<T> change) {
		IConfigScreenValue<T> val = change.configValue();
		Component name = ConfigValueLocalization.getName(val);
		Component oldComp = Component.literal(val.getSerializer().serialize(val.getValue()));
		Component newComp = Component.literal(val.getSerializer().serialize(change.value()));
		ConfigInfo info = new ConfigInfo(name, List.of(ConfigValueLocalization.getDescription(val)));
		return PendingConfigChange.create(name, oldComp, newComp, info, null, null);
	}

	@Nullable
	public Rect2i getModTabsArea() {
		if (windowFrame == null) return null;
		Rect r = windowFrame.leftTabsRect();
		return r.isEmpty() ? null : new Rect2i(r.x(), r.y(), r.width(), r.height());
	}

	@Nullable
	public Rect2i getValueSelectorArea() {
		if (uiRoot == null) return null;
		List<OverlayEntry> popovers = uiRoot.overlays().entries(OverlayLayer.POPOVER);
		if (popovers.isEmpty()) return null;
		Rect r = popovers.getLast().content().globalRect();
		return r.isEmpty() ? null : new Rect2i(r.x(), r.y(), r.width(), r.height());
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
		requestLeave(() -> {
			if (minecraft != null) {
				ConfigClientUtil.setScreen(parent);
			}
		});
	}

	/**
	 * Custom {@link Button} subclass demonstrating ET-UILib widget overriding:
	 * replaces the default 3D beveled button drawing with JIV's flat category list row
	 * (left 2px active accent bar, hover highlight, bottom divider, wrapped Component title).
	 */
	private static final class CategoryNavListItem extends Button {
		private static final int ACTIVE_ACCENT_WIDTH = 2;
		private static final int PAD_LEFT = 6;
		private static final int PAD_LEFT_ACTIVE = 8;
		private static final int PAD_RIGHT = 6;
		private static final int PAD_V = 5;

		private final Component title;
		private final int rowWidth;

		CategoryNavListItem(Component title, int rowWidth) {
			super();
			this.title = title;
			this.rowWidth = rowWidth;
			width(rowWidth);
		}

		@Override
		protected Size onMeasure(Constraints constraints) {
			int textW = Math.max(16, rowWidth - PAD_LEFT_ACTIVE - PAD_RIGHT);
			int lineH = root != null ? root.fontHeight() : 9;
			List<?> lines = root != null ? root.splitRichText(title, textW) : List.of(title);
			int lineCount = Math.max(1, Math.min(2, lines.size()));
			int h = Math.max(20, lineCount * lineH + PAD_V * 2);
			return new Size(rowWidth, h);
		}

		@Override
		protected void onRender(IUICanvas canvas) {
			boolean active = isSelected();
			boolean hovered = isEffectivelyEnabled() && root != null && root.hoveredElement() == this;
			int x = globalRect.x();
			int y = globalRect.y();
			int w = globalRect.width();
			int h = globalRect.height();

			int bg = active
				? ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.NAV_ITEM_ACTIVE_BACKGROUND)
				: ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.NAV_ITEM_BACKGROUND);
			canvas.fillRect(x, y, w, h, bg);
			if (hovered) {
				canvas.fillRect(x, y, w, h, ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.NAV_ITEM_HOVER_BACKGROUND));
			}
			if (active) {
				canvas.fillRect(x, y, ACTIVE_ACCENT_WIDTH, h, ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.NAV_ITEM_ACTIVE_ACCENT));
			}
			canvas.fillRect(x, y + h - 1, w, 1, ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.NAV_ITEM_DIVIDER));

			int textColor = active
				? ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.NAV_ITEM_ACTIVE_TEXT)
				: (hovered
				? ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.NAV_ITEM_HOVER_TEXT)
				: ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.NAV_ITEM_TEXT));

			int textX = x + (active ? PAD_LEFT_ACTIVE : PAD_LEFT);
			int maxTextW = Math.max(16, w - (active ? PAD_LEFT_ACTIVE : PAD_LEFT) - PAD_RIGHT);
			List<?> lines = canvas.splitRichText(title, maxTextW);
			int lineCount = Math.max(1, Math.min(2, lines.size()));
			int lineH = canvas.fontHeight();
			int textY = y + Math.max(1, (h - lineCount * lineH) / 2);
			for (int i = 0; i < lineCount && i < lines.size(); i++) {
				canvas.drawRichText(lines.get(i), textX, textY + i * lineH, textColor, false);
			}
		}
	}
}
