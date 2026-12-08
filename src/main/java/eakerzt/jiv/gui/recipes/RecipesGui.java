package eakerzt.jiv.gui.recipes;

import com.mojang.blaze3d.platform.InputConstants;
import eakerzt.jiv.api.gui.handlers.IGuiProperties;
import eakerzt.jiv.api.gui.inputs.RecipeSlotUnderMouse;
import eakerzt.jiv.api.helpers.IGuiHelper;
import eakerzt.jiv.api.ingredients.IIngredientType;
import eakerzt.jiv.api.recipe.IFocus;
import eakerzt.jiv.api.recipe.IFocusFactory;
import eakerzt.jiv.api.recipe.IFocusGroup;
import eakerzt.jiv.api.recipe.IRecipeManager;
import eakerzt.jiv.api.recipe.category.IRecipeCategory;
import eakerzt.jiv.api.recipe.types.IRecipeType;
import eakerzt.jiv.api.runtime.IIngredientManager;
import eakerzt.jiv.api.runtime.IRecipesGui;
import eakerzt.jiv.common.Internal;
import eakerzt.jiv.common.config.DebugConfig;
import eakerzt.jiv.common.config.IClientConfig;
import eakerzt.jiv.common.gui.GuiProperties;
import eakerzt.jiv.common.gui.JivGuiColors.GuiColor;
import eakerzt.jiv.common.gui.JivGuiColors;
import eakerzt.jiv.common.gui.JivTooltip;
import eakerzt.jiv.common.gui.textures.Textures;
import eakerzt.jiv.common.input.IGuiInputLayer;
import eakerzt.jiv.common.input.IInternalKeyMappings;
import eakerzt.jiv.common.input.IUserInputHandler;
import eakerzt.jiv.common.input.InputType;
import eakerzt.jiv.common.input.MouseUserInput;
import eakerzt.jiv.common.input.MouseUtil;
import eakerzt.jiv.common.input.UserInput;
import eakerzt.jiv.common.input.handlers.UserInputRouter;
import eakerzt.jiv.common.transfer.RecipeTransferService;
import eakerzt.jiv.common.util.ErrorUtil;
import eakerzt.jiv.common.util.ImmutableRect2i;
import eakerzt.jiv.common.util.StringUtil;
import eakerzt.jiv.gui.bookmarks.BookmarkFactory;
import eakerzt.jiv.gui.bookmarks.BookmarkList;
import eakerzt.jiv.gui.elements.JivThemeRenderer;
import eakerzt.jiv.gui.input.IClickableIngredientInternal;
import eakerzt.jiv.gui.input.IDraggableIngredientInternal;
import eakerzt.jiv.gui.input.IRecipeFocusSource;
import eakerzt.jiv.gui.overlay.bookmarks.history.LookupHistory;
import eakerzt.jiv.gui.recipes.lookups.IFocusedRecipes;
import eakerzt.jiv.gui.recipes.lookups.StaticFocusedRecipes;
import eakerzt.jiv.gui.util.FocusUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jspecify.annotations.Nullable;
import xyz.eaker.etlib.ui.core.Align;
import xyz.eaker.etlib.ui.core.Insets;
import xyz.eaker.etlib.ui.core.Rect;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.ui.core.UIRoot;
import xyz.eaker.etlib.api.ui.GuiGraphicsCanvas;
import xyz.eaker.etlib.api.ui.IETUIScreen;
import xyz.eaker.etlib.ui.render.IUICanvas;
import xyz.eaker.etlib.ui.widget.IconButton;
import xyz.eaker.etlib.api.ui.ETUI;
import xyz.eaker.etlib.ui.widget.WindowFrame;

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

public class RecipesGui extends Screen implements IRecipesGui, IRecipeFocusSource, IETUIScreen {
	private static final int borderPadding = 6;
	private static final int minRecipePadding = 4;
	private static final int navBarPadding = 2;
	private static final int titleInnerPadding = 14;
	private static final int smallButtonWidth = 13;
	private static final int smallButtonHeight = 13;
	private static final int minGuiWidth = 198;

	private final IInternalKeyMappings keyBindings;
	private final BookmarkList bookmarks;
	private final IFocusFactory focusFactory;

	/* Internal logic for the gui, handles finding recipes */
	private final IRecipeGuiLogic logic;

