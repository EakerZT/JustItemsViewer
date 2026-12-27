package eakerzt.jiv.hud.provider;

import eakerzt.jiv.api.constants.ModIds;
import eakerzt.jiv.api.hud.HudElement;
import eakerzt.jiv.api.hud.HudEntityContext;
import eakerzt.jiv.api.hud.IEntityHudProvider;
import eakerzt.jiv.api.hud.IHudBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public final class VanillaEntityProviders {
	private static final DecimalFormat ONE_DECIMAL = new DecimalFormat("0.#");
	private static final DecimalFormat TWO_DECIMALS = new DecimalFormat("0.##");

	private VanillaEntityProviders() {
	}

	public static final IEntityHudProvider LIVING = new IEntityHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_living");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudEntityContext context, IHudBuilder builder) {
			if (!(context.entity() instanceof LivingEntity living)) {
				return;
			}
			if (living instanceof ArmorStand) {
				return;
			}
			float health = living.getHealth();
			float maxHealth = living.getMaxHealth();
			float absorption = living.getAbsorptionAmount();
			if (maxHealth > 0) {
				builder.health(health, maxHealth, absorption);
			}
			int armor = living.getArmorValue();
			if (armor > 0) {
				builder.armor(armor);
			}
			if (context.showDetails()) {
				for (MobEffectInstance effect : living.getActiveEffects()) {
					int seconds = effect.getDuration() / 20;
					Component name = effect.getEffect().value().getDisplayName();
					builder.text(
						Component.translatable("jiv.hud.entity.effect", name, seconds)
							.withStyle(ChatFormatting.AQUA)
					);
				}
			}
		}
	};

	public static final IEntityHudProvider ANIMAL_AND_AGE = new IEntityHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_animal_age");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudEntityContext context, IHudBuilder builder) {
			if (context.entity() instanceof AgeableMob ageable) {
				int age = ageable.getAge();
				if (age < 0) {
					int seconds = (int) Math.ceil(-age / 20.0);
					builder.text(Component.translatable("jiv.hud.entity.growth", formatSeconds(seconds)).withStyle(ChatFormatting.GREEN));
				} else if (age > 0 && ageable instanceof Animal) {
					int seconds = (int) Math.ceil(age / 20.0);
					builder.text(Component.translatable("jiv.hud.entity.breeding_cooldown", formatSeconds(seconds)).withStyle(ChatFormatting.YELLOW));
				}
			}
			if (context.entity() instanceof Chicken chicken && !chicken.isBaby() && chicken.eggTime > 0) {
				int seconds = (int) Math.ceil(chicken.eggTime / 20.0);
				builder.text(Component.translatable("jiv.hud.entity.next_egg", formatSeconds(seconds)).withStyle(ChatFormatting.GRAY));
			}
			if (context.entity() instanceof Sheep sheep) {
				if (sheep.isSheared()) {
					builder.text(Component.translatable("jiv.hud.entity.sheep.sheared").withStyle(ChatFormatting.GRAY));
				} else {
					Component colorName = Component.translatable("color.minecraft." + sheep.getColor().getName());
					builder.text(Component.translatable("jiv.hud.entity.sheep.wool", colorName));
				}
			}
		}
	};

	public static final IEntityHudProvider OWNER = new IEntityHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_owner");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudEntityContext context, IHudBuilder builder) {
			if (!(context.entity() instanceof OwnableEntity ownable)) {
				return;
			}
			EntityReference<LivingEntity> ownerRef = ownable.getOwnerReference();
			if (ownerRef == null) {
				return;
			}
			ServerPlayer online = context.level().getServer().getPlayerList().getPlayer(ownerRef.getUUID());
			String ownerName = online != null ? online.getGameProfile().name() : ownerRef.getUUID().toString().substring(0, 8);
			builder.text(Component.translatable("jiv.hud.entity.owner", ownerName).withStyle(ChatFormatting.GOLD));
		}
	};

	public static final IEntityHudProvider HORSE_STATS = new IEntityHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_horse_stats");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudEntityContext context, IHudBuilder builder) {
			if (!(context.entity() instanceof AbstractHorse horse)) {
				return;
			}
			double jump = horse.getAttributeValue(Attributes.JUMP_STRENGTH);
			double speed = horse.getAttributeValue(Attributes.MOVEMENT_SPEED);
			// Approximate jump height in blocks and speed in blocks/sec
			double jumpHeight = -0.1817584952 * jump * jump * jump + 3.689713992 * jump * jump + 2.128599134 * jump - 0.343930367;
			double blocksPerSecond = speed * 42.15778758471;
			builder.text(Component.translatable("jiv.hud.horse.jump", TWO_DECIMALS.format(Math.max(0, jumpHeight))));
			builder.text(Component.translatable("jiv.hud.horse.speed", TWO_DECIMALS.format(blocksPerSecond)));
		}
	};

	public static final IEntityHudProvider VILLAGER = new IEntityHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_villager");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudEntityContext context, IHudBuilder builder) {
			if (context.entity() instanceof Villager villager) {
				VillagerData data = villager.getVillagerData();
				if (!data.profession().is(VillagerProfession.NONE)) {
					Component profession = data.profession().value().name();
					Component tier = Component.translatable("merchant.level." + data.level());
					builder.text(Component.translatable("jiv.hud.villager.profession", profession, tier)
						.withStyle(ChatFormatting.AQUA));
				}
			} else if (context.entity() instanceof ZombieVillager zombie && zombie.isConverting() && zombie.villagerConversionTime > 0) {
				int seconds = (int) Math.ceil(zombie.villagerConversionTime / 20.0);
				builder.text(Component.translatable("jiv.hud.zombie_villager.converting", formatSeconds(seconds))
					.withStyle(ChatFormatting.GREEN));
			}
		}
	};

	public static final IEntityHudProvider DECORATION = new IEntityHudProvider() {
		private static final Identifier ID = Identifier.fromNamespaceAndPath(ModIds.JIV_ID, "vanilla_decoration");

		@Override
		public Identifier getId() {
			return ID;
		}

		@Override
		public void appendHud(HudEntityContext context, IHudBuilder builder) {
			if (context.entity() instanceof ItemFrame frame) {
				ItemStack stack = frame.getItem();
				if (!stack.isEmpty()) {
					ItemStack copy = stack.copy();
					builder.row(4, row -> {
						row.item(copy, true);
						row.text(copy.getHoverName());
					});
				}
			} else if (context.entity() instanceof ArmorStand stand) {
				List<ItemStack> equipped = new ArrayList<>();
				for (EquipmentSlot slot : new EquipmentSlot[]{
					EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
					EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
				}) {
					ItemStack stack = stand.getItemBySlot(slot);
					if (!stack.isEmpty()) {
						equipped.add(stack.copy());
					}
				}
				if (!equipped.isEmpty()) {
					builder.itemGrid(equipped, 6, 1, 0);
				}
			} else if (context.entity() instanceof Painting painting) {
				PaintingVariant variant = painting.getVariant().value();
				variant.title().ifPresent(title -> builder.text(title.copy().withStyle(ChatFormatting.YELLOW)));
				variant.author().ifPresent(author -> builder.text(author.copy().withStyle(ChatFormatting.GRAY)));
				builder.text(Component.translatable("jiv.hud.painting.size", variant.width(), variant.height())
					.withStyle(ChatFormatting.GRAY));
			}
		}
	};

	private static String formatSeconds(int totalSeconds) {
		if (totalSeconds >= 60) {
			int minutes = totalSeconds / 60;
			int secs = totalSeconds % 60;
			return String.format("%d:%02d", minutes, secs);
		}
		return totalSeconds + "s";
	}
}
