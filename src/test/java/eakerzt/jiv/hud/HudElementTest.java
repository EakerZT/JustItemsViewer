package eakerzt.jiv.hud;

import eakerzt.jiv.api.hud.HudElement;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class HudElementTest {
	@Test
	void numberFormattingCompactsLargeValues() {
		assertEquals("999", HudNumberFormat.formatCompact(999));
		assertEquals("12.5k", HudNumberFormat.formatCompact(12_500));
		assertEquals("1.5M", HudNumberFormat.formatCompact(1_500_000));
		assertEquals("2.5G", HudNumberFormat.formatCompact(2_500_000_000L));
		assertEquals("500 mB", HudNumberFormat.formatFluid(500));
		assertEquals("16 B", HudNumberFormat.formatFluid(16_000));
	}

	@Test
	void hudBuilderConstructsNestedRowsAndBars() {
		HudBuilder builder = new HudBuilder();
		builder.text(Component.literal("Header"))
			.energyBar(2500, 10000, Component.literal("2500 / 10000 FE"))
			.row(row -> row
				.text(Component.literal("A"))
				.progressArrow(0.5F)
				.text(Component.literal("B"))
			);

		List<HudElement> elements = builder.build();
		assertEquals(3, elements.size());
		assertInstanceOf(HudElement.Text.class, elements.get(0));
		HudElement.ProgressBar energy = assertInstanceOf(HudElement.ProgressBar.class, elements.get(1));
		assertEquals(HudElement.BarKind.ENERGY, energy.kind());
		assertEquals(0.25F, energy.progress(), 0.0001F);

		HudElement.Row row = assertInstanceOf(HudElement.Row.class, elements.get(2));
		assertEquals(3, row.children().size());
		assertInstanceOf(HudElement.ProgressArrow.class, row.children().get(1));
	}

	@Test
	void hudBuilderConstructsFluidIconElements() {
		HudBuilder builder = new HudBuilder();
		builder.fluid(FluidStack.EMPTY)
			.fluid(FluidStack.EMPTY, 12)
			.smallFluid(FluidStack.EMPTY);

		List<HudElement> elements = builder.build();
		assertEquals(3, elements.size());
		assertEquals(16, assertInstanceOf(HudElement.Fluid.class, elements.get(0)).size());
		assertEquals(12, assertInstanceOf(HudElement.Fluid.class, elements.get(1)).size());
		assertEquals(10, assertInstanceOf(HudElement.Fluid.class, elements.get(2)).size());
	}
}
