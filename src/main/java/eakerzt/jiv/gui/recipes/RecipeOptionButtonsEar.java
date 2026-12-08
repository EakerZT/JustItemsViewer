package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.common.Internal;
import eakerzt.jiv.common.config.IClientConfig;
import eakerzt.jiv.common.config.RecipeSorterStage;
import eakerzt.jiv.common.gui.textures.Textures;
import eakerzt.jiv.gui.elements.JivThemeRenderer;
import net.minecraft.network.chat.Component;
import xyz.eaker.etlib.ui.core.Insets;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.ui.widget.IconButton;
import xyz.eaker.etlib.api.ui.ETUI;

import java.util.List;

/**
 * Seamless bottom-left ear declared via {@code etlib} DSL ({@link UI#leftEar}),
 * hosting the recipe sort toggle buttons (Bookmarks First / Craftable First).
 */
public final class RecipeOptionButtonsEar {
	private static final int BUTTON_SIZE = 16;

	private final UIElement earElement;
	private final Runnable onValueChanged;
	private boolean bookmarksFirst;
	private boolean craftableFirst;

	public RecipeOptionButtonsEar(Runnable onValueChanged) {
		this.onValueChanged = onValueChanged;
		Textures textures = Internal.getTextures();

		Component bookmarksDisabled = Component.translatable("jiv.tooltip.recipe.sort.bookmarks.first.disabled");
		Component bookmarksEnabled = Component.translatable("jiv.tooltip.recipe.sort.bookmarks.first.enabled");
		Component craftableDisabled = Component.translatable("jiv.tooltip.recipe.sort.craftable.first.disabled");
		Component craftableEnabled = Component.translatable("jiv.tooltip.recipe.sort.craftable.first.enabled");

		syncState(false);

		IconButton bookmarksBtn = ETUI.iconButton(JivThemeRenderer.asDrawable(textures.getBookmarksFirst()))
			.selectedWhen(() -> bookmarksFirst);
		bookmarksBtn.size(BUTTON_SIZE, BUTTON_SIZE)
			.richTooltip(() -> List.of(bookmarksFirst ? bookmarksEnabled : bookmarksDisabled))
			.onClick(e -> toggleStage(RecipeSorterStage.BOOKMARKED));

		IconButton craftableBtn = ETUI.iconButton(JivThemeRenderer.asDrawable(textures.getCraftableFirst()))
			.selectedWhen(() -> craftableFirst);
		craftableBtn.size(BUTTON_SIZE, BUTTON_SIZE)
			.richTooltip(() -> List.of(craftableFirst ? craftableEnabled : craftableDisabled))
			.onClick(e -> toggleStage(RecipeSorterStage.CRAFTABLE));

		this.earElement = ETUI.leftEar(
			ETUI.column(c -> c.gap(0), bookmarksBtn, craftableBtn)
		).padding(new Insets(5, 5, 4, 5));
	}

	public UIElement element() {
		return earElement;
	}

	public int height() {
		int h = earElement.globalRect().height();
		return h > 0 ? h : (BUTTON_SIZE * 2 + 10);
	}

	public void tick() {
		syncState(true);
	}

	private void toggleStage(RecipeSorterStage stage) {
		IClientConfig clientConfig = Internal.getClientConfigs().getClientConfig();
		boolean next = !stage.isEnabled(clientConfig);
		stage.setEnabled(clientConfig, next);
		syncState(false);
		onValueChanged.run();
	}

	private void syncState(boolean notifyIfChanged) {
		IClientConfig clientConfig = Internal.getClientConfigs().getClientConfig();
		boolean nextBookmarks = RecipeSorterStage.BOOKMARKED.isEnabled(clientConfig);
		boolean nextCraftable = RecipeSorterStage.CRAFTABLE.isEnabled(clientConfig);
		boolean changed = (nextBookmarks != bookmarksFirst) || (nextCraftable != craftableFirst);
		this.bookmarksFirst = nextBookmarks;
		this.craftableFirst = nextCraftable;
		if (notifyIfChanged && changed) {
			onValueChanged.run();
		}
	}
}
