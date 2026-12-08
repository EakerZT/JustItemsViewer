package eakerzt.jiv.config.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;
import xyz.eaker.etlib.ui.core.Rect;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.ui.core.UIRoot;
import xyz.eaker.etlib.api.ui.GuiGraphicsCanvas;
import xyz.eaker.etlib.ui.widget.WindowFrame;

import java.util.List;

/**
 * Base class for Eaker / JIV config screens that exposes their occupied area to GUI integrations
 * and optionally hosts an ET-UILib {@link UIRoot} tree.
 */
public abstract class EakerConfigScreen extends ConfigScreenBase {
	private final ConfigTooltipState<ClientTooltipPositioner> tooltipState = new ConfigTooltipState<>();
	@Nullable
	protected UIRoot uiRoot;

	protected EakerConfigScreen(Component title) {
		super(title);
	}

	/**
	 * Mounts an ET-UILib UI tree onto this config screen, wiring font metrics, rich text splitting,
	 * click sounds, clipboard, and layout automatically.
	 */
	protected void mountUiRoot(UIElement rootElement) {
		if (this.uiRoot != null) {
			this.uiRoot.dispose();
		}
		UIRoot root = new UIRoot(rootElement);
		root.setClickSoundPlayer(() ->
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)));
		root.setClipboard(
			() -> Minecraft.getInstance().keyboardHandler.getClipboard(),
			s -> Minecraft.getInstance().keyboardHandler.setClipboard(s)
		);
		root.setTextMeasurer(this.font::width, this.font.lineHeight);
		root.setRichTextSupport(
			obj -> GuiGraphicsCanvas.measureWidth(this.font, obj),
			(obj, maxW) -> GuiGraphicsCanvas.splitText(this.font, obj, maxW)
		);
		root.resize(this.width, this.height);
		root.layoutIfNeeded();
		this.uiRoot = root;
	}

	/**
	 * Returns the part of the screen occupied by this GUI, or {@code null} before it has been laid out.
	 */
	@Nullable
	public Rect2i getScreenArea() {
		if (uiRoot != null && uiRoot.baseContent() instanceof WindowFrame frame) {
			Rect panel = frame.mainPanelRect();
			if (!panel.isEmpty()) {
				return new Rect2i(panel.x(), panel.y(), panel.width(), panel.height());
			}
		}
		return null;
	}

	public void setTooltipForNextRenderPass(List<FormattedCharSequence> tooltip) {
		setTooltipForNextRenderPass(tooltip, DefaultTooltipPositioner.INSTANCE, true);
	}

	public void setTooltipForNextRenderPass(List<FormattedCharSequence> tooltip, ClientTooltipPositioner positioner, boolean override) {
		tooltipState.set(tooltip, positioner, override);
	}

	public void clearTooltipForNextRenderPass() {
		tooltipState.clear();
	}

	/** Called by each loader after screen overlays, which extractRenderState after vanilla's tooltip pass. */
	public void renderDeferredTooltip(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
		ConfigTooltipState.Tooltip<ClientTooltipPositioner> tooltip = tooltipState.take();
		if (tooltip != null) {
			ConfigRenderUtil.tooltip(guiGraphics, font, tooltip.lines(), tooltip.positioner(), mouseX, mouseY);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(guiGraphics, mouseX, mouseY, partialTick);
		if (uiRoot != null) {
			uiRoot.onMouseMove(mouseX, mouseY);
			uiRoot.renderBase(new GuiGraphicsCanvas(guiGraphics, this.font, uiRoot.theme()));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
		if (uiRoot != null) {
			guiGraphics.nextStratum();
			uiRoot.renderOverlays(new GuiGraphicsCanvas(guiGraphics, this.font, uiRoot.theme()));
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (uiRoot != null) {
			uiRoot.tick();
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (uiRoot != null && uiRoot.onMouseDown(event.x(), event.y(), event.button(), event.modifiers(), doubleClick)) {
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (uiRoot != null && uiRoot.onMouseDrag(event.x(), event.y(), dragX, dragY, event.button(), event.modifiers())) {
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (uiRoot != null && uiRoot.onMouseUp(event.x(), event.y(), event.button(), event.modifiers())) {
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (uiRoot != null && uiRoot.onMouseScroll(mouseX, mouseY, scrollX, scrollY)) {
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (uiRoot != null) {
			if (uiRoot.onKeyDown(event.key(), event.scancode(), event.modifiers())) {
				return true;
			}
			if (uiRoot.focusedElement() != null && !event.isEscape()) {
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (uiRoot != null && uiRoot.onKeyUp(event.key(), event.scancode(), event.modifiers())) {
			return true;
		}
		return super.keyReleased(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (uiRoot != null && uiRoot.onCharTyped((char) event.codepoint(), 0)) {
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public void removed() {
		if (uiRoot != null) {
			uiRoot.dispose();
			uiRoot = null;
		}
		super.removed();
	}
}
