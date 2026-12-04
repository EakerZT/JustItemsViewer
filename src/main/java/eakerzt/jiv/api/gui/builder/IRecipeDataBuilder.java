package eakerzt.jiv.api.gui.builder;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.function.Consumer;

/**
 * Pure recipe data builder passed to {@code IRecipeCategory#buildRecipe}.
 *
 * <p>Declares named recipe slots and their ingredients/metadata without any pixel coordinates
 * or rendering configuration. Visual layout and widget styling are handled separately in
 * {@code IRecipeCategory#buildRecipeUI} via {@link IRecipeUIContext}.
 */
@ApiStatus.NonExtendable
public interface IRecipeDataBuilder {
	// --- Inputs (indexed for uses lookup, eligible for recipe transfer) ---

	IRecipeDataBuilder addInput(String slotName, Consumer<IRecipeDataSlotBuilder> config);

	default IRecipeDataBuilder addInput(String slotName, ItemStack itemStack) {
		return addInput(slotName, s -> s.add(itemStack));
	}

	default IRecipeDataBuilder addInput(String slotName, ItemLike itemLike) {
		return addInput(slotName, s -> s.add(itemLike));
	}

	default IRecipeDataBuilder addInput(String slotName, Ingredient ingredient) {
		return addInput(slotName, s -> s.add(ingredient));
	}

	default IRecipeDataBuilder addInput(String slotName, List<ItemStack> itemStacks) {
		return addInput(slotName, s -> s.addItemStacks(itemStacks));
	}

	default IRecipeDataBuilder addInput(String slotName, Fluid fluid, long amount) {
		return addInput(slotName, s -> s.add(fluid, amount));
	}

	default IRecipeDataBuilder addInput(String slotName, Fluid fluid, long amount, DataComponentPatch component) {
		return addInput(slotName, s -> s.add(fluid, amount, component));
	}

	// --- Outputs (indexed for recipe lookup, not transferred) ---

	IRecipeDataBuilder addOutput(String slotName, Consumer<IRecipeDataSlotBuilder> config);

	default IRecipeDataBuilder addOutput(String slotName, ItemStack itemStack) {
		return addOutput(slotName, s -> s.add(itemStack));
	}

	default IRecipeDataBuilder addOutput(String slotName, ItemLike itemLike) {
		return addOutput(slotName, s -> s.add(itemLike));
	}

	default IRecipeDataBuilder addOutput(String slotName, List<ItemStack> itemStacks) {
		return addOutput(slotName, s -> s.addItemStacks(itemStacks));
	}

	default IRecipeDataBuilder addOutput(String slotName, Fluid fluid, long amount) {
		return addOutput(slotName, s -> s.add(fluid, amount));
	}

	default IRecipeDataBuilder addOutput(String slotName, Fluid fluid, long amount, DataComponentPatch component) {
		return addOutput(slotName, s -> s.add(fluid, amount, component));
	}

	// --- Catalysts (indexed as crafting station / catalyst for uses lookup, not transferred) ---

	IRecipeDataBuilder addCatalyst(String slotName, Consumer<IRecipeDataSlotBuilder> config);

	default IRecipeDataBuilder addCatalyst(String slotName, ItemStack itemStack) {
		return addCatalyst(slotName, s -> s.add(itemStack));
	}

	default IRecipeDataBuilder addCatalyst(String slotName, ItemLike itemLike) {
		return addCatalyst(slotName, s -> s.add(itemLike));
	}

	default IRecipeDataBuilder addCatalyst(String slotName, Ingredient ingredient) {
		return addCatalyst(slotName, s -> s.add(ingredient));
	}

	default IRecipeDataBuilder addCatalyst(String slotName, Fluid fluid, long amount) {
		return addCatalyst(slotName, s -> s.add(fluid, amount));
	}

	// --- Decorations (render-only: drawn and navigable, not indexed and not transferred) ---

	IRecipeDataBuilder addDecoration(String slotName, Consumer<IRecipeDataSlotBuilder> config);

	default IRecipeDataBuilder addDecoration(String slotName, ItemStack itemStack) {
		return addDecoration(slotName, s -> s.add(itemStack));
	}

	default IRecipeDataBuilder addDecoration(String slotName, ItemLike itemLike) {
		return addDecoration(slotName, s -> s.add(itemLike));
	}

	default IRecipeDataBuilder addDecoration(String slotName, Fluid fluid, long amount) {
		return addDecoration(slotName, s -> s.add(fluid, amount));
	}

	// --- Index-only ingredients (indexed for R/U lookups without creating a RecipeSlot or hitbox) ---

	IRecipeDataBuilder indexInput(Consumer<IIngredientAcceptor<?>> config);

	default IRecipeDataBuilder indexInput(ItemStack itemStack) {
		return indexInput(s -> s.add(itemStack));
	}

	default IRecipeDataBuilder indexInput(ItemLike itemLike) {
		return indexInput(s -> s.add(itemLike));
	}

	default IRecipeDataBuilder indexInput(Ingredient ingredient) {
		return indexInput(s -> s.add(ingredient));
	}

	default IRecipeDataBuilder indexInput(List<ItemStack> itemStacks) {
		return indexInput(s -> s.addItemStacks(itemStacks));
	}

	default IRecipeDataBuilder indexInput(Fluid fluid, long amount) {
		return indexInput(s -> s.add(fluid, amount));
	}

	IRecipeDataBuilder indexOutput(Consumer<IIngredientAcceptor<?>> config);

	default IRecipeDataBuilder indexOutput(ItemStack itemStack) {
		return indexOutput(s -> s.add(itemStack));
	}

	default IRecipeDataBuilder indexOutput(ItemLike itemLike) {
		return indexOutput(s -> s.add(itemLike));
	}

	default IRecipeDataBuilder indexOutput(List<ItemStack> itemStacks) {
		return indexOutput(s -> s.addItemStacks(itemStacks));
	}

	default IRecipeDataBuilder indexOutput(Fluid fluid, long amount) {
		return indexOutput(s -> s.add(fluid, amount));
	}

	IRecipeDataBuilder indexCatalyst(Consumer<IIngredientAcceptor<?>> config);

	default IRecipeDataBuilder indexCatalyst(ItemStack itemStack) {
		return indexCatalyst(s -> s.add(itemStack));
	}

	default IRecipeDataBuilder indexCatalyst(ItemLike itemLike) {
		return indexCatalyst(s -> s.add(itemLike));
	}

	default IRecipeDataBuilder indexCatalyst(List<ItemStack> itemStacks) {
		return indexCatalyst(s -> s.addItemStacks(itemStacks));
	}

	default IRecipeDataBuilder indexCatalyst(Fluid fluid, long amount) {
		return indexCatalyst(s -> s.add(fluid, amount));
	}
}
