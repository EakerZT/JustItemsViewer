package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.helpers.IGuiHelper;
import eakerzt.jiv.api.recipe.IRecipeManager;
import eakerzt.jiv.api.recipe.category.IRecipeCategory;
import eakerzt.jiv.common.Internal;
import eakerzt.jiv.common.gui.JivGuiColors;
import eakerzt.jiv.common.gui.JivTooltip;
import eakerzt.jiv.common.input.IUserInputHandler;
import eakerzt.jiv.common.input.handlers.CombinedInputHandler;
import eakerzt.jiv.common.util.ImmutableRect2i;
import eakerzt.jiv.common.util.MathUtil;
import eakerzt.jiv.gui.PageNavigation;
import eakerzt.jiv.gui.elements.JivThemeRenderer;
import eakerzt.jiv.gui.input.IPaged;
import eakerzt.jiv.gui.input.handlers.ProxyInputHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import xyz.eaker.etlib.ui.core.Align;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.ui.widget.DynamicTabController;
import xyz.eaker.etlib.ui.widget.IconButton;
import xyz.eaker.etlib.ui.widget.Label;
import xyz.eaker.etlib.ui.widget.TabEntry;
import xyz.eaker.etlib.api.ui.ETUI;

import java.util.ArrayList;
import java.util.List;

/**
 * The area drawn on top and bottom of the {@link RecipesGui} that show the recipe categories.
 */
public class RecipeGuiTabs implements IPaged {
	private static final int TAB_GUI_OVERLAP = 3;
	private static final int TAB_HORIZONTAL_INSET = 2;
	private static final int NAVIGATION_HEIGHT = 20;

	private final IRecipeGuiLogic recipeGuiLogic;
	private final List<RecipeGuiTab> tabs = new ArrayList<>();
	private final PageNavigation pageNavigation;
	private final IRecipeManager recipeManager;
	private final IGuiHelper guiHelper;
	private IUserInputHandler inputHandler;
	private ImmutableRect2i area = ImmutableRect2i.EMPTY;

	private int pageCount = 1;
	private int pageNumber = 0;
	private int categoriesPerPage = 1;
	private final DynamicTabController tabController = new DynamicTabController();
	private final Label pageLabel = ETUI.label("1/1")
		.color(() -> JivGuiColors.getColor(JivGuiColors.GuiColor.PAGE_NAVIGATION_TEXT))
		.shadow(true);
	private final UIElement navigation;
	private boolean dslLayout;

	public RecipeGuiTabs(IRecipeGuiLogic recipeGuiLogic, IRecipeManager recipeManager, IGuiHelper guiHelper) {
		this.recipeGuiLogic = recipeGuiLogic;
		this.pageNavigation = new PageNavigation(this, true);
		this.recipeManager = recipeManager;
		this.guiHelper = guiHelper;
		this.inputHandler = this.pageNavigation.createInputHandler();
		IconButton previous = ETUI.iconButton(JivThemeRenderer.asDrawable(Internal.getTextures().getArrowPrevious()));
		previous.size(NAVIGATION_HEIGHT, NAVIGATION_HEIGHT)
			.enabledWhen(this::hasPrevious)
			.onClick(e -> previousPage());
		IconButton next = ETUI.iconButton(JivThemeRenderer.asDrawable(Internal.getTextures().getArrowNext()));
		next.size(NAVIGATION_HEIGHT, NAVIGATION_HEIGHT)
			.enabledWhen(this::hasNext)
			.onClick(e -> nextPage());
		pageLabel.textAlign(Align.CENTER).weight(1);
		this.navigation = ETUI.row(r -> r.alignCross(Align.CENTER),
			previous, pageLabel, next)
			.height(NAVIGATION_HEIGHT)
			.visible(false)
			.occupiesScreenSpace(true)
			.background((canvas, rect) -> canvas.fillRect(rect.x(), rect.y(), rect.width(), rect.height(),
				JivGuiColors.getColor(JivGuiColors.GuiColor.PAGE_NAVIGATION_BACKGROUND)))
			.onScroll(e -> {
				if (e.deltaY() != 0) {
					if (e.deltaY() < 0) nextPage();
					else previousPage();
					e.consume();
				}
			});
		this.navigation.bindEffect(() -> {
			String activeId = tabController.activeTabId().get();
			if (activeId == null || activeId.equals(categoryId(recipeGuiLogic.getSelectedRecipeCategory()))) {
				return;
			}
			recipeGuiLogic.getRecipeCategories().stream()
				.filter(category -> categoryId(category).equals(activeId))
				.findFirst()
				.ifPresent(recipeGuiLogic::setRecipeCategory);
		});
	}

