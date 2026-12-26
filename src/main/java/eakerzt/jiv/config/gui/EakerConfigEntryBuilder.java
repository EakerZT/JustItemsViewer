package eakerzt.jiv.config.gui;

import eakerzt.jiv.config.api.value.color.ConfigColorFormat;
import eakerzt.jiv.config.api.value.color.PackedColor;
import eakerzt.jiv.config.api.value.serializer.ConfigValueRange;
import eakerzt.jiv.config.api.value.serializer.IConfigValueSerializer;
import eakerzt.jiv.config.api.value.serializer.IDeserializeResult;
import eakerzt.jiv.config.gui.api.ConfigInfo;
import eakerzt.jiv.config.gui.api.ConfigValueLocalization;
import eakerzt.jiv.config.gui.api.IConfigRangeValueEditorSerializer;
import eakerzt.jiv.config.gui.api.IConfigScreenValue;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import xyz.eaker.etlib.ui.core.Align;
import xyz.eaker.etlib.ui.core.State;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.ui.widget.Button;
import xyz.eaker.etlib.ui.widget.Checkbox;
import xyz.eaker.etlib.ui.widget.ColorPicker;
import xyz.eaker.etlib.ui.widget.Dropdown;
import xyz.eaker.etlib.ui.widget.Label;
import xyz.eaker.etlib.ui.widget.RangeSlider;
import xyz.eaker.etlib.ui.widget.Slider;
import xyz.eaker.etlib.ui.widget.TextField;
import xyz.eaker.etlib.api.ui.ETUI;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Builds native ET-UILib editor rows ({@link Checkbox}, {@link Dropdown}, {@link Slider},
 * {@link RangeSlider}, {@link ColorPicker}, {@link TextField}) for any {@link IConfigScreenValue}.
 */
final class EakerConfigEntryBuilder {

	interface ValueSink {
		<T> T currentValue(IConfigScreenValue<T> configValue);

		<T> void onValueEdited(IConfigScreenValue<T> configValue, T newValue);

		void onHoverInfo(@Nullable ConfigInfo info);
	}

	private static final int CONTROL_WIDTH = 96;
	private static final int RESET_SIZE = 16;

	private EakerConfigEntryBuilder() {}

	@SuppressWarnings("unchecked")
	static <T> UIElement buildRow(
		IConfigScreenValue<T> configValue,
		int rowWidth,
		BooleanSupplier editableSupplier,
		ValueSink sink
	) {
		Component nameComp = ConfigValueLocalization.getName(configValue);
		Component descComp = ConfigValueLocalization.getDescription(configValue);
		ConfigInfo info = buildInfo(configValue, nameComp, descComp);

		int labelW = Math.max(60, rowWidth - CONTROL_WIDTH - RESET_SIZE - 18);
		Label nameLabel = ETUI.richLabel(nameComp)
			.wrap(true);
		nameLabel.width(labelW);

		UIElement control = createControl(configValue, editableSupplier, sink);

		Button resetBtn = ETUI.button("↺");
		resetBtn.size(RESET_SIZE, RESET_SIZE)
			.enabledWhen(() -> editableSupplier.getAsBoolean()
				&& !Objects.equals(sink.currentValue(configValue), configValue.getDefaultValue()))
			.richTooltip(() -> List.of(Component.translatable("jiv_config.config.screen.reset")))
			.onClick(e -> sink.onValueEdited(configValue, configValue.getDefaultValue()));

		UIElement row = ETUI.row(
			r -> r.alignCross(Align.CENTER).gap(4).padding(4).width(rowWidth),
			nameLabel,
			ETUI.spacer(1f),
			control,
			resetBtn
		);
		row.background((canvas, r) -> {
			boolean hovered = row.root() != null && isDescendant(row.root().hoveredElement(), row);
			if (hovered) {
				sink.onHoverInfo(info);
				canvas.fillRect(r.x(), r.y(), r.width(), r.height(), 0x28FFFFFF);
			}
			canvas.fillRect(r.x(), r.bottom() - 1, r.width(), 1, canvas.theme().slotDark());
		});
		row.richTooltip(() -> {
			List<Component> lines = new ArrayList<>(info.lines().size() + 1);
			lines.add(info.title());
			lines.addAll(info.lines());
			return lines;
		});
		return row;
	}

