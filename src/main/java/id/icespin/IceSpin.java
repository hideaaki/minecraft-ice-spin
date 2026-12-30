package id.icespin;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public class IceSpin implements ModInitializer {
	public static final String MOD_ID = "icespin";
	public static Item BUSUR;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id("busur_penghancur"));
		BUSUR = Registry.register(BuiltInRegistries.ITEM, key, new BoatBreakerBow(new Item.Properties()
				.setId(key)
				.stacksTo(1)
				.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));

		PayloadTypeRegistry.clientboundPlay().register(SpinPayload.TYPE, SpinPayload.CODEC);
		SpinManager.register();
	}
}
