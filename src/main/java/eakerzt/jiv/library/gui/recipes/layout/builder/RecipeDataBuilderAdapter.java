package eakerzt.jiv.library.gui.recipes.layout.builder;

import eakerzt.jiv.api.gui.builder.IIngredientAcceptor;
import eakerzt.jiv.api.gui.builder.IRecipeDataBuilder;
import eakerzt.jiv.api.gui.builder.IRecipeDataSlotBuilder;
import eakerzt.jiv.api.gui.builder.IRecipeLayoutBuilder;
import eakerzt.jiv.api.gui.builder.IRecipeSlotBuilder;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotRichTooltipCallback;
import eakerzt.jiv.api.ingredients.IIngredientType;
import eakerzt.jiv.api.ingredients.ITypedIngredient;
import eakerzt.jiv.api.recipe.RecipeIngredientRole;
import eakerzt.jiv.common.util.ErrorUtil;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Adapts an {@link IRecipeLayoutBuilder} (either the indexing supplier builder or the live layout builder)
 * to the pure data {@link IRecipeDataBuilder} contract.
 */
public final class RecipeDataBuilderAdapter implements IRecipeDataBuilder {
	private final IRecipeLayoutBuilder delegate;

	public RecipeDataBuilderAdapter(IRecipeLayoutBuilder delegate) {
		this.delegate = delegate;
	}

	@Override
	public IRecipeDataBuilder addInput(String slotName, Consumer<IRecipeDataSlotBuilder> config) {
		return addSlot(RecipeIngredientRole.INPUT, slotName, config);
	}

	@Override
	public IRecipeDataBuilder addOutput(String slotName, Consumer<IRecipeDataSlotBuilder> config) {
		return addSlot(RecipeIngredientRole.OUTPUT, slotName, config);
	}

	@Override
	public IRecipeDataBuilder addCatalyst(String slotName, Consumer<IRecipeDataSlotBuilder> config) {
		return addSlot(RecipeIngredientRole.CRAFTING_STATION, slotName, config);
	}

	@Override
	public IRecipeDataBuilder addDecoration(String slotName, Consumer<IRecipeDataSlotBuilder> config) {
		return addSlot(RecipeIngredientRole.RENDER_ONLY, slotName, config);
	}

	@Override
	public IRecipeDataBuilder indexInput(Consumer<IIngredientAcceptor<?>> config) {
		return addIndexed(RecipeIngredientRole.INPUT, config);
	}

	@Override
	public IRecipeDataBuilder indexOutput(Consumer<IIngredientAcceptor<?>> config) {
		return addIndexed(RecipeIngredientRole.OUTPUT, config);
	}

	@Override
	public IRecipeDataBuilder indexCatalyst(Consumer<IIngredientAcceptor<?>> config) {
		return addIndexed(RecipeIngredientRole.CRAFTING_STATION, config);
	}

	private IRecipeDataBuilder addIndexed(RecipeIngredientRole role, Consumer<IIngredientAcceptor<?>> config) {
		ErrorUtil.checkNotNull(config, "config");
		config.accept(delegate.addInvisibleIngredients(role));
		return this;
	}

	private IRecipeDataBuilder addSlot(RecipeIngredientRole role, String slotName, Consumer<IRecipeDataSlotBuilder> config) {
		ErrorUtil.checkNotNull(slotName, "slotName");
		ErrorUtil.checkNotNull(config, "config");
		IRecipeSlotBuilder slotBuilder = delegate.addSlot(role).setSlotName(slotName);
		config.accept(new SlotAdapter(slotBuilder));
		return this;
	}

	private static final class SlotAdapter implements IRecipeDataSlotBuilder {
		private final IRecipeSlotBuilder delegate;

		private SlotAdapter(IRecipeSlotBuilder delegate) {
			this.delegate = delegate;
		}

		@Override
		public IRecipeDataSlotBuilder nonConsumed(boolean nonConsumed) {
			delegate.setNonConsumed(nonConsumed);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder chance(double chance) {
			delegate.setChance(chance);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder showChance(boolean showChance) {
			delegate.setShowChance(showChance);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder tooltip(IRecipeSlotRichTooltipCallback tooltipCallback) {
			delegate.addRichTooltipCallback(tooltipCallback);
			return this;
		}

		@Override
		public ContextMap getContextMap() {
			return delegate.getContextMap();
		}

		@Override
		public IRecipeDataSlotBuilder add(SlotDisplay slotDisplay) {
			delegate.add(slotDisplay);
			return this;
		}

		@Override
		public <I> IRecipeDataSlotBuilder add(IIngredientType<I> ingredientType, SlotDisplay slotDisplay) {
			delegate.add(ingredientType, slotDisplay);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder add(ItemStack itemStack) {
			delegate.add(itemStack);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder add(ItemLike itemLike) {
			delegate.add(itemLike);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder add(ItemStackTemplate itemStackTemplate) {
			delegate.add(itemStackTemplate);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder add(Fluid fluid) {
			delegate.add(fluid);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder add(Fluid fluid, long amount) {
			delegate.add(fluid, amount);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder add(Fluid fluid, long amount, DataComponentPatch component) {
			delegate.add(fluid, amount, component);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder add(Ingredient ingredient) {
			delegate.add(ingredient);
			return this;
		}

		@Override
		public <I> IRecipeDataSlotBuilder add(IIngredientType<I> ingredientType, Ingredient ingredient) {
			delegate.add(ingredientType, ingredient);
			return this;
		}

		@Override
		public <I> IRecipeDataSlotBuilder add(ITypedIngredient<I> typedIngredient) {
			delegate.add(typedIngredient);
			return this;
		}

		@Override
		public <I> IRecipeDataSlotBuilder add(IIngredientType<I> ingredientType, I ingredient) {
			delegate.add(ingredientType, ingredient);
			return this;
		}

		@Override
		public <I> IRecipeDataSlotBuilder addIngredients(IIngredientType<I> ingredientType, List<@Nullable I> ingredients) {
			delegate.addIngredients(ingredientType, ingredients);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder addIngredientsUnsafe(List<?> ingredients) {
			delegate.addIngredientsUnsafe(ingredients);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder addTypedIngredients(List<ITypedIngredient<?>> ingredients) {
			delegate.addTypedIngredients(ingredients);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder addOptionalTypedIngredients(List<Optional<ITypedIngredient<?>>> ingredients) {
			delegate.addOptionalTypedIngredients(ingredients);
			return this;
		}

		@Override
		public IRecipeDataSlotBuilder addItemStacks(List<ItemStack> itemStacks) {
			delegate.addItemStacks(itemStacks);
			return this;
		}
	}
}