	public DynamicTabController tabController() {
		return tabController;
	}

	public UIElement navigation() {
		return navigation;
	}

	public void initDslLayout(int availableWidth) {
		dslLayout = true;
		List<IRecipeCategory<?>> categories = recipeGuiLogic.getRecipeCategories();
		categoriesPerPage = Math.max(1, availableWidth / RecipeGuiTab.TAB_WIDTH);
		pageCount = Math.max(1, MathUtil.divideCeil(categories.size(), categoriesPerPage));
		int selectedIndex = categories.indexOf(recipeGuiLogic.getSelectedRecipeCategory());
		pageNumber = Math.max(0, selectedIndex) / categoriesPerPage;
		navigation.width(availableWidth);
		updateDslLayout();
	}

	private void updateDslLayout() {
		List<IRecipeCategory<?>> categories = recipeGuiLogic.getRecipeCategories();
		int startIndex = pageNumber * categoriesPerPage;
		int endIndex = Math.min(categories.size(), startIndex + categoriesPerPage);
		List<TabEntry> entries = new ArrayList<>();
		for (int index = startIndex; index < endIndex; index++) {
			IRecipeCategory<?> category = categories.get(index);
			RecipeCategoryTab tab = new RecipeCategoryTab(recipeGuiLogic, category, 0, 0, recipeManager, guiHelper);
			var tooltipLines = tab.getTooltip().getLines().stream()
				.flatMap(line -> line.left().stream())
				.toList();
			entries.add(TabEntry.ofRichLines(categoryId(category), tooltipLines,
				JivThemeRenderer.asDrawable(RecipeCategoryIconUtil.create(category, recipeManager, guiHelper)), UIElement::new));
		}
		// The selected category may belong to a different page of the tab strip.
		tabController.setTabsWithActive(entries, categoryId(recipeGuiLogic.getSelectedRecipeCategory()));
		pageLabel.text((pageNumber + 1) + "/" + pageCount);
		navigation.visible(pageCount > 1);
	}

	private static String categoryId(IRecipeCategory<?> category) {
		return category.getRecipeType().getUid().toString();
	}

	public void initLayout(ImmutableRect2i recipeGuiArea) {
		List<IRecipeCategory<?>> categories = this.recipeGuiLogic.getRecipeCategories();
		if (categories.isEmpty()) {
			return;
		}

		final ImmutableRect2i tabsArea = recipeGuiArea
			.keepTop(RecipeGuiTab.TAB_HEIGHT)
			// move up above the recipe area and overlap the recipe gui
			.moveUp(RecipeGuiTab.TAB_HEIGHT - TAB_GUI_OVERLAP)
			// inset to avoid the recipe gui corners
			.cropLeft(TAB_HORIZONTAL_INSET)
			.cropRight(TAB_HORIZONTAL_INSET);

		categoriesPerPage = Math.min(tabsArea.getWidth() / RecipeGuiTab.TAB_WIDTH, categories.size());
		final int tabsWidth = categoriesPerPage * RecipeGuiTab.TAB_WIDTH;

		this.area = tabsArea.keepLeft(tabsWidth);

		pageCount = MathUtil.divideCeil(categories.size(), categoriesPerPage);

		IRecipeCategory<?> currentCategory = recipeGuiLogic.getSelectedRecipeCategory();
		int categoryIndex = categories.indexOf(currentCategory);
		pageNumber = categoryIndex / categoriesPerPage;

		ImmutableRect2i navigationArea = tabsArea
			.keepTop(NAVIGATION_HEIGHT)
			.moveUp(2 + NAVIGATION_HEIGHT); // move up and add a little padding

		pageNavigation.updateBounds(navigationArea);

		updateLayout();
	}

