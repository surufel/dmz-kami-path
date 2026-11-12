package com.kamipath.network.s2c;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.kamipath.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Opens the choice picker for a wish follow-up (kind = revive, technique, passage or race). */
public record OpenChoiceS2C(String kind, List<String> optionIds, List<Component> labels) {
	private static final int MAX_OPTIONS = 200;

	public static void encode(OpenChoiceS2C msg, FriendlyByteBuf buf) {
		buf.writeUtf(msg.kind, 16);
		int count = Math.min(Math.min(msg.optionIds.size(), msg.labels.size()), MAX_OPTIONS);
		buf.writeVarInt(count);
		for (int i = 0; i < count; i++) {
			buf.writeUtf(msg.optionIds.get(i), 64);
			buf.writeComponent(msg.labels.get(i));
		}
	}

	public static OpenChoiceS2C decode(FriendlyByteBuf buf) {
		String kind = buf.readUtf(16);
		int count = Math.min(buf.readVarInt(), MAX_OPTIONS);
		List<String> ids = new ArrayList<>();
		List<Component> labels = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			ids.add(buf.readUtf(64));
			labels.add(buf.readComponent());
		}
		return new OpenChoiceS2C(kind, ids, labels);
	}

	public static void handle(OpenChoiceS2C msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
				() -> () -> ClientHooks.openChoicePicker(msg.kind, msg.optionIds, msg.labels)));
		ctx.get().setPacketHandled(true);
	}
}