	/* List of RecipeLayout to display */
	private final RecipeGuiLayouts layouts;
	private final RecipeScreenExtensions screenExtensions = new RecipeScreenExtensions();

	private String pageString = "1/1";

	private final CraftingStationsEar craftingStations;
	private final RecipeGuiTabs recipeGuiTabs;
	private final RecipeOptionButtonsEar optionButtons;
	private final UserInputRouter inputHandler;

	@Nullable
	private UIRoot uiRoot;

	@Override
	public @Nullable UIRoot uiRoot() {
		return this.uiRoot;
	}
	@Nullable
	private WindowFrame window;
	@Nullable
	private UIElement body;
	@Nullable
	private RecipeLayoutsHost layoutsHost;
	@Nullable
	private UIElement titleElement;
	@Nullable
	private UIElement tabNavigation;
	private final InteractiveIngredientTooltipController interactiveIngredientTooltipController;

	private @Nullable Screen parentScreen;
	/**
	 * The GUI tries to size itself to this ideal area.
	 * This is a stable place to anchor buttons so that
	 * they don't move when the GUI resizes.
	 */
	private ImmutableRect2i idealArea = ImmutableRect2i.EMPTY;
	/**
	 * This is the actual are of the GUI, which temporarily
	 * stretches to fit large recipes.
	 */
	private ImmutableRect2i area = ImmutableRect2i.EMPTY;

	private RecipeCategoryTitle recipeCategoryTitle = new RecipeCategoryTitle();

	private boolean init = false;
	private boolean uiMouseDown;

	public RecipesGui(
		IRecipeManager recipeManager,
		IIngredientManager ingredientManager,
		RecipeTransferService recipeTransferService,
		IInternalKeyMappings keyBindings,
		IFocusFactory focusFactory,
		BookmarkList bookmarks,
		LookupHistory lookupHistory,
		IGuiHelper guiHelper,
		BookmarkFactory bookmarkFactory,
		FocusUtil focusUtil
	) {
		super(Component.literal("Recipes"));
		this.bookmarks = bookmarks;
		this.keyBindings = keyBindings;
		this.logic = new RecipeGuiLogic(
			recipeManager,
			ingredientManager,
			lookupHistory,
			recipeTransferService,
			this::updateLayout,
			focusFactory,
			bookmarkFactory
		);
		this.craftingStations = new CraftingStationsEar(guiHelper);
		this.recipeGuiTabs = new RecipeGuiTabs(this.logic, recipeManager, guiHelper);
		this.optionButtons = new RecipeOptionButtonsEar(this.logic::goToFirstPage);
		this.focusFactory = focusFactory;
		RecipeSlotClickTargetFactory clickTargetFactory = new RecipeSlotClickTargetFactory(
			recipeManager,
			keyBindings.getPauseRecipeCycling()::isDown
		);
		this.layouts = new RecipeGuiLayouts(clickTargetFactory);
		this.interactiveIngredientTooltipController = new InteractiveIngredientTooltipController(
			this,
			focusUtil,
			guiHelper,
			ingredientManager,
			clickTargetFactory
		);
		IClientConfig clientConfig = Internal.getClientConfigs().getClientConfig();
		Internal.registerRuntimeListenerRemoval(clientConfig.searchBarPosition().addListener(v -> reopenIfOpen()));
		Internal.registerRuntimeListenerRemoval(clientConfig.maxRecipeGuiHeight().addListener(v -> reopenIfOpen()));

		inputHandler = new UserInputRouter(
			"RecipesGui",
			this.interactiveIngredientTooltipController,
			layouts.createInputHandler(),
			new UserInputHandler(this)
		);
	}

	public ImmutableRect2i getArea() {
		return this.area;
	}

