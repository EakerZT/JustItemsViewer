package eakerzt.jiv.hud.provider;

import eakerzt.jiv.api.constants.ModIds;
import eakerzt.jiv.api.hud.HudBlockContext;
import eakerzt.jiv.api.hud.IBlockHudProvider;
import eakerzt.jiv.api.hud.IHudBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.TargetBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * Additional vanilla block and block-entity HUD providers.
 */
public final class VanillaExtraBlockProviders {
	private static final String[] NOTE_NAMES = {
		"F#", "G", "G#", "A", "A#", "B", "C", "C#", "D", "D#", "E", "F"
	};
	private static final DecimalFormat POWER_FORMAT = new DecimalFormat("0.#");

	private VanillaExtraBlockProviders() {
	}

	public static final IBlockHudProvider CAMPFIRE = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_campfire");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			if (!(context.blockEntity() instanceof CampfireBlockEntity campfire)) {
				return;
			}
			var items = campfire.getItems();
			for (int i = 0; i < items.size(); i++) {
				ItemStack stack = items.get(i);
				if (stack.isEmpty()) {
					continue;
				}
				int remainingTicks = Math.max(0, campfire.cookingTime[i] - campfire.cookingProgress[i]);
				int seconds = (int) Math.ceil(remainingTicks / 20.0);
				ItemStack display = stack.copy();
				builder.row(4, row -> {
					row.item(display, false);
					row.text(Component.translatable("jiv.hud.campfire.time", display.getHoverName(), seconds));
				});
			}
		}
	};

	public static final IBlockHudProvider JUKEBOX = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_jukebox");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			if (!(context.blockEntity() instanceof JukeboxBlockEntity jukebox)) {
				return;
			}
			ItemStack disc = jukebox.getTheItem();
			if (disc.isEmpty()) {
				return;
			}
			ItemStack copy = disc.copy();
			builder.row(4, row -> {
				row.item(copy, false);
				row.text(copy.getHoverName().copy().withStyle(ChatFormatting.AQUA));
			});
		}
	};

	public static final IBlockHudProvider LECTERN = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_lectern");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			if (!(context.blockEntity() instanceof LecternBlockEntity lectern) || !lectern.hasBook()) {
				return;
			}
			ItemStack book = lectern.getBook().copy();
			builder.row(4, row -> {
				row.item(book, false);
				row.text(book.getHoverName());
			});
			builder.text(Component.translatable("jiv.hud.lectern.page", lectern.getPage() + 1).withStyle(ChatFormatting.GRAY));
		}
	};

	public static final IBlockHudProvider CHISELED_BOOKSHELF = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_chiseled_bookshelf");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			if (!(context.blockEntity() instanceof ChiseledBookShelfBlockEntity shelf)) {
				return;
			}
			int count = shelf.count();
			builder.text(Component.translatable("jiv.hud.bookshelf.count", count, 6));
			if (context.showDetails() && count > 0) {
				List<ItemStack> books = new ArrayList<>();
				for (int i = 0; i < shelf.getContainerSize(); i++) {
					ItemStack stack = shelf.getItem(i);
					if (!stack.isEmpty()) {
						books.add(stack.copy());
					}
				}
				if (!books.isEmpty()) {
					builder.itemGrid(books, 6, 1, 0);
				}
			}
		}
	};

	public static final IBlockHudProvider SPAWNER = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_spawner");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			if (context.blockEntity() instanceof SpawnerBlockEntity spawner) {
				var entity = spawner.getSpawner().getOrCreateDisplayEntity(context.level(), context.pos());
				if (entity != null) {
					builder.text(Component.translatable("jiv.hud.spawner.mob", entity.getType().getDescription()));
				}
			} else if (context.blockEntity() instanceof TrialSpawnerBlockEntity trialSpawner) {
				var state = trialSpawner.getState();
				builder.text(Component.translatable("jiv.hud.trial_spawner.state", state.getSerializedName()));
			}
		}
	};

	public static final IBlockHudProvider COMMAND_BLOCK = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_command_block");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			if (!(context.blockEntity() instanceof CommandBlockEntity commandBlock)) {
				return;
			}
			if (!context.player().canUseGameMasterBlocks()) {
				return;
			}
			String command = commandBlock.getCommandBlock().getCommand();
			if (!command.isEmpty()) {
				String trimmed = command.length() > 48 ? command.substring(0, 45) + "..." : command;
				builder.text(Component.literal(trimmed).withStyle(ChatFormatting.GRAY));
			}
		}
	};

	public static final IBlockHudProvider NOTE_BLOCK = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_note_block");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			BlockState state = context.state();
			if (!(state.getBlock() instanceof NoteBlock)) {
				return;
			}
			int note = state.getValue(NoteBlock.NOTE);
			NoteBlockInstrument instrument = state.getValue(NoteBlock.INSTRUMENT);
			String pitchName = NOTE_NAMES[note % 12] + ((note + 6) / 12 + 3);
			builder.text(Component.translatable("jiv.hud.note_block", instrument.getSerializedName(), pitchName, note));
		}
	};

	public static final IBlockHudProvider BLOCK_STATE_EXTRAS = new IBlockHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_block_state_extras");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudBlockContext context, IHudBuilder builder) {
			BlockState state = context.state();
			Block block = state.getBlock();

			// Hopper lock
			if (block instanceof HopperBlock && !state.getValue(HopperBlock.ENABLED)) {
				builder.text(Component.translatable("jiv.hud.hopper.locked").withStyle(ChatFormatting.RED));
			}

			// TNT stability
			if (block instanceof TntBlock && state.getValue(TntBlock.UNSTABLE)) {
				builder.text(Component.translatable("jiv.hud.tnt.unstable").withStyle(ChatFormatting.RED));
			}

			// Composter level
			if (block instanceof ComposterBlock) {
				int level = state.getValue(ComposterBlock.LEVEL);
				if (level >= ComposterBlock.READY) {
					builder.text(Component.translatable("jiv.hud.composter.ready").withStyle(ChatFormatting.GREEN));
				} else {
					builder.text(Component.translatable("jiv.hud.composter.level", level, ComposterBlock.MAX_LEVEL));
				}
			}

			// Cauldron level
			if (block instanceof LayeredCauldronBlock) {
				int level = state.getValue(LayeredCauldronBlock.LEVEL);
				builder.text(Component.translatable("jiv.hud.cauldron.level", level, LayeredCauldronBlock.MAX_FILL_LEVEL));
			} else if (block == Blocks.LAVA_CAULDRON) {
				builder.text(Component.translatable("jiv.hud.cauldron.lava").withStyle(ChatFormatting.GOLD));
			}

			// Respawn anchor charges
			if (block instanceof RespawnAnchorBlock) {
				int charges = state.getValue(RespawnAnchorBlock.CHARGE);
				builder.text(Component.translatable("jiv.hud.respawn_anchor.charges", charges, RespawnAnchorBlock.MAX_CHARGES));
			}

			// Lever & Daylight Detector & Target
			if (block instanceof LeverBlock) {
				boolean powered = state.getValue(LeverBlock.POWERED);
				builder.text(Component.translatable(powered ? "jiv.hud.redstone.on" : "jiv.hud.redstone.off")
					.withStyle(powered ? ChatFormatting.GREEN : ChatFormatting.GRAY));
			} else if (block instanceof DaylightDetectorBlock) {
				int power = state.getValue(DaylightDetectorBlock.POWER);
				boolean inverted = state.getValue(DaylightDetectorBlock.INVERTED);
				builder.text(Component.translatable("jiv.hud.redstone.power", power));
				if (inverted) {
					builder.text(Component.translatable("jiv.hud.daylight_detector.inverted").withStyle(ChatFormatting.AQUA));
				}
			} else if (block instanceof TargetBlock) {
				int power = state.getValue(BlockStateProperties.POWER);
				if (power > 0) {
					builder.text(Component.translatable("jiv.hud.redstone.power", power));
				}
			}

			// Waxed copper indicator
			if (HoneycombItem.WAX_OFF_BY_BLOCK.get().containsKey(block)) {
				builder.text(Component.translatable("jiv.hud.waxed").withStyle(ChatFormatting.GOLD));
			}

			// Enchanting power
			if (block instanceof EnchantingTableBlock) {
				float totalPower = computeEnchantingPower(context.level(), context.pos());
				builder.text(Component.translatable("jiv.hud.enchanting.total", POWER_FORMAT.format(totalPower))
					.withStyle(ChatFormatting.LIGHT_PURPLE));
			} else {
				float bonus = state.getEnchantPowerBonus(context.level(), context.pos());
				if (bonus > 0F) {
					builder.text(Component.translatable("jiv.hud.enchanting.bonus", POWER_FORMAT.format(bonus))
						.withStyle(ChatFormatting.LIGHT_PURPLE));
				}
			}
		}

		private float computeEnchantingPower(Level level, BlockPos tablePos) {
			float total = 0F;
			for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
				if (EnchantingTableBlock.isValidBookShelf(level, tablePos, offset)) {
					BlockPos shelfPos = tablePos.offset(offset);
					total += level.getBlockState(shelfPos).getEnchantPowerBonus(level, shelfPos);
				}
			}
			return total;
		}
	};
}
