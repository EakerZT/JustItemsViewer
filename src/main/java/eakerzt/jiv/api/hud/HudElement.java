package eakerzt.jiv.api.hud;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Declarative UI elements rendered inside the JIV world-inspection HUD.
 * All elements are immutable and serializable over the network via {@link #STREAM_CODEC}.
 */
public sealed interface HudElement {
	int KIND_TEXT = 0;
	int KIND_ITEM = 1;
	int KIND_ITEM_GRID = 2;
	int KIND_PROGRESS_BAR = 3;
	int KIND_FLUID_BAR = 4;
	int KIND_PROGRESS_ARROW = 5;
	int KIND_ROW = 6;
	int KIND_COLUMN = 7;
	int KIND_SPACER = 8;
	int KIND_DIVIDER = 9;
	int KIND_HEALTH = 10;
	int KIND_ARMOR = 11;
	int KIND_FLUID = 12;

	enum BarKind {
		GENERIC,
		ENERGY,
		PROGRESS,
		HEALTH
	}

	record Text(Component text, int color) implements HudElement {
		public Text(Component text) {
			this(text, 0);
		}
	}

	record Item(ItemStack stack, boolean showCount, int size) implements HudElement {
		public Item(ItemStack stack) {
			this(stack, true, 16);
		}

		public Item(ItemStack stack, boolean showCount) {
			this(stack, showCount, 16);
		}
	}

	record ItemGrid(List<ItemStack> items, int maxColumns, int maxRows, int extraCount) implements HudElement {
		public ItemGrid {
			items = List.copyOf(items);
		}
	}

	record ProgressBar(
		float progress,
		@Nullable Component label,
		int fillColor,
		int backgroundColor,
		BarKind kind
	) implements HudElement {
	}

	record Fluid(FluidStack fluid, int size) implements HudElement {
		public Fluid(FluidStack fluid) {
			this(fluid, 16);
		}
	}

	record FluidBar(
		FluidStack fluid,
		long amount,
		long capacity,
		@Nullable Component label
	) implements HudElement {
	}

	record ProgressArrow(
		float progress,
		@Nullable Component label
	) implements HudElement {
	}

	record Row(List<HudElement> children, int spacing) implements HudElement {
		public Row {
			children = List.copyOf(children);
		}
	}

	record Column(List<HudElement> children, int spacing) implements HudElement {
		public Column {
			children = List.copyOf(children);
		}
	}

	record Spacer(int width, int height) implements HudElement {
	}

	record Divider(int color) implements HudElement {
		public Divider() {
			this(0);
		}
	}

	record Health(float health, float maxHealth, float absorption) implements HudElement {
	}

	record Armor(int armor) implements HudElement {
	}

	StreamCodec<RegistryFriendlyByteBuf, HudElement> STREAM_CODEC = new StreamCodec<>() {
		private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> ITEM_LIST_CODEC =
			ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list());

		@Override
		public HudElement decode(RegistryFriendlyByteBuf buf) {
			int kind = buf.readVarInt();
			return switch (kind) {
				case KIND_TEXT -> new Text(
					ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf),
					buf.readInt()
				);
				case KIND_ITEM -> new Item(
					ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
					buf.readBoolean(),
					buf.readVarInt()
				);
				case KIND_ITEM_GRID -> new ItemGrid(
					ITEM_LIST_CODEC.decode(buf),
					buf.readVarInt(),
					buf.readVarInt(),
					buf.readVarInt()
				);
				case KIND_PROGRESS_BAR -> {
					float progress = buf.readFloat();
					Component label = buf.readBoolean() ? ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf) : null;
					int fillColor = buf.readInt();
					int backgroundColor = buf.readInt();
					BarKind barKind = BarKind.values()[Math.clamp(buf.readVarInt(), 0, BarKind.values().length - 1)];
					yield new ProgressBar(progress, label, fillColor, backgroundColor, barKind);
				}
				case KIND_FLUID_BAR -> {
					FluidStack fluid = FluidStack.OPTIONAL_STREAM_CODEC.decode(buf);
					long amount = buf.readVarLong();
					long capacity = buf.readVarLong();
					Component label = buf.readBoolean() ? ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf) : null;
					yield new FluidBar(fluid, amount, capacity, label);
				}
				case KIND_PROGRESS_ARROW -> {
					float progress = buf.readFloat();
					Component label = buf.readBoolean() ? ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf) : null;
					yield new ProgressArrow(progress, label);
				}
				case KIND_ROW -> {
					int size = buf.readVarInt();
					List<HudElement> children = new ArrayList<>(size);
					for (int i = 0; i < size; i++) {
						children.add(decode(buf));
					}
					int spacing = buf.readVarInt();
					yield new Row(children, spacing);
				}
				case KIND_COLUMN -> {
					int size = buf.readVarInt();
					List<HudElement> children = new ArrayList<>(size);
					for (int i = 0; i < size; i++) {
						children.add(decode(buf));
					}
					int spacing = buf.readVarInt();
					yield new Column(children, spacing);
				}
				case KIND_SPACER -> new Spacer(buf.readVarInt(), buf.readVarInt());
				case KIND_DIVIDER -> new Divider(buf.readInt());
				case KIND_HEALTH -> new Health(buf.readFloat(), buf.readFloat(), buf.readFloat());
				case KIND_ARMOR -> new Armor(buf.readVarInt());
				case KIND_FLUID -> new Fluid(
					FluidStack.OPTIONAL_STREAM_CODEC.decode(buf),
					buf.readVarInt()
				);
				default -> new Spacer(0, 0);
			};
		}

		@Override
		public void encode(RegistryFriendlyByteBuf buf, HudElement element) {
			switch (element) {
				case Text(Component text, int color) -> {
					buf.writeVarInt(KIND_TEXT);
					ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, text);
					buf.writeInt(color);
				}
				case Item(ItemStack stack, boolean showCount, int size) -> {
					buf.writeVarInt(KIND_ITEM);
					ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
					buf.writeBoolean(showCount);
					buf.writeVarInt(size);
				}
				case ItemGrid(List<ItemStack> items, int maxColumns, int maxRows, int extraCount) -> {
					buf.writeVarInt(KIND_ITEM_GRID);
					ITEM_LIST_CODEC.encode(buf, items);
					buf.writeVarInt(maxColumns);
					buf.writeVarInt(maxRows);
					buf.writeVarInt(extraCount);
				}
				case ProgressBar(float progress, Component label, int fillColor, int backgroundColor, BarKind kind) -> {
					buf.writeVarInt(KIND_PROGRESS_BAR);
					buf.writeFloat(progress);
					buf.writeBoolean(label != null);
					if (label != null) {
						ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, label);
					}
					buf.writeInt(fillColor);
					buf.writeInt(backgroundColor);
					buf.writeVarInt(kind.ordinal());
				}
				case FluidBar(FluidStack fluid, long amount, long capacity, Component label) -> {
					buf.writeVarInt(KIND_FLUID_BAR);
					FluidStack.OPTIONAL_STREAM_CODEC.encode(buf, fluid);
					buf.writeVarLong(amount);
					buf.writeVarLong(capacity);
					buf.writeBoolean(label != null);
					if (label != null) {
						ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, label);
					}
				}
				case ProgressArrow(float progress, Component label) -> {
					buf.writeVarInt(KIND_PROGRESS_ARROW);
					buf.writeFloat(progress);
					buf.writeBoolean(label != null);
					if (label != null) {
						ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, label);
					}
				}
				case Row(List<HudElement> children, int spacing) -> {
					buf.writeVarInt(KIND_ROW);
					buf.writeVarInt(children.size());
					for (HudElement child : children) {
						encode(buf, child);
					}
					buf.writeVarInt(spacing);
				}
				case Column(List<HudElement> children, int spacing) -> {
					buf.writeVarInt(KIND_COLUMN);
					buf.writeVarInt(children.size());
					for (HudElement child : children) {
						encode(buf, child);
					}
					buf.writeVarInt(spacing);
				}
				case Spacer(int width, int height) -> {
					buf.writeVarInt(KIND_SPACER);
					buf.writeVarInt(width);
					buf.writeVarInt(height);
				}
				case Divider(int color) -> {
					buf.writeVarInt(KIND_DIVIDER);
					buf.writeInt(color);
				}
				case Health(float health, float maxHealth, float absorption) -> {
					buf.writeVarInt(KIND_HEALTH);
					buf.writeFloat(health);
					buf.writeFloat(maxHealth);
					buf.writeFloat(absorption);
				}
				case Armor(int armor) -> {
					buf.writeVarInt(KIND_ARMOR);
					buf.writeVarInt(armor);
				}
				case Fluid(FluidStack fluid, int size) -> {
					buf.writeVarInt(KIND_FLUID);
					FluidStack.OPTIONAL_STREAM_CODEC.encode(buf, fluid);
					buf.writeVarInt(size);
				}
			}
		}
	};
}