	private void updateLayout() {
		tabs.clear();
		List<IUserInputHandler> inputHandlers = new ArrayList<>();

		List<IRecipeCategory<?>> categories = recipeGuiLogic.getRecipeCategories();

		int tabX = area.getX();

		final int startIndex = pageNumber * categoriesPerPage;
		for (int i = 0; i < categoriesPerPage; i++) {
			int index = i + startIndex;
			if (index >= categories.size()) {
				break;
			}
			IRecipeCategory<?> category = categories.get(index);
			RecipeGuiTab tab = new RecipeCategoryTab(
				recipeGuiLogic,
				category,
				tabX,
				area.getY(),
				recipeManager,
				guiHelper
			);
			this.tabs.add(tab);
			inputHandlers.add(tab);
			tabX += RecipeGuiTab.TAB_WIDTH;
		}

		inputHandlers.add(this.pageNavigation.createInputHandler());
		this.inputHandler = new CombinedInputHandler("RecipeGuiTabs", inputHandlers);

		pageNavigation.updatePageNumber();
	}

	public void drawInactiveTabs(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, ImmutableRect2i panelArea) {
		IRecipeCategory<?> selectedCategory = recipeGuiLogic.getSelectedRecipeCategory();
		for (RecipeGuiTab tab : tabs) {
			if (!tab.isSelected(selectedCategory)) {
				tab.draw(false, guiGraphics, mouseX, mouseY, panelArea);
			}
		}
	}

	public void drawActiveTabAndOverlays(
		Minecraft minecraft,
		GuiGraphicsExtractor guiGraphics,
		int mouseX,
		int mouseY,
		float partialTicks,
		ImmutableRect2i panelArea
	) {
		IRecipeCategory<?> selectedCategory = recipeGuiLogic.getSelectedRecipeCategory();

		RecipeGuiTab hovered = null;
		for (RecipeGuiTab tab : tabs) {
			if (tab.isSelected(selectedCategory)) {
				tab.draw(true, guiGraphics, mouseX, mouseY, panelArea);
			}
			if (tab.isMouseOver(mouseX, mouseY)) {
				hovered = tab;
			}
		}

		pageNavigation.draw(minecraft, guiGraphics, mouseX, mouseY, partialTicks);

		if (hovered != null) {
			JivTooltip tooltip = hovered.getTooltip();
			tooltip.draw(guiGraphics, mouseX, mouseY);
		}
	}

	public void draw(Minecraft minecraft, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
		drawInactiveTabs(guiGraphics, mouseX, mouseY, ImmutableRect2i.EMPTY);
		drawActiveTabAndOverlays(minecraft, guiGraphics, mouseX, mouseY, partialTicks, ImmutableRect2i.EMPTY);
	}

	public IUserInputHandler createInputHandler() {
		return new ProxyInputHandler(() -> inputHandler);
	}

	@Override
	public boolean nextPage() {
		if (hasNext()) {
			pageNumber++;
		} else {
			pageNumber = 0;
		}
		if (dslLayout) updateDslLayout();
		else updateLayout();
		return true;
	}

	@Override
	public boolean hasNext() {
		return pageNumber + 1 < pageCount;
	}

	@Override
	public boolean previousPage() {
		if (hasPrevious()) {
			pageNumber--;
		} else {
			pageNumber = pageCount - 1;
		}
		if (dslLayout) updateDslLayout();
		else updateLayout();
		return true;
	}

	@Override
	public boolean hasPrevious() {
		return pageNumber > 0;
	}

	@Override
	public int getPageCount() {
		return pageCount;
	}

	@Override
	public int getPageNumber() {
		return pageNumber;
	}
}
