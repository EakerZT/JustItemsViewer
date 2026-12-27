package eakerzt.jiv.hud.client;

import eakerzt.jiv.hud.HudHarvestRegistry;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Resolves a representative tool icon (checking custom modded harvest tools first,
 * then vanilla tool tags and minimum mining tier) for display in the HUD's top-right harvestability badge.
 */
public final class HudHarvestResolver {
	private HudHarvestResolver() {
	}

	public static ItemStack resolveToolIcon(BlockState state) {
		ItemStack custom = HudHarvestRegistry.getInstance().resolveCustomTool(state);
		if (!custom.isEmpty()) {
			return custom;
		}
		int tier = resolveMinTier(state);
		if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
			return switch (tier) {
				case 3 -> new ItemStack(Items.DIAMOND_PICKAXE);
				case 2 -> new ItemStack(Items.IRON_PICKAXE);
				case 1 -> new ItemStack(Items.STONE_PICKAXE);
				default -> new ItemStack(Items.WOODEN_PICKAXE);
			};
		}
		if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
			return switch (tier) {
				case 3 -> new ItemStack(Items.DIAMOND_AXE);
				case 2 -> new ItemStack(Items.IRON_AXE);
				case 1 -> new ItemStack(Items.STONE_AXE);
				default -> new ItemStack(Items.WOODEN_AXE);
			};
		}
		if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
			return switch (tier) {
				case 3 -> new ItemStack(Items.DIAMOND_SHOVEL);
				case 2 -> new ItemStack(Items.IRON_SHOVEL);
				case 1 -> new ItemStack(Items.STONE_SHOVEL);
				default -> new ItemStack(Items.WOODEN_SHOVEL);
			};
		}
		if (state.is(BlockTags.MINEABLE_WITH_HOE)) {
			return switch (tier) {
				case 3 -> new ItemStack(Items.DIAMOND_HOE);
				case 2 -> new ItemStack(Items.IRON_HOE);
				case 1 -> new ItemStack(Items.STONE_HOE);
				default -> new ItemStack(Items.WOODEN_HOE);
			};
		}
		if (state.is(BlockTags.WOOL) || state.is(BlockTags.LEAVES)) {
			return new ItemStack(Items.SHEARS);
		}
		return ItemStack.EMPTY;
	}

	private static int resolveMinTier(BlockState state) {
		if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) {
			return 3;
		}
		if (state.is(BlockTags.NEEDS_IRON_TOOL)) {
			return 2;
		}
		if (state.is(BlockTags.NEEDS_STONE_TOOL)) {
			return 1;
		}
		return 0;
	}
}
