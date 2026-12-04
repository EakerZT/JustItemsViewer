package eakerzt.jiv.config.gui;

import com.mojang.blaze3d.platform.InputConstants;
import eakerzt.jiv.config.api.value.editor.ConfigValueRestartRequirement;
import eakerzt.jiv.config.gui.api.ConfigInfo;
import eakerzt.jiv.config.gui.model.PendingConfigChange;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import xyz.eaker.etuilib.core.Align;
import xyz.eaker.etuilib.core.UIElement;
import xyz.eaker.etuilib.layout.Column;
import xyz.eaker.etuilib.layout.ScrollView;
import xyz.eaker.etuilib.neoforge.GuiGraphicsCanvas;
import xyz.eaker.etuilib.widget.Button;
import xyz.eaker.etuilib.widget.Label;
import xyz.eaker.etuilib.widget.UI;
import xyz.eaker.etuilib.widget.WindowFrame;

import java.util.ArrayList;
import java.util.List;

/**
 * Confirmation screen shown when closing the config screen with unapplied changes.
 * Powered by ET-UILib ({@link WindowFrame}, {@link ScrollView}, {@link Label}, {@link Button}).
 */
final class PendingChangesScreen extends EakerConfigScreen {
	private static final int BUTTON_WIDTH = 100;
	private static final int BUTTON_HEIGHT = 20;
	private static final int BUTTON_GAP = 6;
	private static final int CONTENT_MAX_WIDTH = 360;
	private static final int CONTENT_MIN_WIDTH = 216;
	private static final int ROW_PADDING = 5;
	private static final int SCROLL_STEP = 20;

	private final BooleanConsumer callback;
	private final Runnable backAction;
	private final ConfigValueRestartRequirement restartRequirement;
	private final List<PendingConfigChange> pendingChanges;

	public PendingChangesScreen(
		BooleanConsumer callback,
		Runnable backAction,
		ConfigValueRestartRequirement restartRequirement,
		List<PendingConfigChange> pendingChanges
	) {
		super(Component.translatable("jiv_config.config.screen.pendingChanges.title"));
		this.callback = callback;
		this.backAction = backAction;
		this.restartRequirement = restartRequirement;
		this.pendingChanges = List.copyOf(pendingChanges);
	}

	@Override
	protected void init() {
		super.init();
		mountUiRoot(buildWindowFrame());
	}

	private WindowFrame buildWindowFrame() {
		int contentWidth = Math.min(CONTENT_MAX_WIDTH, Math.max(CONTENT_MIN_WIDTH, this.width - 64));
		int maxListHeight = Math.max(48, Math.min(180, this.height - 150));

		Label messageLabel = UI.richLabel(getPendingChangesMessage(restartRequirement))
			.wrap(true)
			.lineGap(2)
			.color(ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.PENDING_CHANGES_MESSAGE_TEXT));
		messageLabel.width(contentWidth);

		Column rowsCol = UI.column(c -> c.gap(2).width(contentWidth - 4));
		int rowTextW = Math.max(40, contentWidth - 4 - ROW_PADDING * 2);
		for (int i = 0; i < pendingChanges.size(); i++) {
			PendingConfigChange change = pendingChanges.get(i);
			int rowIndex = i;

			Label nameLabel = UI.richLabel(change.name())
				.wrap(true)
				.color(ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.PENDING_CHANGES_ROW_TEXT));
			nameLabel.width(rowTextW);

