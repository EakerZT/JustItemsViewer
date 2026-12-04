package eakerzt.jiv.api.gui.builder;

import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.api.recipe.RecipeIngredientRole;

import java.util.List;
import java.util.Optional;

/**
 * Context passed to {@code IRecipeCategory#buildRecipeUI} to look up declared recipe slots
 * and recipe display metadata while building a declarative {@code et-uilib} render tree.
 */
public interface IRecipeUIContext {
	List<IRecipeSlotDrawable> slots();

	List<IRecipeSlotDrawable> slots(RecipeIngredientRole role);

	Optional<IRecipeSlotDrawable> slotByName(String slotName);

	boolean isShapeless();
}
