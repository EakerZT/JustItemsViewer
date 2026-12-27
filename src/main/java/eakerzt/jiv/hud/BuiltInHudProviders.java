package eakerzt.jiv.hud;

import eakerzt.jiv.api.hud.RegisterJivHudProvidersEvent;
import eakerzt.jiv.hud.provider.UniversalEnergyProvider;
import eakerzt.jiv.hud.provider.UniversalFluidProvider;
import eakerzt.jiv.hud.provider.UniversalItemProvider;
import eakerzt.jiv.hud.provider.VanillaBlockProviders;
import eakerzt.jiv.hud.provider.VanillaCamouflageProvider;
import eakerzt.jiv.hud.provider.VanillaEntityProviders;
import eakerzt.jiv.hud.provider.VanillaExtraBlockProviders;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;

public final class BuiltInHudProviders {
	private BuiltInHudProviders() {
	}

	public static void register(RegisterJivHudProvidersEvent event) {
		// Camouflage protection (survival/adventure)
		event.registerBlockProvider(VanillaCamouflageProvider.INSTANCE);

		// Universal capability providers
		event.registerBlockProvider(UniversalEnergyProvider.BLOCK);
		event.registerEntityProvider(Entity.class, UniversalEnergyProvider.ENTITY);

		event.registerBlockProvider(UniversalFluidProvider.BLOCK);
		event.registerEntityProvider(Entity.class, UniversalFluidProvider.ENTITY);

		event.registerBlockProvider(UniversalItemProvider.BLOCK);
		event.registerEntityProvider(Entity.class, UniversalItemProvider.ENTITY);

		// Vanilla block & block entity providers
		event.registerBlockEntityProvider(AbstractFurnaceBlockEntity.class, VanillaBlockProviders.FURNACE);
		event.registerBlockEntityProvider(BrewingStandBlockEntity.class, VanillaBlockProviders.BREWING_STAND);
		event.registerBlockEntityProvider(BeehiveBlockEntity.class, VanillaBlockProviders.BEEHIVE);
		event.registerBlockEntityProvider(CampfireBlockEntity.class, VanillaExtraBlockProviders.CAMPFIRE);
		event.registerBlockEntityProvider(JukeboxBlockEntity.class, VanillaExtraBlockProviders.JUKEBOX);
		event.registerBlockEntityProvider(LecternBlockEntity.class, VanillaExtraBlockProviders.LECTERN);
		event.registerBlockEntityProvider(ChiseledBookShelfBlockEntity.class, VanillaExtraBlockProviders.CHISELED_BOOKSHELF);
		event.registerBlockEntityProvider(SpawnerBlockEntity.class, VanillaExtraBlockProviders.SPAWNER);
		event.registerBlockEntityProvider(TrialSpawnerBlockEntity.class, VanillaExtraBlockProviders.SPAWNER);
		event.registerBlockEntityProvider(CommandBlockEntity.class, VanillaExtraBlockProviders.COMMAND_BLOCK);

		event.registerBlockProvider(NoteBlock.class, VanillaExtraBlockProviders.NOTE_BLOCK);
		event.registerBlockProvider(Block.class, VanillaBlockProviders.CROP);
		event.registerBlockProvider(Block.class, VanillaBlockProviders.REDSTONE);
		event.registerBlockProvider(Block.class, VanillaExtraBlockProviders.BLOCK_STATE_EXTRAS);

		// Vanilla entity providers
		event.registerEntityProvider(LivingEntity.class, VanillaEntityProviders.LIVING);
		event.registerEntityProvider(AgeableMob.class, VanillaEntityProviders.ANIMAL_AND_AGE);
		event.registerEntityProvider(Entity.class, VanillaEntityProviders.OWNER);
		event.registerEntityProvider(AbstractHorse.class, VanillaEntityProviders.HORSE_STATS);
		event.registerEntityProvider(Villager.class, VanillaEntityProviders.VILLAGER);
		event.registerEntityProvider(ZombieVillager.class, VanillaEntityProviders.VILLAGER);
		event.registerEntityProvider(ItemFrame.class, VanillaEntityProviders.DECORATION);
		event.registerEntityProvider(ArmorStand.class, VanillaEntityProviders.DECORATION);
		event.registerEntityProvider(Painting.class, VanillaEntityProviders.DECORATION);
	}
}
