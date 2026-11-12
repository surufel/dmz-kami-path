package com.kamipath.init;

import com.kamipath.KamiPath;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class KamiEffects {
	private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, KamiPath.MOD_ID);

	/** Granted by the Divine Boon wish: multiplies TP gains while active. */
	public static final RegistryObject<MobEffect> DIVINE_BOON = EFFECTS.register("divine_boon", DivineBoonEffect::new);

	private KamiEffects() {
	}

	public static void register(IEventBus bus) {
		EFFECTS.register(bus);
	}

	private static final class DivineBoonEffect extends MobEffect {
		private DivineBoonEffect() {
			super(MobEffectCategory.BENEFICIAL, 0xFFE680);
		}
	}
}
