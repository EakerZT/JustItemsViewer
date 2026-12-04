package eakerzt.jiv.api.gui.builder;

import eakerzt.jiv.api.gui.ingredient.IRecipeSlotRichTooltipCallback;
import org.jetbrains.annotations.ApiStatus;

/**
 * Pure data/metadata slot builder used inside {@link IRecipeDataBuilder}.
 *
 * <p>Unlike {@link IRecipeSlotBuilder}, this builder intentionally excludes layout coordinates,
 * slot backgrounds, and fluid renderer sizing so recipe data declarations remain decoupled from
 * declarative {@code et-uilib} rendering in {@code IRecipeCategory#buildRecipeUI}.
 */
@ApiStatus.NonExtendable
public interface IRecipeDataSlotBuilder extends IIngredientAcceptor<IRecipeDataSlotBuilder> {
	/**
	 * Marks this slot as non-consumed (renders the native infinity badge and tooltip).
	 */
	default IRecipeDataSlotBuilder nonConsumed() {
		return nonConsumed(true);
	}

	/**
	 * Sets whether this slot is non-consumed.
	 */
	IRecipeDataSlotBuilder nonConsumed(boolean nonConsumed);

	/**
	 * Sets a probability in {@code [0, 1]} and enables the probability badge and tooltip.
	 * A probability of {@code 1.0} hides the badge and tooltip.
	 */
	IRecipeDataSlotBuilder chance(double chance);

	/**
	 * Shows or hides the configured probability badge and tooltip without altering its value.
	 */
	IRecipeDataSlotBuilder showChance(boolean showChance);

	/**
	 * Adds a rich tooltip callback for this slot.
	 */
	IRecipeDataSlotBuilder tooltip(IRecipeSlotRichTooltipCallback tooltipCallback);
}
