package com.kamipath.init;

import com.kamipath.KamiPath;
import com.kamipath.item.KamiStaffItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class KamiItems {
	private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, KamiPath.MOD_ID);
	private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, KamiPath.MOD_ID);

	public static final RegistryObject<Item> KAMI_STAFF = ITEMS.register("kami_staff", KamiStaffItem::new);

	public static final RegistryObject<CreativeModeTab> TAB = TABS.register("kamipath", () -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.kamipath"))
			.icon(() -> KAMI_STAFF.get().getDefaultInstance())
			.displayItems((parameters, output) -> output.accept(KAMI_STAFF.get()))
			.build());

	private KamiItems() {
	}

	public static void register(IEventBus bus) {
		ITEMS.register(bus);
		TABS.register(bus);
	}
}
