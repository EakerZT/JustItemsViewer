package eakerzt.jiv.api.hud;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Fluent builder used by HUD providers to construct declarative {@link HudElement} trees.
 */
public interface IHudBuilder {
	IHudBuilder add(HudElement element);

	default IHudBuilder text(Component text) {
		return add(new HudElement.Text(text));
	}

	default IHudBuilder text(Component text, int color) {
		return add(new HudElement.Text(text, color));
	}

	default IHudBuilder item(ItemStack stack) {
		return add(new HudElement.Item(stack, true));
	}

	default IHudBuilder item(ItemStack stack, boolean showCount) {
		return add(new HudElement.Item(stack, showCount, 16));
	}

	default IHudBuilder smallItem(ItemStack stack) {
		return add(new HudElement.Item(stack, false, 10));
	}

	default IHudBuilder itemGrid(List<ItemStack> items) {
		return itemGrid(items, 9, 3, 0);
	}

	default IHudBuilder itemGrid(List<ItemStack> items, int maxColumns, int maxRows, int extraCount) {
		return add(new HudElement.ItemGrid(items, maxColumns, maxRows, extraCount));
	}

	default IHudBuilder progressBar(float progress, @Nullable Component label) {
		return add(new HudElement.ProgressBar(progress, label, 0, 0, HudElement.BarKind.PROGRESS));
	}

	default IHudBuilder progressBar(float progress, @Nullable Component label, int fillColor) {
		return add(new HudElement.ProgressBar(progress, label, fillColor, 0, HudElement.BarKind.GENERIC));
	}

	default IHudBuilder progressBar(float progress, @Nullable Component label, int fillColor, int backgroundColor, HudElement.BarKind kind) {
		return add(new HudElement.ProgressBar(progress, label, fillColor, backgroundColor, kind));
	}

	default IHudBuilder energyBar(long stored, long capacity, @Nullable Component label) {
		float ratio = capacity > 0 ? Math.clamp((float) ((double) stored / capacity), 0F, 1F) : 0F;
		return add(new HudElement.ProgressBar(ratio, label, 0, 0, HudElement.BarKind.ENERGY));
	}

	default IHudBuilder fluid(FluidStack fluid) {
		return add(new HudElement.Fluid(fluid));
	}

	default IHudBuilder fluid(FluidStack fluid, int size) {
		return add(new HudElement.Fluid(fluid, size));
	}

	default IHudBuilder smallFluid(FluidStack fluid) {
		return add(new HudElement.Fluid(fluid, 10));
	}

	default IHudBuilder fluidBar(FluidStack fluid, long amount, long capacity) {
		return add(new HudElement.FluidBar(fluid, amount, capacity, null));
	}

	default IHudBuilder fluidBar(FluidStack fluid, long amount, long capacity, @Nullable Component label) {
		return add(new HudElement.FluidBar(fluid, amount, capacity, label));
	}

	default IHudBuilder progressArrow(float progress) {
		return add(new HudElement.ProgressArrow(progress, null));
	}

	default IHudBuilder progressArrow(float progress, @Nullable Component label) {
		return add(new HudElement.ProgressArrow(progress, label));
	}

	IHudBuilder row(int spacing, Consumer<IHudBuilder> builder);

	default IHudBuilder row(Consumer<IHudBuilder> builder) {
		return row(3, builder);
	}

	IHudBuilder column(int spacing, Consumer<IHudBuilder> builder);

	default IHudBuilder column(Consumer<IHudBuilder> builder) {
		return column(2, builder);
	}

	default IHudBuilder spacer(int width, int height) {
		return add(new HudElement.Spacer(width, height));
	}

	default IHudBuilder divider() {
		return add(new HudElement.Divider());
	}

	default IHudBuilder health(float health, float maxHealth, float absorption) {
		return add(new HudElement.Health(health, maxHealth, absorption));
	}

	default IHudBuilder armor(int armor) {
		return add(new HudElement.Armor(armor));
	}

	/**
	 * Renders a standard processing output line: item icon (without corner count) + name × count.
	 */
	default IHudBuilder productLine(ItemStack product) {
		return productLine(product, product.getCount());
	}

	/**
	 * Renders a standard processing output line with an explicit count (useful for parallel/batched recipes).
	 */
	default IHudBuilder productLine(ItemStack product, int count) {
		if (product.isEmpty() || count <= 0) {
			return this;
		}
		ItemStack icon = product.copy();
		return row(3, r -> {
			r.smallItem(icon);
			r.text(Component.translatable("jiv.hud.product.line", icon.getHoverName(), count));
		});
	}
}
