package com.kamipath.client;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.kamipath.network.KamiNetwork;
import com.kamipath.network.c2s.SuccessionC2S;
import com.kamipath.network.c2s.UsePowerC2S;
import com.kamipath.power.ClaimSeatPower;
import com.kamipath.power.CreateClothingPower;
import com.kamipath.power.CreateWeightsPower;
import com.kamipath.power.KamiPower;
import com.kamipath.power.KiLocatePower;
import com.kamipath.power.PowerRegistry;
import com.kamipath.rank.CooldownRules;
import com.kamipath.rank.RankRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * The Kami tab: rank, powers with their cooldowns, and succession. The player under the crosshair when the
 * menu opens is the target for powers that take one; with no one targeted, powers apply to the Kami.
 */
@OnlyIn(Dist.CLIENT)
public final class KamiMenuScreen extends Screen {
	private static final List<String> WEIGHT_TYPES = List.of("piccolo_cape", "turtle_shell", "workout_weights");
	private static final int ROW_HEIGHT = 22;
	private static final int WIDTH = 260;

	private static int weightTypeIndex;
	private static int clothingIndex;
	private static String weightText = "100";

	private final UUID targetId;
	private final String targetName;
	private final Map<Button, KamiPower> powerButtons = new LinkedHashMap<>();
	private EditBox weightBox;

	public KamiMenuScreen() {
		super(Component.translatable("gui.kamipath.menu.title"));
		Minecraft mc = Minecraft.getInstance();
		if (mc.crosshairPickEntity instanceof Player player && player != mc.player) {
			targetId = player.getUUID();
			targetName = player.getGameProfile().getName();
		} else {
			targetId = null;
			targetName = null;
		}
	}

