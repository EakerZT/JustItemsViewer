package eakerzt.jiv.hud.client;

import com.mojang.blaze3d.platform.InputConstants;
import eakerzt.jiv.api.constants.ModIds;
import eakerzt.jiv.common.Internal;
import eakerzt.jiv.common.platform.Services;
import eakerzt.jiv.neoforge.events.PermanentEventSubscriptions;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Registers client-side NeoForge events and key mappings for the JIV HUD subsystem.
 */
public final class HudClientBootstrap {
	private static final KeyMapping.Category HUD_CATEGORY = new KeyMapping.Category(
		Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "hud")
	);

	private static final HudOverlayRenderer RENDERER = new HudOverlayRenderer();

	private static @Nullable KeyMapping toggleHudKey;
	private static @Nullable KeyMapping toggleFluidsKey;
	private static @Nullable KeyMapping pinHudKey;
	private static @Nullable KeyMapping copyInfoKey;

	private HudClientBootstrap() {
	}

	public static void register(PermanentEventSubscriptions subscriptions) {
		subscriptions.register(RegisterKeyMappingsEvent.class, HudClientBootstrap::onRegisterKeys);
		subscriptions.register(ClientTickEvent.Post.class, e -> HudClientController.getInstance().onClientTick());
		subscriptions.register(InputEvent.Key.class, HudClientBootstrap::handleKeyInputs);
		subscriptions.register(CustomizeGuiOverlayEvent.BossEventProgress.class, e ->
			RENDERER.recordBossBarBottom(e.getY() + e.getIncrement())
		);
		subscriptions.register(RenderGuiEvent.Post.class, e -> RENDERER.render(e.getGuiGraphics()));
		subscriptions.register(ScreenEvent.Render.Post.class, e -> RENDERER.renderPinnedInScreen(e.getGuiGraphics()));
		subscriptions.register(ItemTooltipEvent.class, HudClientBootstrap::onItemTooltip);
		subscriptions.register(ClientPlayerNetworkEvent.LoggingOut.class, e -> {
			HudClientController.getInstance().clear();
			RENDERER.clear();
		});
	}

	private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
		event.registerCategory(HUD_CATEGORY);
		toggleHudKey = registerKey(event, "key.jiv.hud.toggle", InputConstants.KEY_NUMPAD1);
		toggleFluidsKey = registerKey(event, "key.jiv.hud.toggle_fluids", InputConstants.KEY_NUMPAD2);
		pinHudKey = registerKey(event, "key.jiv.hud.pin", InputConstants.KEY_NUMPAD5);
		copyInfoKey = registerKey(event, "key.jiv.hud.copy_info", InputConstants.KEY_NUMPAD6);
	}

	private static KeyMapping registerKey(RegisterKeyMappingsEvent event, String name, int defaultKey) {
		KeyMapping mapping = new KeyMapping(
			name,
			KeyConflictContext.IN_GAME,
			KeyModifier.NONE,
			InputConstants.Type.KEYSYM.getOrCreate(defaultKey),
			HUD_CATEGORY
		);
		event.register(mapping);
		return mapping;
	}

	private static void handleKeyInputs(InputEvent.Key event) {
		HudClientController controller = HudClientController.getInstance();
		while (toggleHudKey != null && toggleHudKey.consumeClick()) {
			controller.toggleEnabled();
		}
		while (toggleFluidsKey != null && toggleFluidsKey.consumeClick()) {
			controller.toggleFluids();
		}
		while (pinHudKey != null && pinHudKey.consumeClick()) {
			controller.togglePin();
		}
		while (copyInfoKey != null && copyInfoKey.consumeClick()) {
			controller.copyTargetInfo();
		}

		// Reuse JIV's own registered Show Recipe / Show Uses keyboard keybindings directly in-world
		Minecraft mc = Minecraft.getInstance();
		if (event.getAction() != InputConstants.PRESS || mc.screen != null || mc.level == null) {
			return;
		}
		int keyCode = event.getKey();
		for (KeyMapping mapping : Internal.getKeyMappings().getConfigKeyMappings()) {
			if (mapping.isUnbound()) {
				continue;
			}
			InputConstants.Key bound = mapping.getKey();
			if (bound.getType() != InputConstants.Type.KEYSYM || bound.getValue() != keyCode) {
				continue;
			}
			KeyModifier modifier = mapping.getKeyModifier();
			if (modifier != KeyModifier.NONE && !modifier.isActive(KeyConflictContext.IN_GAME)) {
				continue;
			}
			String name = mapping.getName();
			if ("key.jiv.showRecipe".equals(name) || "key.jiv.showRecipe2".equals(name)) {
				controller.lookupRecipes(false);
				return;
			}
			if ("key.jiv.showUses".equals(name) || "key.jiv.showUses2".equals(name)) {
				controller.lookupRecipes(true);
				return;
			}
		}
	}

	private static void onItemTooltip(ItemTooltipEvent event) {
		if (!HudClientConfig.isShowItemModNameTooltip()) {
			return;
		}
		ItemStack stack = event.getItemStack();
		if (stack.isEmpty()) {
			return;
		}
		Identifier key = BuiltInRegistries.ITEM.getKey(stack.getItem());
		String modName = Services.PLATFORM.getModHelper().getModNameForModId(key.getNamespace());
		List<Component> tooltip = event.getToolTip();
		if (!tooltip.isEmpty() && tooltip.getLast().getString().equals(modName)) {
			return;
		}
		tooltip.add(Component.literal(modName).withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
	}
}
