package id.icespin;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

public class IceSpin implements ModInitializer {
	public static final String MOD_ID = "icespin";
	public static Item BOTOL;
	public static EntityType<InkBottleEntity> BOTOL_ENTITY;
	public static final SoundEvent TIK = suara("tik");
	public static final SoundEvent MULAI = suara("mulai");
	public static final SoundEvent MENANG = suara("menang");
	public static final SoundEvent CIPRATAN = suara("cipratan");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static SoundEvent suara(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id(name), SoundEvent.createVariableRangeEvent(id(name)));
	}

	@Override
	public void onInitialize() {
		ResourceKey<EntityType<?>> entityKey = ResourceKey.create(Registries.ENTITY_TYPE, id("botol_tinta"));
		BOTOL_ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, entityKey,
				EntityType.Builder.<InkBottleEntity>of(InkBottleEntity::new, MobCategory.MISC)
						.sized(0.35f, 0.35f).clientTrackingRange(4).updateInterval(10).build(entityKey));

		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id("botol_tinta"));
		BOTOL = Registry.register(BuiltInRegistries.ITEM, key, new InkBottleItem(new Item.Properties()
				.setId(key)
				.stacksTo(1)
				.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));

		PayloadTypeRegistry.clientboundPlay().register(SpinPayload.TYPE, SpinPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(InkPayload.TYPE, InkPayload.CODEC);
		SpinManager.register();
	}
}