	@Override
	protected void init() {
		powerButtons.clear();
		int left = (width - WIDTH) / 2;
		int y = 52;

		for (KamiPower power : PowerRegistry.all()) {
			if (power.id().equals(ClaimSeatPower.ID)) continue;
			int buttonWidth = WIDTH;
			if (power.id().equals(CreateWeightsPower.ID)) {
				buttonWidth = WIDTH - 130;
				addRenderableWidget(Button.builder(weightTypeLabel(), b -> {
					weightTypeIndex = (weightTypeIndex + 1) % WEIGHT_TYPES.size();
					b.setMessage(weightTypeLabel());
				}).bounds(left + buttonWidth + 4, y, 76, 20).build());
				weightBox = new EditBox(font, left + buttonWidth + 84, y, 46, 20, Component.translatable("gui.kamipath.menu.weight"));
				weightBox.setMaxLength(7);
				weightBox.setFilter(text -> text.isEmpty() || text.chars().allMatch(c -> c >= '0' && c <= '9'));
				weightBox.setValue(weightText);
				weightBox.setResponder(text -> weightText = text);
				addRenderableWidget(weightBox);
			} else if (power.id().equals(CreateClothingPower.ID)) {
				buttonWidth = WIDTH - 130;
				addRenderableWidget(Button.builder(clothingLabel(), b -> {
					int count = Math.max(1, ClientKamiWorld.clothingSets().size());
					clothingIndex = (clothingIndex + 1) % count;
					b.setMessage(clothingLabel());
				}).bounds(left + buttonWidth + 4, y, 126, 20).build());
			}
			Button button = Button.builder(Component.empty(), b -> use(power)).bounds(left, y, buttonWidth, 20).build();
			powerButtons.put(addRenderableWidget(button), power);
			y += ROW_HEIGHT;
		}
		refreshPowerButtons();

		y += 6;
		if (ClientKamiState.isKami()) {
			Button offer = Button.builder(targetName == null
							? Component.translatable("gui.kamipath.menu.succession.no_target")
							: Component.translatable("gui.kamipath.menu.succession.offer", targetName),
					b -> {
						KamiNetwork.sendToServer(new SuccessionC2S(Optional.of(targetId), false));
						onClose();
					}).bounds(left, y, WIDTH, 20).build();
			offer.active = targetId != null;
			addRenderableWidget(offer);
			y += ROW_HEIGHT;
		} else if (ClientKamiState.rank() == RankRules.CANDIDATE) {
			if (ClientSuccession.hasOffer(System.currentTimeMillis(), ClientKamiWorld.successionSeconds())) {
				addRenderableWidget(Button.builder(Component.translatable("gui.kamipath.menu.succession.accept", ClientSuccession.offeredBy()),
						b -> answerOffer(true)).bounds(left, y, WIDTH - 84, 20).build());
				addRenderableWidget(Button.builder(Component.translatable("gui.kamipath.menu.succession.decline"),
						b -> answerOffer(false)).bounds(left + WIDTH - 80, y, 80, 20).build());
				y += ROW_HEIGHT;
			}
			addRenderableWidget(Button.builder(Component.translatable("gui.kamipath.menu.claim_seat"), b -> {
				KamiNetwork.sendToServer(new UsePowerC2S(ClaimSeatPower.ID, Optional.empty(), "", 0));
				onClose();
			}).bounds(left, y, WIDTH, 20).build());
			y += ROW_HEIGHT;
		}
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 50, y + 4, 100, 20).build());
	}

	private void answerOffer(boolean accept) {
		KamiNetwork.sendToServer(new SuccessionC2S(Optional.empty(), accept));
		ClientSuccession.clear();
		onClose();
	}

	private static Component weightTypeLabel() {
		return Component.translatable("gui.kamipath.weight." + WEIGHT_TYPES.get(weightTypeIndex % WEIGHT_TYPES.size()));
	}

	private static Component clothingLabel() {
		List<String> sets = ClientKamiWorld.clothingSets();
		if (sets.isEmpty()) return Component.translatable("gui.kamipath.menu.no_sets");
		String set = sets.get(clothingIndex % sets.size());
		return Component.literal(set.replace("_armor", "").replace('_', ' '));
	}

	private void use(KamiPower power) {
		String arg = "";
		int value = 0;
		if (power.id().equals(CreateWeightsPower.ID)) {
			arg = WEIGHT_TYPES.get(weightTypeIndex % WEIGHT_TYPES.size());
			try {
				value = Integer.parseInt(weightText);
			} catch (NumberFormatException e) {
				value = 1;
			}
		} else if (power.id().equals(CreateClothingPower.ID)) {
			List<String> sets = ClientKamiWorld.clothingSets();
			if (sets.isEmpty()) return;
			arg = sets.get(clothingIndex % sets.size());
		}
		KamiNetwork.sendToServer(new UsePowerC2S(power.id(), Optional.ofNullable(targetId), arg, value));
		onClose();
	}

	private void refreshPowerButtons() {
		long now = System.currentTimeMillis();
		for (Map.Entry<Button, KamiPower> entry : powerButtons.entrySet()) {
			KamiPower power = entry.getValue();
			Button button = entry.getKey();
			Component name = Component.translatable("power.kamipath." + power.id());
			long remaining = CooldownRules.remainingSeconds(ClientKamiState.readyAt(power.id()), now);
			if (ClientKamiState.rank() < power.minRank()) {
				button.active = false;
				button.setMessage(Component.translatable("gui.kamipath.menu.locked", name,
						Component.translatable("rank.kamipath." + power.minRank())));
			} else if (power.requiresTitle() && !ClientKamiState.isKami()) {
				button.active = false;
				button.setMessage(Component.translatable("gui.kamipath.menu.locked", name, Component.translatable("rank.kamipath.5")));
			} else if (power.id().equals(KiLocatePower.ID) && ClientKiLocate.radarOn(now)) {
				button.active = true;
				button.setMessage(Component.translatable("gui.kamipath.menu.toggle_on", name));
			} else if (remaining > 0) {
				button.active = false;
				button.setMessage(Component.translatable("gui.kamipath.menu.cooldown", name, formatTime(remaining)));
			} else {
				button.active = !ClientKamiState.suspended();
				button.setMessage(power.id().equals(KiLocatePower.ID) && ClientKamiState.isKami()
						? Component.translatable("gui.kamipath.menu.toggle_off", name) : name);
			}
		}
	}

	private static String formatTime(long seconds) {
		long days = seconds / 86400;
		long hours = (seconds % 86400) / 3600;
		long minutes = (seconds % 3600) / 60;
		long secs = seconds % 60;
		if (days > 0) return days + "d " + hours + "h";
		if (hours > 0) return hours + "h " + minutes + "m";
		return minutes + ":" + (secs < 10 ? "0" : "") + secs;
	}

	@Override
	public void tick() {
		super.tick();
		if (weightBox != null) weightBox.tick();
		refreshPowerButtons();
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBackground(graphics);
		graphics.drawCenteredString(font, title, width / 2, 12, 0xFFE680);
		Component rank = Component.translatable("gui.kamipath.menu.rank",
				Component.translatable("rank.kamipath." + (ClientKamiState.isKami() ? 5 : Math.min(ClientKamiState.rank(), 4))));
		graphics.drawCenteredString(font, rank, width / 2, 24, 0xFFFFFF);
		Component status;
		int color = 0xAAAAAA;
		if (ClientKamiState.suspended()) {
			status = Component.translatable("gui.kamipath.menu.suspended");
			color = 0xFF5555;
		} else if (targetName != null) {
			status = Component.translatable("gui.kamipath.menu.target", targetName);
		} else {
			status = Component.translatable("gui.kamipath.menu.target_self");
		}
		graphics.drawCenteredString(font, status, width / 2, 36, color);
		super.render(graphics, mouseX, mouseY, partialTick);
		if (weightBox != null && weightBox.isHovered()) {
			graphics.renderTooltip(font, Component.translatable("gui.kamipath.menu.weight_max", ClientKamiState.maxWeight()), mouseX, mouseY);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
