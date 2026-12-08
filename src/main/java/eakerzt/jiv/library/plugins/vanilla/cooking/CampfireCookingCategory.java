package eakerzt.jiv.library.plugins.vanilla.cooking;

import eakerzt.jiv.api.constants.RecipeTypes;
import eakerzt.jiv.api.gui.builder.IRecipeLayoutBuilder;
import eakerzt.jiv.api.gui.builder.IRecipeUIContext;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.api.gui.widgets.IRecipeExtrasBuilder;
import eakerzt.jiv.api.helpers.IGuiHelper;
import eakerzt.jiv.api.recipe.IFocusGroup;
import eakerzt.jiv.common.gui.JivGuiColors;
import eakerzt.jiv.common.gui.JivGuiColors.GuiColor;
import eakerzt.jiv.gui.recipes.JivRecipeUI;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;
import xyz.eaker.etlib.ui.core.Align;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.api.ui.ETUI;

import java.util.List;

public class CampfireCookingCategory extends AbstractCookingCategory<CampfireCookingRecipe> {
	public CampfireCookingCategory(IGuiHelper guiHelper) {
		super(guiHelper, RecipeTypes.CAMPFIRE_COOKING, Blocks.CAMPFIRE, "gui.jiv.category.campfire", 400, 82, 44);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CampfireCookingRecipe> recipeHolder, IFocusGroup focuses) {
		CampfireCookingRecipe recipe = recipeHolder.value();
		RecipeDisplay display = recipe.display().getFirst();
		if (display instanceof FurnaceRecipeDisplay furnaceRecipeDisplay) {
			builder.addInputSlot(1, 1)
				.setStandardSlotBackground()
				.add(furnaceRecipeDisplay.ingredient());

			builder.addOutputSlot(61, 9)
				.setOutputSlotBackground()
				.add(furnaceRecipeDisplay.result());
		}
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<CampfireCookingRecipe> recipeHolder, IFocusGroup focuses) {
		CampfireCookingRecipe recipe = recipeHolder.value();
		RecipeDisplay display = recipe.display().getFirst();
		if (display instanceof FurnaceRecipeDisplay furnaceRecipeDisplay) {
			int cookTime = furnaceRecipeDisplay.duration();
			if (cookTime <= 0) {
				cookTime = regularCookTime;
			}
			builder.addAnimatedRecipeArrowWidget(cookTime)
				.setPosition(26, 7);
			builder.addAnimatedRecipeFlameWidget(300)
				.setPosition(1, 20);

			addCookTime(builder, furnaceRecipeDisplay);
		}
	}

	@Override
	public @Nullable UIElement buildRecipeUI(IRecipeUIContext ctx, RecipeHolder<CampfireCookingRecipe> recipeHolder, IFocusGroup focuses) {
		CampfireCookingRecipe recipe = recipeHolder.value();
		RecipeDisplay display = recipe.display().getFirst();
		if (!(display instanceof FurnaceRecipeDisplay furnaceRecipeDisplay)) {
			return null;
		}
		List<IRecipeSlotDrawable> allSlots = ctx.slots();
		if (allSlots.size() < 2) {
			return null;
		}
		int cookTime = furnaceRecipeDisplay.duration() > 0 ? furnaceRecipeDisplay.duration() : regularCookTime;

		UIElement mainRow = ETUI.row(r -> r.alignCross(Align.CENTER),
			ETUI.column(c -> c.gap(2).alignCross(Align.CENTER),
				JivRecipeUI.slot(allSlots.get(0)),
				JivRecipeUI.animatedFlame(300)),
			ETUI.spacer(1),
			JivRecipeUI.animatedArrow(cookTime),
			ETUI.spacer(1),
			JivRecipeUI.outputSlot(allSlots.get(1))
		).size(getWidth(), getHeight());

		return ETUI.stack(s -> {
			s.put(mainRow, Align.START, Align.START);
			if (cookTime > 0) {
				Component timeText = Component.translatable("gui.jiv.category.smelting.time.seconds", cookTime / 20);
				UIElement timeLabel = ETUI.richLabel(timeText)
					.color(() -> JivGuiColors.getColor(GuiColor.RECIPE_COOKING_TIME_TEXT));
				s.put(timeLabel, Align.CENTER, Align.END);
			}
		}).size(getWidth(), getHeight());
	}
}
