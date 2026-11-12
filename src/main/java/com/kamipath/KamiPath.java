package com.kamipath;

import com.kamipath.config.KamiClientConfig;
import com.kamipath.init.KamiEffects;
import com.kamipath.init.KamiItems;
import com.kamipath.network.KamiNetwork;
import com.kamipath.power.PowerRegistry;
import com.kamipath.quest.KamiQuestTypes;
import com.kamipath.wish.KamiWishTypes;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(KamiPath.MOD_ID)
public final class KamiPath {
	public static final String MOD_ID = "kamipath";
	public static final Logger LOGGER = LogUtils.getLogger();

	public KamiPath(FMLJavaModLoadingContext context) {
		IEventBus modBus = context.getModEventBus();
		KamiItems.register(modBus);
		KamiEffects.register(modBus);
		modBus.addListener(this::commonSetup);
		context.registerConfig(ModConfig.Type.CLIENT, KamiClientConfig.SPEC, "kamipath-client.toml");
	}

	private void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			KamiNetwork.register();
			KamiQuestTypes.register();
			PowerRegistry.registerDefaults();
			KamiWishTypes.registerDefaults();
		});
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