	public int getLeftSideExtraWidth() {
		return window == null ? 0 : window.leftEarsMaxWidth();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	@Override
	public void init() {
		super.init();
		this.init = false;
		this.uiMouseDown = false;
		inputHandler.handleGuiChange();
		if (uiRoot != null) {
			uiRoot.dispose();
		}

		IClientConfig clientConfig = Internal.getClientConfigs().getClientConfig();
		RecipeGuiSizing.Size recipeGuiSize = RecipeGuiSizing.calculateInitialSize(
			this.height,
			clientConfig.searchBarPosition().get().isCentered(),
			clientConfig.maxRecipeGuiHeight().get()
		);
		int guiTop = RecipeGuiTab.TAB_HEIGHT + 21 + recipeGuiSize.extraSpace() / 2;
		this.idealArea = new ImmutableRect2i((width - minGuiWidth) / 2, guiTop, minGuiWidth, recipeGuiSize.ySize());

		this.layoutsHost = new RecipeLayoutsHost(layouts, minGuiWidth - 2 * borderPadding, 0);
		this.titleElement = new UIElement() {
			@Override
			protected void onRender(IUICanvas canvas) {
				if (canvas instanceof GuiGraphicsCanvas graphics) {
					updateCategoryTitle();
					recipeCategoryTitle.draw(graphics.raw(), font);
				}
			}
		};
		titleElement.weight(1).height(smallButtonHeight)
			.margin(new Insets(titleInnerPadding, 0, titleInnerPadding, 0))
			.hitTestable(false);
		UIElement categoryNavigation = navigationRow(
			navigationButton(false, logic::hasMultipleCategories, () -> logic.previousRecipeCategory()),
			titleElement,
			navigationButton(true, logic::hasMultipleCategories, () -> logic.nextRecipeCategory())
		);
		UIElement pageLabel = ETUI.label(() -> pageString)
			.color(() -> JivGuiColors.getColor(GuiColor.PAGE_NAVIGATION_TEXT))
			.shadow(true)
			.textAlign(Align.CENTER)
			.weight(1);
		UIElement pageNavigation = navigationRow(
			navigationButton(false, logic::hasMultiplePages, () -> logic.previousPage()),
			pageLabel,
			navigationButton(true, logic::hasMultiplePages, () -> logic.nextPage())
		);
		this.body = createBody(categoryNavigation, pageNavigation, layoutsHost, recipeGuiSize.ySize());
		recipeGuiTabs.initDslLayout(idealArea.width() - 4);
		this.tabNavigation = ETUI.row(r -> r.alignCross(Align.CENTER),
			ETUI.spacer(1), recipeGuiTabs.navigation(), ETUI.spacer(1)).width(minGuiWidth);
		this.window = ETUI.window(frame -> frame
			.body(body)
			.panelOffsetY(guiTop - (height - recipeGuiSize.ySize()) / 2)
			.tabSize(RecipeGuiTab.TAB_WIDTH, RecipeGuiTab.TAB_HEIGHT)
			.tabGap(0)
			.tabAlign(Align.START)
			.topRightTabs(recipeGuiTabs.tabController())
			.topAttachment(tabNavigation, 0, -RecipeGuiTab.TAB_HEIGHT - navBarPadding)
			.addLeftEar(craftingStations, 0)
			.addLeftEarBottom(optionButtons.element(), 0));
		this.uiRoot = new UIRoot(window);
		uiRoot.setClickSoundPlayer(() -> minecraft.getSoundManager()
			.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)));
		uiRoot.setTextMeasurer(font::width, font.lineHeight);
		uiRoot.setRichTextSupport(
			text -> GuiGraphicsCanvas.measureWidth(font, text),
			(text, maxWidth) -> GuiGraphicsCanvas.splitText(font, text, maxWidth));
		uiRoot.setOnAfterLayout(() -> {
			this.area = toImmutableRect(window.mainPanelRect());
			updateCategoryTitle();
			updateScreenExtensions();
		});
		uiRoot.resize(width, height);
		uiRoot.layoutIfNeeded();
		this.init = true;
		updateLayout();
	}

	static UIElement createBody(UIElement categoryNavigation, UIElement pageNavigation, RecipeLayoutsHost layoutsHost, int height) {
		layoutsHost.weight(1).alignSelf(Align.STRETCH);
		return ETUI.column(c -> c.gap(navBarPadding).alignCross(Align.CENTER),
			categoryNavigation, pageNavigation, layoutsHost)
			.padding(new Insets(borderPadding, 4, borderPadding, borderPadding))
			.size(minGuiWidth, height);
	}

	private UIElement navigationButton(boolean next, BooleanSupplier enabled, Runnable action) {
		Textures textures = Internal.getTextures();
		IconButton button = ETUI.iconButton(JivThemeRenderer.asDrawable(next ? textures.getArrowNext() : textures.getArrowPrevious()));
		return button.size(smallButtonWidth, smallButtonHeight)
			.enabledWhen(enabled)
			.onClick(e -> action.run());
	}

	private UIElement navigationRow(UIElement previous, UIElement label, UIElement next) {
		return ETUI.row(r -> r.alignCross(Align.CENTER), previous, label, next)
			.size(minGuiWidth - 2 * borderPadding, smallButtonHeight)
			.background((canvas, rect) -> canvas.fillRect(rect.x(), rect.y(), rect.width(), rect.height(),
				JivGuiColors.getColor(GuiColor.PAGE_NAVIGATION_BACKGROUND)));
	}

	private void updateCategoryTitle() {
		if (titleElement != null) {
			this.recipeCategoryTitle = RecipeCategoryTitle.create(
				screenExtensions.title().orElseGet(() -> logic.getSelectedRecipeCategory().getTitle()),
				font, toImmutableRect(titleElement.globalRect()));
		}
	}

	private static ImmutableRect2i toImmutableRect(Rect rect) {
		return new ImmutableRect2i(rect.x(), rect.y(), rect.width(), rect.height());
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		super.extractBackground(graphics, mouseX, mouseY, partialTicks);
		if (uiRoot != null) {
			craftingStations.setMousePosition(mouseX, mouseY);
			if (layoutsHost != null) {
				layoutsHost.setMousePosition(mouseX, mouseY);
			}
			uiRoot.layoutIfNeeded();
			uiRoot.onMouseMove(mouseX, mouseY);
			uiRoot.renderBase(new GuiGraphicsCanvas(graphics, font, uiRoot.theme()));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
		updateScreenExtensions();
		updateInteractiveIngredientTooltip(mouseX, mouseY);
		super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);

		if (!interactiveIngredientTooltipController.isVisible()) {
			this.layouts.drawTooltips(guiGraphics, mouseX, mouseY);
			if (layoutsHost != null) {
				layoutsHost.getLastHoveredLayout().ifPresent(layout -> layout.drawOverlays(guiGraphics, mouseX, mouseY));
			}
			craftingStations.getLastHoveredSlot().ifPresent(slot -> slot.drawTooltip(guiGraphics, mouseX, mouseY));
			if (recipeCategoryTitle.isMouseOver(mouseX, mouseY)) {
				JivTooltip tooltip = new JivTooltip();
				recipeCategoryTitle.getTooltip(tooltip);
				if (!logic.hasAllCategories()) {
					tooltip.addKeyUsageComponent("jiv.tooltip.show.all.recipes.hotkey", keyBindings.getLeftClick());
				}
				tooltip.draw(guiGraphics, mouseX, mouseY);
			}
		}

		screenExtensions.draw(guiGraphics, mouseX, mouseY);
		if (!interactiveIngredientTooltipController.isVisible()) {
			screenExtensions.drawTooltips(guiGraphics, mouseX, mouseY);
			if (uiRoot != null) {
				guiGraphics.nextStratum();
				uiRoot.renderOverlays(new GuiGraphicsCanvas(guiGraphics, font, uiRoot.theme()));
			}
		}

		if (DebugConfig.isDebugGuisEnabled()) {
			for (ImmutableRect2i rect : List.of(idealArea, area, getRecipeLayoutsArea())) {
				GuiColor color = rect == idealArea ? GuiColor.DEBUG_RECIPE_GUI_IDEAL_AREA :
					rect == area ? GuiColor.DEBUG_RECIPE_GUI_AREA : GuiColor.DEBUG_RECIPE_LAYOUTS_AREA;
				guiGraphics.fill(rect.x(), rect.y(), rect.x() + rect.width(), rect.y() + rect.height(), JivGuiColors.getColor(color));
			}
		}
	}

	private static ImmutableRect2i calculateAreaToFitLayouts(ImmutableRect2i idealArea, int screenWidth, int recipeWidth) {
		if (recipeWidth == 0) {
			return idealArea;
		}
		final int padding = 2 * borderPadding;
		int width = minGuiWidth - padding;

		width = Math.max(recipeWidth, width);

		final int newWidth = width + padding;
		final int newX = (screenWidth - newWidth) / 2;

		return new ImmutableRect2i(
			newX,
			idealArea.getY(),
			newWidth,
			idealArea.getHeight()
		);
	}

	@Override
	public void tick() {
		super.tick();

		if (uiRoot != null) {
			uiRoot.tick();
		}
		this.layouts.tick();
		this.optionButtons.tick();
		this.logic.tick();
	}

	@Override
	public boolean isMouseOver(double mouseX, double mouseY) {
		if (minecraft.screen == this) {
			updateScreenExtensions();
			return area.contains(mouseX, mouseY) ||
				screenExtensions.areas().anyMatch(r -> mouseX >= r.left() && mouseX < r.right() && mouseY >= r.top() && mouseY < r.bottom()) ||
				(uiRoot != null && uiRoot.occupiedRects().stream().anyMatch(rect -> rect.contains(mouseX, mouseY)));
		}
		return false;
	}

	@Override
	public Stream<IClickableIngredientInternal<?>> getIngredientUnderMouse(double mouseX, double mouseY) {
		if (isOpen()) {
			updateScreenExtensions();
			if (interactiveIngredientTooltipController.isVisible()) {
				return interactiveIngredientTooltipController.getIngredientUnderMouse(mouseX, mouseY);
			}
			Stream<IClickableIngredientInternal<?>> extras = screenExtensions.slots(mouseX, mouseY)
				.flatMap(s -> s.slot().getDisplayedIngredient().stream().map(i ->
					new eakerzt.jiv.gui.input.ClickableIngredientInternal<>(
						new eakerzt.jiv.gui.overlay.elements.IngredientElement<>(i), s::isMouseOver, false, true)));
			return Stream.concat(extras, Stream.concat(
				craftingStations.getIngredientUnderMouse(mouseX, mouseY),
				layouts.getIngredientUnderMouse(mouseX, mouseY)
			));
		}
		return Stream.empty();
	}

	@Override
	public Stream<IDraggableIngredientInternal<?>> getDraggableIngredientUnderMouse(double mouseX, double mouseY) {
		return Stream.empty();
	}

	@Override
	public void mouseMoved(double mouseX, double mouseY) {
		if (uiRoot != null) {
			uiRoot.onMouseMove(mouseX, mouseY);
		}
		updateInteractiveIngredientTooltip(mouseX, mouseY);
		layouts.mouseMoved(mouseX, mouseY);
	}

	private void updateInteractiveIngredientTooltip(double mouseX, double mouseY) {
		if (!keyBindings.getPauseRecipeCycling().isDown()) {
			interactiveIngredientTooltipController.hide();
			return;
		}
		if (!interactiveIngredientTooltipController.isVisible()) {
			openInteractiveIngredientTooltip(mouseX, mouseY);
		}
	}

	public IGuiInputLayer getForegroundInputLayer() {
		return this.interactiveIngredientTooltipController;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (screenExtensions.dragged(event, dragX, dragY)) return true;
		if (uiMouseDown && event.button() == 0 && uiRoot != null) {
			uiRoot.onMouseDrag(event.x(), event.y(), dragX, dragY, event.button(), event.modifiers());
			return true;
		}
		InputConstants.Key input = InputConstants.Type.MOUSE.getOrCreate(event.button());
		return layouts.mouseDragged(event.x(), event.y(), input, dragX, dragY);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		updateScreenExtensions();
		if (screenExtensions.scrolled(mouseX, mouseY, scrollX, scrollY)) return true;
		if (interactiveIngredientTooltipController.handleMouseScrolled(mouseX, mouseY, scrollX, scrollY).isPresent()) {
			return true;
		}
		if (uiRoot != null && uiRoot.onMouseScroll(mouseX, mouseY, scrollX, scrollY)) {
			return true;
		}
		if (this.inputHandler.handleMouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
			return true;
		}

		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean doubleClick) {
		updateScreenExtensions();
		if (screenExtensions.clicked(mouseButtonEvent)) return true;
		if (!interactiveIngredientTooltipController.isVisible() && mouseButtonEvent.button() == 0 && uiRoot != null &&
			uiRoot.onMouseDown(mouseButtonEvent.x(), mouseButtonEvent.y(), mouseButtonEvent.button(), mouseButtonEvent.modifiers(), doubleClick)) {
			uiMouseDown = true;
			return true;
		}
		boolean handled = UserInput.fromVanilla(mouseButtonEvent, doubleClick, InputType.SIMULATE)
			.map(this::handleInput)
			.orElse(false);

		if (handled) {
			return true;
		}
		return super.mouseClicked(mouseButtonEvent, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
		if (screenExtensions.released(mouseButtonEvent)) {
			updateScreenExtensions();
			return true;
		}
		if (uiMouseDown && mouseButtonEvent.button() == 0) {
			uiMouseDown = false;
			if (uiRoot != null) {
				uiRoot.onMouseUp(mouseButtonEvent.x(), mouseButtonEvent.y(), mouseButtonEvent.button(), mouseButtonEvent.modifiers());
			}
			return true;
		}
		boolean handled = MouseUserInput.fromVanilla(mouseButtonEvent, false, InputType.EXECUTE)
			.map(this::handleInput)
			.orElse(false);

		if (handled) {
			return true;
		}
		return super.mouseReleased(mouseButtonEvent);
	}

	@Override
	public boolean keyPressed(KeyEvent keyEvent) {
		if (uiRoot != null && uiRoot.onKeyDown(keyEvent.key(), keyEvent.scancode(), keyEvent.modifiers())) {
			return true;
		}
		UserInput input = UserInput.fromVanilla(keyEvent, InputType.IMMEDIATE);
		return handleInput(input);
	}

	private boolean handleInput(UserInput input) {
		IGuiProperties guiProperties = this.getProperties();
		if (guiProperties == null) {
			return false;
		}
		return this.inputHandler.handleUserInput(this, guiProperties, input, keyBindings);
	}

	public boolean isOpen() {
		return minecraft.screen == this;
	}

	private void reopenIfOpen() {
		if (isOpen() && minecraft != null) {
			Screen currentParentScreen = parentScreen;
			minecraft.setScreen(currentParentScreen);
			parentScreen = currentParentScreen;
			open();
		}
	}

	private void open() {
		if (!isOpen()) {
			parentScreen = minecraft.screen;
		}
		minecraft.setScreen(this);
	}

	@Override
	public void onClose() {
		screenExtensions.clear();
		if (isOpen()) {
			minecraft.setScreen(parentScreen);
			parentScreen = null;
			logic.clearHistory();
			return;
		}
		super.onClose();
	}

	@Override
	public void removed() {
		this.init = false;
		this.uiMouseDown = false;
		inputHandler.handleGuiChange();
		if (uiRoot != null) {
			uiRoot.dispose();
			uiRoot = null;
		}
		screenExtensions.clear();
		super.removed();
	}

	@Override
	public void show(List<IFocus<?>> focuses) {
		IFocusGroup checkedFocuses = focusFactory.createFocusGroup(focuses);
		if (logic.showFocus(checkedFocuses)) {
			open();
		}
	}

	@Override
	public void showTypes(List<IRecipeType<?>> recipeTypes) {
		ErrorUtil.checkNotEmpty(recipeTypes, "recipeTypes");

		if (logic.showCategories(recipeTypes)) {
			open();
		}
	}

	@Override
	public <T> void showRecipes(IRecipeCategory<T> recipeCategory, List<T> recipes, List<IFocus<?>> focuses) {
		ErrorUtil.checkNotNull(recipeCategory, "recipeCategory");
		ErrorUtil.checkNotEmpty(recipes, "recipes");
		IFocusGroup checkedFocuses = focusFactory.createFocusGroup(focuses);

		IFocusedRecipes<T> focusedRecipes = new StaticFocusedRecipes<>(recipeCategory, recipes);
		if (logic.showRecipes(focusedRecipes, checkedFocuses)) {
			open();
		}
	}

	@Override
	public <T> Optional<T> getIngredientUnderMouse(IIngredientType<T> ingredientType) {
		double x = MouseUtil.getX();
		double y = MouseUtil.getY();

		return getIngredientUnderMouse(x, y)
			.map(IClickableIngredientInternal::getTypedIngredient)
			.flatMap(i -> i.getIngredient(ingredientType).stream())
			.findFirst();
	}

	public Optional<IRecipeLayoutWithButtons<?>> getRecipeLayoutUnderMouse(double mouseX, double mouseY) {
		if (!isOpen()) {
			return Optional.empty();
		}
		return layouts.getRecipeLayoutUnderMouse(mouseX, mouseY);
	}

	public void back() {
		logic.back();
	}

	public void forward() {
		logic.forward();
	}

	private boolean openInteractiveIngredientTooltip(double mouseX, double mouseY) {
		updateScreenExtensions();
		var extraSlot = screenExtensions.slots(mouseX, mouseY).findFirst();
		if (extraSlot.isPresent()) {
			var slot = extraSlot.get();
			return interactiveIngredientTooltipController.show(slot, slot::isMouseOver, mouseX, mouseY);
		}
		Optional<RecipeSlotUnderMouse> craftingStation = craftingStations.getSlotUnderMouse(mouseX, mouseY);
		if (craftingStation.isPresent()) {
			RecipeSlotUnderMouse slotUnderMouse = craftingStation.get();
			return interactiveIngredientTooltipController.show(
				slotUnderMouse,
				slotUnderMouse::isMouseOver,
				mouseX,
				mouseY
			);
		}
		return getRecipeLayoutUnderMouse(mouseX, mouseY)
			.map(IRecipeLayoutWithButtons::getRecipeLayout)
			.flatMap(layout -> layout.getSlotUnderMouse(mouseX, mouseY)
				.map(slotUnderMouse -> interactiveIngredientTooltipController.show(
					slotUnderMouse,
					RecipeSlotClickTargetFactory.createMouseOverable(layout, slotUnderMouse),
					mouseX,
					mouseY
				)))
			.orElse(false);
	}

	private void updateLayout() {
		if (!init || uiRoot == null || window == null || body == null || layoutsHost == null) {
			return;
		}

		this.interactiveIngredientTooltipController.hide();
		uiRoot.layoutIfNeeded();
		List<IRecipeLayoutWithButtons<?>> recipeLayoutsWithButtons = logic.getVisibleRecipeLayoutsWithButtons(
			getRecipeLayoutsArea().height(), minRecipePadding, getParentContainerMenu(), bookmarks, this);
		this.layouts.setRecipeLayoutsWithButtons(recipeLayoutsWithButtons);
		this.layoutsHost.syncDeclarativeCards();
		this.layouts.tick();

		int panelWidth = calculateAreaToFitLayouts(idealArea, width, layouts.getWidth()).width();
		body.width(panelWidth);
		if (tabNavigation != null) {
			tabNavigation.width(panelWidth);
		}
		window.tabOffsetX(Math.max(0, (panelWidth - idealArea.width()) / 2));
		layoutsHost.updateDimensions(panelWidth - 2 * borderPadding, getRecipeLayoutsArea().height(), logic.getRecipesPerPage());
		pageString = logic.getPageString();
		craftingStations.updateStations(logic.getCraftingStations().toList(), idealArea.height() - optionButtons.height() - 8);
		recipeGuiTabs.initDslLayout(idealArea.width() - 4);
		screenExtensions.setLayouts(recipeLayoutsWithButtons);
		uiRoot.layoutIfNeeded();
		updateScreenExtensions();
	}

	private void updateScreenExtensions() {
		if (!init) return;
		screenExtensions.update(new GuiProperties(getClass(), area.x(), area.y(), area.width(), area.height(), width, height),
			area.height() - optionButtons.height() - 8);
	}

	private ImmutableRect2i getRecipeLayoutsArea() {
		return layoutsHost == null ? ImmutableRect2i.EMPTY : toImmutableRect(layoutsHost.globalRect());
	}

	@Nullable
	public AbstractContainerMenu getParentContainerMenu() {
		AbstractContainerScreen<?> containerScreen = getParentContainerScreen();
		if (containerScreen == null) {
			return null;
		}
		return containerScreen.getMenu();
	}

	@Nullable
	public AbstractContainerScreen<?> getParentContainerScreen() {
		Screen screen;
		if (parentScreen == null) {
			screen = Minecraft.getInstance().screen;
		} else {
			screen = parentScreen;
		}
		if (screen instanceof AbstractContainerScreen<?> containerScreen) {
			return containerScreen;
		}
		return null;
	}

	@Override
	public Optional<Screen> getParentScreen() {
		return Optional.ofNullable(parentScreen);
	}

	@Nullable
	public IGuiProperties getProperties() {
		if (width <= 0 || height <= 0) {
			return null;
		}
		int extraWidth = getLeftSideExtraWidth();
		ImmutableRect2i recipeArea = getArea();
		int guiXSize = recipeArea.getWidth() + extraWidth;
		int guiYSize = recipeArea.getHeight();
		updateScreenExtensions();
		int left = recipeArea.getX() - extraWidth, top = recipeArea.getY();
		int right = left + guiXSize, bottom = top + guiYSize;
		if (uiRoot != null) {
			for (Rect bounds : uiRoot.occupiedRects()) {
				left = Math.min(left, bounds.x());
				right = Math.max(right, bounds.right());
				top = Math.min(top, bounds.y());
				bottom = Math.max(bottom, bounds.bottom());
			}
		}
		for (var bounds : screenExtensions.areas().toList()) {
			if (bounds.width() <= 0 || bounds.height() <= 0) continue;
			left = Math.min(left, bounds.left()); right = Math.max(right, bounds.right());
			top = Math.min(top, bounds.top()); bottom = Math.max(bottom, bounds.bottom());
		}
		guiXSize = right - left; guiYSize = bottom - top;
		if (guiXSize <= 0 || guiYSize <= 0) {
			return null;
		}
		return new GuiProperties(
			getClass(),
			left,
			top,
			guiXSize,
			guiYSize,
			width,
			height
		);
	}

	private static class UserInputHandler implements IUserInputHandler {
		private final RecipesGui recipesGui;

		public UserInputHandler(RecipesGui recipesGui) {
			this.recipesGui = recipesGui;
		}

		@Override
		public Optional<IUserInputHandler> handleUserInput(Screen screen, IGuiProperties guiProperties, UserInput input, IInternalKeyMappings keyBindings) {
			double mouseX = input.getMouseX();
			double mouseY = input.getMouseY();

			if (recipesGui.isMouseOver(mouseX, mouseY)) {
				if (recipesGui.recipeCategoryTitle.isMouseOver(mouseX, mouseY)) {
					if (input.is(keyBindings.getLeftClick()))
						if (input.isSimulate() || recipesGui.logic.showAllRecipes()) {
							return Optional.of(this);
						}
				}
			}

			Minecraft minecraft = Minecraft.getInstance();
			if (input.is(keyBindings.getCloseRecipeGui()) || input.is(minecraft.options.keyInventory)) {
				if (!input.isSimulate()) {
					recipesGui.onClose();
				}
				return Optional.of(this);
			} else if (input.is(keyBindings.getRecipeBack())) {
				if (!input.isSimulate()) {
					recipesGui.back();
				}
				return Optional.of(this);
			} else if (input.is(keyBindings.getRecipeForward())) {
				if (!input.isSimulate()) {
					recipesGui.forward();
				}
				return Optional.of(this);
			} else if (input.is(keyBindings.getNextCategory())) {
				if (!input.isSimulate()) {
					recipesGui.logic.nextRecipeCategory();
				}
				return Optional.of(this);
			} else if (input.is(keyBindings.getPreviousCategory())) {
				if (!input.isSimulate()) {
					recipesGui.logic.previousRecipeCategory();
				}
				return Optional.of(this);
			} else if (input.is(keyBindings.getNextRecipePage())) {
				if (!input.isSimulate()) {
					recipesGui.logic.nextPage();
				}
				return Optional.of(this);
			} else if (input.is(keyBindings.getPreviousRecipePage())) {
				if (!input.isSimulate()) {
					recipesGui.logic.previousPage();
				}
				return Optional.of(this);
			}

			return Optional.empty();
		}

		@Override
		public Optional<IUserInputHandler> handleMouseScrolled(double mouseX, double mouseY, double scrollDeltaX, double scrollDeltaY) {
			if (recipesGui.isMouseOver(mouseX, mouseY)) {
				Minecraft minecraft = Minecraft.getInstance();
				if (minecraft.hasShiftDown()) {
					if (scrollDeltaY < 0) {
						recipesGui.logic.nextRecipeCategory();
						return Optional.of(this);
					} else if (scrollDeltaY > 0) {
						recipesGui.logic.previousRecipeCategory();
						return Optional.of(this);
					}
				} else {
					if (scrollDeltaY < 0) {
						recipesGui.logic.nextPage();
						return Optional.of(this);
					} else if (scrollDeltaY > 0) {
						recipesGui.logic.previousPage();
						return Optional.of(this);
					}
				}
			}

			return Optional.empty();
		}
	}

}
