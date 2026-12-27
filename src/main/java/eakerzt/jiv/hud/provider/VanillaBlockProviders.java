package eakerzt.jiv.hud.provider;

import eakerzt.jiv.api.constants.ModIds;
import eakerzt.jiv.api.hud.HudBlockContext;
import eakerzt.jiv.api.hud.IBlockHudProvider;
import eakerzt.jiv.api.hud.IHudBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ComparatorMode;

import java.text.DecimalFormat;
import java.util.Optional;

public final class VanillaBlockProviders {
	private static final DecimalFormat TIME_FORMAT = new DecimalFormat("0.00");

	private VanillaBlockProviders() {
	}

	public static final IBlockHudProvider FURNACE = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_furnace");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			if (!(context.blockEntity() instanceof AbstractFurnaceBlockEntity furnace)) {
				return;
			}
			ItemStack input = furnace.getItem(0);
			ItemStack recipeProduct = resolveCookingProduct(context, furnace, input);

			if (furnace.cookingTotalTime > 0 && furnace.cookingTimer > 0) {
				float progress = Math.clamp((float) furnace.cookingTimer / furnace.cookingTotalTime, 0F, 1F);
				String currentSec = TIME_FORMAT.format(furnace.cookingTimer / 20.0);
				String totalSec = TIME_FORMAT.format(furnace.cookingTotalTime / 20.0);
				builder.progressBar(
					progress,
					Component.translatable("jiv.hud.processing.time", currentSec, totalSec)
				);
				if (!recipeProduct.isEmpty()) {
					builder.productLine(recipeProduct);
				}
			}

			if (context.showDetails() && furnace.litTimeRemaining > 0) {
				int burnSeconds = (int) Math.ceil(furnace.litTimeRemaining / 20.0);
				builder.text(Component.translatable("jiv.hud.furnace.burn_time", burnSeconds).withStyle(ChatFormatting.GOLD));
			}
		}

		private static ItemStack resolveCookingProduct(
			HudBlockContext context,
			AbstractFurnaceBlockEntity furnace,
			ItemStack input
		) {
			if (input.isEmpty()) {
				return ItemStack.EMPTY;
			}
			RecipeType<? extends AbstractCookingRecipe> recipeType = getRecipeType(furnace);
			SingleRecipeInput recipeInput = new SingleRecipeInput(input);
			Optional<? extends RecipeHolder<? extends AbstractCookingRecipe>> match = context.level()
				.recipeAccess()
				.getRecipeFor(recipeType, recipeInput, context.level());
			return match.map(holder -> holder.value().assemble(recipeInput)).orElse(ItemStack.EMPTY);
		}

		private static RecipeType<? extends AbstractCookingRecipe> getRecipeType(AbstractFurnaceBlockEntity furnace) {
			if (furnace instanceof BlastFurnaceBlockEntity) {
				return RecipeType.BLASTING;
			}
			if (furnace instanceof SmokerBlockEntity) {
				return RecipeType.SMOKING;
			}
			return RecipeType.SMELTING;
		}
	};

	public static final IBlockHudProvider BREWING_STAND = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_brewing_stand");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			if (!(context.blockEntity() instanceof BrewingStandBlockEntity stand)) {
				return;
			}
			if (stand.brewTime > 0) {
				float progress = Math.clamp(1F - (stand.brewTime / 400F), 0F, 1F);
				int seconds = (int) Math.ceil(stand.brewTime / 20.0);
				builder.progressBar(progress, Component.translatable("jiv.hud.brewing.time", seconds));
			}
			if (stand.fuel > 0) {
				builder.text(Component.translatable("jiv.hud.brewing.fuel", stand.fuel).withStyle(ChatFormatting.GOLD));
			}
		}
	};

	public static final IBlockHudProvider BEEHIVE = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_beehive");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			if (!(context.blockEntity() instanceof BeehiveBlockEntity hive)) {
				return;
			}
			int bees = hive.getOccupantCount();
			builder.text(Component.translatable("jiv.hud.beehive.bees", bees, 3));
			if (context.state().hasProperty(BeehiveBlock.HONEY_LEVEL)) {
				int honey = context.state().getValue(BeehiveBlock.HONEY_LEVEL);
				builder.text(Component.translatable("jiv.hud.beehive.honey", honey, BeehiveBlock.MAX_HONEY_LEVELS));
			}
		}
	};

	public static final IBlockHudProvider CROP = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_crop");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			BlockState state = context.state();
			Block block = state.getBlock();
			if (block instanceof CropBlock crop) {
				addGrowth(builder, crop.getAge(state), crop.getMaxAge());
			} else if (block instanceof NetherWartBlock) {
				addGrowth(builder, state.getValue(NetherWartBlock.AGE), NetherWartBlock.MAX_AGE);
			} else if (block instanceof CocoaBlock) {
				addGrowth(builder, state.getValue(CocoaBlock.AGE), CocoaBlock.MAX_AGE);
			} else if (block instanceof SweetBerryBushBlock) {
				addGrowth(builder, state.getValue(SweetBerryBushBlock.AGE), SweetBerryBushBlock.MAX_AGE);
			}
		}

		private void addGrowth(IHudBuilder builder, int age, int maxAge) {
			if (maxAge <= 0) {
				return;
			}
			if (age >= maxAge) {
				builder.text(Component.translatable("jiv.hud.crop.mature").withStyle(ChatFormatting.GREEN));
			} else {
				int percent = Math.round((age * 100F) / maxAge);
				builder.text(Component.translatable("jiv.hud.crop.growth", percent));
			}
		}
	};

	public static final IBlockHudProvider REDSTONE = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_redstone");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			BlockState state = context.state();
			Block block = state.getBlock();
			if (block instanceof RedStoneWireBlock) {
				int power = state.getValue(RedStoneWireBlock.POWER);
				builder.text(Component.translatable("jiv.hud.redstone.power", power));
			} else if (block instanceof RepeaterBlock) {
				int delay = state.getValue(RepeaterBlock.DELAY);
				builder.text(Component.translatable("jiv.hud.redstone.delay", delay));
			} else if (block instanceof ComparatorBlock) {
				ComparatorMode mode = state.getValue(ComparatorBlock.MODE);
				String key = mode == ComparatorMode.SUBTRACT ? "jiv.hud.redstone.mode.subtract" : "jiv.hud.redstone.mode.compare";
				builder.text(Component.translatable("jiv.hud.redstone.mode", Component.translatable(key)));
			}
		}
	};
}
