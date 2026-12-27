package eakerzt.jiv.hud;

import eakerzt.jiv.api.hud.HudElement;
import eakerzt.jiv.api.hud.IHudBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class HudBuilder implements IHudBuilder {
	private final List<HudElement> elements = new ArrayList<>();

	@Override
	public IHudBuilder add(HudElement element) {
		elements.add(element);
		return this;
	}

	@Override
	public IHudBuilder row(int spacing, Consumer<IHudBuilder> builder) {
		HudBuilder child = new HudBuilder();
		builder.accept(child);
		if (!child.elements.isEmpty()) {
			elements.add(new HudElement.Row(child.elements, spacing));
		}
		return this;
	}

	@Override
	public IHudBuilder column(int spacing, Consumer<IHudBuilder> builder) {
		HudBuilder child = new HudBuilder();
		builder.accept(child);
		if (!child.elements.isEmpty()) {
			elements.add(new HudElement.Column(child.elements, spacing));
		}
		return this;
	}

	public List<HudElement> build() {
		return List.copyOf(elements);
	}
}