			Label changeLabel = UI.richLabel(change.valueChange())
				.wrap(true)
				.color(ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.PENDING_CHANGES_CHANGE_TEXT));
			changeLabel.width(rowTextW);

			UIElement row = UI.column(c -> c.gap(1).padding(ROW_PADDING).width(contentWidth - 4), nameLabel, changeLabel);
			row.background((canvas, r) -> {
				boolean hovered = uiRoot != null && uiRoot.hoveredElement() == row;
				int bg = hovered
					? ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.PENDING_CHANGES_ROW_HOVER)
					: (rowIndex % 2 == 0
					? ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.PENDING_CHANGES_ROW_BACKGROUND)
					: ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.PENDING_CHANGES_ROW_ALTERNATE_BACKGROUND));
				canvas.fillRect(r.x(), r.y(), r.width(), r.height(), bg);
			});
			row.richTooltip(() -> buildChangeTooltip(change));
			rowsCol.addChild(row);
		}

		ScrollView scrollView = UI.scrollView(sv -> sv.scrollStep(SCROLL_STEP).size(contentWidth, maxListHeight), rowsCol);
		scrollView.padding(2).background((canvas, r) -> {
			canvas.fillRect(r.x(), r.y(), r.width(), r.height(),
				ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.PENDING_CHANGES_PANEL_BACKGROUND));
			canvas.drawBorder(r.x(), r.y(), r.width(), r.height(),
				ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.PENDING_CHANGES_PANEL_BORDER));
		});

		Button applyBtn = UI.richButton(Component.translatable("jiv_config.config.screen.apply"));
		applyBtn.size(BUTTON_WIDTH, BUTTON_HEIGHT)
			.richTooltip(() -> List.of(getApplyInfo(restartRequirement)))
			.onClick(e -> callback.accept(true));

		Button discardBtn = UI.richButton(Component.translatable("jiv_config.config.screen.discard"));
		discardBtn.size(BUTTON_WIDTH, BUTTON_HEIGHT)
			.richTooltip(() -> List.of(Component.translatable("jiv_config.config.screen.discard.info")))
			.onClick(e -> callback.accept(false));

		Button backBtn = UI.richButton(CommonComponents.GUI_BACK);
		backBtn.size(BUTTON_WIDTH, BUTTON_HEIGHT)
			.richTooltip(() -> List.of(Component.translatable("jiv_config.config.screen.back.info")))
			.onClick(e -> backAction.run());

		UIElement scrollEar = UI.scrollBarEar(scrollView, maxListHeight)
			.visibleWhen(scrollView::canScroll);

		UIElement body = UI.column(
			c -> c.gap(8).alignCross(Align.CENTER).padding(10),
			messageLabel,
			scrollView,
			UI.row(r -> r.gap(BUTTON_GAP), applyBtn, discardBtn),
			backBtn
		);

		return UI.window(w -> w
			.richTitleTab(this.title)
			.rightAttachment(scrollEar, 32)
			.body(body)
		);
	}

	private static List<Component> buildChangeTooltip(PendingConfigChange change) {
		ConfigInfo info = change.tooltipInfo();
		List<Component> lines = new ArrayList<>(info.lines().size() + 1);
		lines.add(withColor(info.title(), ConfigGuiColors.GuiColor.PENDING_CHANGES_TOOLTIP_TITLE_TEXT));
		for (Component line : info.lines()) {
			lines.add(withColor(line, ConfigGuiColors.GuiColor.PENDING_CHANGES_TOOLTIP_TEXT));
		}
		return lines;
	}

	private static Component withColor(Component component, ConfigGuiColors.GuiColor color) {
		int rgb = ConfigGuiColors.getColor(color) & 0xFFFFFF;
		return component.copy().setStyle(component.getStyle().withColor(rgb));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
		guiGraphics.fill(0, 0, width, height, ConfigGuiColors.getColor(ConfigGuiColors.GuiColor.PENDING_CHANGES_BACKGROUND));
		if (uiRoot != null) {
			uiRoot.onMouseMove(mouseX, mouseY);
			uiRoot.renderBase(new GuiGraphicsCanvas(guiGraphics, this.font, uiRoot.theme()));
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_ESCAPE) {
			backAction.run();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		backAction.run();
	}

	private static Component getPendingChangesMessage(ConfigValueRestartRequirement restartRequirement) {
		return switch (restartRequirement) {
			case NONE -> Component.translatable("jiv_config.config.screen.pendingChanges.message");
			case WORLD_RESTART -> Component.translatable("jiv_config.config.screen.pendingChanges.worldRestart.message");
			case GAME_RESTART -> Component.translatable("jiv_config.config.screen.pendingChanges.gameRestart.message");
		};
	}

	private static Component getApplyInfo(ConfigValueRestartRequirement restartRequirement) {
		return switch (restartRequirement) {
			case NONE -> Component.translatable("jiv_config.config.screen.apply.info");
			case WORLD_RESTART -> Component.translatable("jiv_config.config.screen.apply.worldRestart.info");
			case GAME_RESTART -> Component.translatable("jiv_config.config.screen.apply.gameRestart.info");
		};
	}
}