	@SuppressWarnings("unchecked")
	private static <T> UIElement createControl(
		IConfigScreenValue<T> configValue,
		BooleanSupplier editableSupplier,
		ValueSink sink
	) {
		T current = sink.currentValue(configValue);
		IConfigValueSerializer<T> serializer = configValue.getSerializer();

		// 1. Boolean -> Checkbox
		if (current instanceof Boolean) {
			IConfigScreenValue<Boolean> boolVal = (IConfigScreenValue<Boolean>) configValue;
			State<Boolean> state = State.of((Boolean) current);
			Checkbox cb = ETUI.checkbox(state)
				.onChange(next -> sink.onValueEdited(boolVal, next));
			cb.enabledWhen(editableSupplier);
			return cb;
		}

		// 2. PackedColor -> ColorPicker
		if (current instanceof PackedColor packed) {
			IConfigScreenValue<PackedColor> colorVal = (IConfigScreenValue<PackedColor>) configValue;
			boolean withAlpha = packed.format() == ConfigColorFormat.ARGB;
			State<Integer> state = State.of(packed.packedValue());
			ColorPicker picker = ETUI.colorPicker(state)
				.withAlpha(withAlpha)
				.onChange(nextInt -> {
					PackedColor nextColor = withAlpha
						? PackedColor.argb(nextInt)
						: PackedColor.rgb(nextInt & 0x00FFFFFF);
					sink.onValueEdited(colorVal, nextColor);
				});
			picker.size(CONTROL_WIDTH, 16).enabledWhen(editableSupplier);
			return picker;
		}

		// 3. ConfigValueRange<N> -> RangeSlider
		if (current instanceof ConfigValueRange<?> rangeVal && serializer instanceof IConfigRangeValueEditorSerializer<?> rangeSer) {
			ConfigValueRange<?> bounds = rangeSer.getBounds();
			if (bounds.min() instanceof Integer minI && bounds.max() instanceof Integer maxI
				&& rangeVal.min() instanceof Integer curLo && rangeVal.max() instanceof Integer curHi) {
				IConfigScreenValue<ConfigValueRange<Integer>> typed = (IConfigScreenValue<ConfigValueRange<Integer>>) configValue;
				State<Integer> loState = State.of(curLo);
				State<Integer> hiState = State.of(curHi);
				RangeSlider rs = ETUI.intRangeSlider(loState, hiState, minI, maxI, 1)
					.formatInt((lo, hi) -> lo + " ~ " + hi)
					.onChange((lo, hi) -> sink.onValueEdited(typed, new ConfigValueRange<>(Math.round(lo), Math.round(hi))));
				rs.size(CONTROL_WIDTH, 16).enabledWhen(editableSupplier);
				return rs;
			}
			if (bounds.min() instanceof Number minN && bounds.max() instanceof Number maxN
				&& rangeVal.min() instanceof Number curLo && rangeVal.max() instanceof Number curHi) {
				IConfigScreenValue<ConfigValueRange<Double>> typed = (IConfigScreenValue<ConfigValueRange<Double>>) configValue;
				State<Float> loState = State.of(curLo.floatValue());
				State<Float> hiState = State.of(curHi.floatValue());
				RangeSlider rs = ETUI.rangeSlider(loState, hiState, minN.floatValue(), maxN.floatValue(), 0.05f)
					.format((lo, hi) -> String.format("%.2f ~ %.2f", lo, hi))
					.onChange((lo, hi) -> sink.onValueEdited(typed, new ConfigValueRange<>((double) lo, (double) hi)));
				rs.size(CONTROL_WIDTH, 16).enabledWhen(editableSupplier);
				return rs;
			}
		}

		// 4. Fixed valid values (Enums / Selections) -> Dropdown<T>
		Optional<List<T>> validValues = serializer.getAllValidValues();
		if (validValues.isPresent() && !validValues.get().isEmpty()) {
			State<T> state = State.of(current);
			Dropdown<T> dropdown = ETUI.dropdown(state, validValues.get())
				.labelFormatter(v -> formatValue(configValue, v))
				.onSelect(v -> sink.onValueEdited(configValue, v));
			dropdown.size(CONTROL_WIDTH, 18).enabledWhen(editableSupplier);
			return dropdown;
		}

		// 5. Bounded Integer -> Int Slider
		if (current instanceof Integer curInt && serializer.getRange().isPresent()) {
			ConfigValueRange<Integer> r = (ConfigValueRange<Integer>) serializer.getRange().get();
			if ((long) r.max() - (long) r.min() <= 10_000L) {
				IConfigScreenValue<Integer> intVal = (IConfigScreenValue<Integer>) configValue;
				State<Integer> state = State.of(curInt);
				Slider slider = ETUI.intSlider(state, r.min(), r.max(), 1)
					.formatInt(String::valueOf)
					.onChange(v -> sink.onValueEdited(intVal, Math.round(v)));
				slider.size(CONTROL_WIDTH, 16).enabledWhen(editableSupplier);
				return slider;
			}
		}

		// 6. Bounded Float/Double -> Float Slider
		if ((current instanceof Float || current instanceof Double) && serializer.getRange().isPresent()) {
			ConfigValueRange<?> r = serializer.getRange().get();
			if (r.min() instanceof Number minN && r.max() instanceof Number maxN) {
				float minF = minN.floatValue();
				float maxF = maxN.floatValue();
				State<Float> state = State.of(((Number) current).floatValue());
				boolean isFloat = current instanceof Float;
				Slider slider = ETUI.slider(state, minF, maxF, (maxF - minF) / 100f)
					.format(v -> String.format("%.2f", v))
					.onChange(v -> {
						if (isFloat) {
							sink.onValueEdited((IConfigScreenValue<Float>) configValue, v);
						} else {
							sink.onValueEdited((IConfigScreenValue<Double>) configValue, (double) v);
						}
					});
				slider.size(CONTROL_WIDTH, 16).enabledWhen(editableSupplier);
				return slider;
			}
		}

		// 7. Fallback (Text / Lists / Unbounded Numbers / KeyMappings) -> Validated TextField
		State<String> textState = State.of(current != null ? serializer.serialize(current) : "");
		State<Boolean> validState = State.of(true);
		Consumer<String> commitText = text -> {
			IDeserializeResult<T> res = serializer.deserialize(text);
			Optional<T> parsed = res.getResult();
			if (parsed.isPresent() && serializer.isValid(parsed.get())) {
				validState.set(true);
				sink.onValueEdited(configValue, parsed.get());
			} else {
				validState.set(false);
			}
		};
		textState.subscribe(commitText);

		TextField field = ETUI.textField(textState)
			.maxLength(256)
			.borderColor(() -> validState.get() ? null : 0xFFFF5555)
			.onSubmit(commitText);
		field.size(CONTROL_WIDTH, 16).enabledWhen(editableSupplier);
		return field;
	}

	private static <T> Component formatValue(IConfigScreenValue<T> configValue, @Nullable T value) {
		if (value == null) return Component.empty();
		if (value instanceof Enum<?>) return ConfigValueLocalization.getValueName(configValue, value);
		return Component.literal(configValue.getSerializer().serialize(value));
	}

	private static <T> ConfigInfo buildInfo(IConfigScreenValue<T> configValue, Component title, Component description) {
		List<Component> lines = new ArrayList<>();
		if (!description.getString().isEmpty()) {
			lines.add(description);
		}
		String validDesc = configValue.getSerializer().getValidValuesDescription();
		if (validDesc != null && !validDesc.isEmpty()) {
			lines.add(Component.literal(validDesc));
		}
		T def = configValue.getDefaultValue();
		if (def != null) {
			lines.add(Component.translatable(
				"jiv_config.config.screen.defaultValue",
				formatValue(configValue, def)
			));
		}
		return new ConfigInfo(title, lines);
	}

	private static boolean isDescendant(@Nullable UIElement node, UIElement ancestor) {
		UIElement cur = node;
		while (cur != null) {
			if (cur == ancestor) return true;
			cur = cur.parent();
		}
		return false;
	}
}
