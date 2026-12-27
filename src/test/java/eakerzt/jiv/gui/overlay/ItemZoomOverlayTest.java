package eakerzt.jiv.gui.overlay;

import eakerzt.jiv.api.neoforge.NeoForgeTypes;
import eakerzt.jiv.common.ingredients.TypedIngredient;
import eakerzt.jiv.common.ingredients.itemStacks.TypedItemStack;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ItemZoomOverlayTest {
	@BeforeAll
	static void bootstrap() {
		Bootstrap.bootStrap();
	}

	@Test
	void solidFilterDistinguishesItemsAndBlocks() {
		var block = TypedItemStack.create(new ItemStack(Holder.direct(Items.STONE, DataComponentMap.EMPTY), 1));
		var item = TypedItemStack.create(new ItemStack(Holder.direct(Items.APPLE, DataComponentMap.EMPTY), 1));
		assertTrue(ItemZoomOverlay.canPreview(block, false));
		assertTrue(ItemZoomOverlay.canPreview(block, true));
		assertTrue(ItemZoomOverlay.canPreview(item, false));
		assertFalse(ItemZoomOverlay.canPreview(item, true));
	}

	@Test
	void smallFluidAmountsAreEligibleUnlessSolidOnly() {
		var stack = new FluidStack(Holder.direct(Fluids.WATER, DataComponentMap.EMPTY), 1);
		var water = TypedIngredient.createUnvalidated(NeoForgeTypes.FLUID_STACK, stack);
		assertTrue(ItemZoomOverlay.canPreview(water, false));
		assertFalse(ItemZoomOverlay.canPreview(water, true));
	}
}
