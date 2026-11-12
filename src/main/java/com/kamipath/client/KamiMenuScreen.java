package com.kamipath.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.dragonminez.Reference;
import com.dragonminez.client.gui.buttons.TexturedTextButton;
import com.dragonminez.client.gui.character.util.BaseMenuScreen;
import com.dragonminez.client.util.TextUtil;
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
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Quaternionf;

/**
 * The Kami tab, laid out like DragonMineZ's own menus: the list of powers on the left, the selected
 * power on the right, the player in the middle. The player selected when the menu opened (right-clicked,
 * or under the crosshair) is the target for powers that take one; otherwise powers apply to the user.
 */
@OnlyIn(Dist.CLIENT)
public final class KamiMenuScreen extends BaseMenuScreen {
	private static final ResourceLocation MENU_BIG = ResourceLocation.fromNamespaceAndPath(Reference.MOD_ID, "textures/gui/menu/menubig.png");
	private static final ResourceLocation BUTTON_TEXTURE = ResourceLocation.fromNamespaceAndPath(Reference.MOD_ID, "textures/gui/buttons/menubuttons.png");

	private static final List<String> WEIGHT_TYPES = List.of("piccolo_cape", "turtle_shell", "workout_weights");
	private static final String ENTRY_SUCCESSION = "succession";
	private static final String ENTRY_CLAIM = "claim";
	private static final int PANEL_WIDTH = 141;
	private static final int PANEL_HEIGHT = 213;
	private static final int LIST_ITEM_HEIGHT = 18;
	private static final float TEXT_SCALE = 0.75f;

	private static int weightTypeIndex;
	private static String weightText = "100";
	private static String selectedEntry = KiLocatePower.ID;

	@Nullable
	private final UUID targetId;
	@Nullable
	private final String targetName;
	private final List<String> entries = new ArrayList<>();
	private final List<AbstractWidget> rightWidgets = new ArrayList<>();
	private final List<Integer> rightWidgetBaseX = new ArrayList<>();
	private TexturedTextButton primaryButton;
	private EditBox weightBox;

	/** Opens with the player under the crosshair (if any) as the target. */
	public KamiMenuScreen() {
		this(Minecraft.getInstance().crosshairPickEntity instanceof Player player ? player : null);
	}

	public KamiMenuScreen(@Nullable Player target) {
		super(Component.translatable("gui.kamipath.menu.title"));
		if (target != null && target != Minecraft.getInstance().player) {
			targetId = target.getUUID();
			targetName = target.getGameProfile().getName();
		} else {
			targetId = null;
			targetName = null;
		}
	}

	@Override
	protected boolean hasCenterModel() {
		return true;
	}

	@Override
	protected void init() {
		super.init();
		entries.clear();
		for (KamiPower power : PowerRegistry.all()) {
			if (!power.id().equals(ClaimSeatPower.ID)) entries.add(power.id());
		}
		if (ClientKamiState.isKami()) entries.add(ENTRY_SUCCESSION);
		else if (ClientKamiState.rank() == RankRules.CANDIDATE) entries.add(ENTRY_CLAIM);
		if (!entries.contains(selectedEntry)) selectedEntry = entries.get(0);
		initRightWidgets();
	}

	private int rightPanelX() {
		return getUiWidth() - 158;
	}

	private int panelY() {
		return getUiHeight() / 2 - 105;
	}

	private void initRightWidgets() {
		rightWidgets.clear();
		rightWidgetBaseX.clear();
		weightBox = null;
		int x = rightPanelX();
		int y = panelY();

		primaryButton = textButton(x + 18, y + PANEL_HEIGHT - 28, Component.empty(), this::onPrimary);
		addRight(primaryButton);

		if (selectedEntry.equals(CreateWeightsPower.ID)) {
			addRight(textButton(x + 18, y + PANEL_HEIGHT - 52, weightTypeLabel(), () -> {
				weightTypeIndex = (weightTypeIndex + 1) % WEIGHT_TYPES.size();
				rebuildWidgetsWithoutTransition();
			}));
			weightBox = new EditBox(font, x + 20, y + PANEL_HEIGHT - 70, 101, 12, Component.translatable("gui.kamipath.menu.weight"));
			weightBox.setMaxLength(7);
			weightBox.setFilter(text -> text.isEmpty() || text.chars().allMatch(c -> c >= '0' && c <= '9'));
			weightBox.setValue(weightText);
			weightBox.setResponder(text -> weightText = text);
			addRight(weightBox);
		} else if (selectedEntry.equals(ENTRY_CLAIM)
				&& ClientSuccession.hasOffer(System.currentTimeMillis(), ClientKamiWorld.successionSeconds())) {
			addRight(textButton(x + 18, y + PANEL_HEIGHT - 52, tr("gui.kamipath.menu.succession.decline"), () -> answerOffer(false)));
		}
		refreshPrimaryButton();
	}

	private TexturedTextButton textButton(int x, int y, Component message, Runnable action) {
		return new TexturedTextButton.Builder()
				.position(x, y)
				.size(105, 20)
				.texture(BUTTON_TEXTURE)
				.textureCoords(0, 50, 0, 50)
				.textureSize(105, 20)
				.message(message)
				.onPress(button -> action.run())
				.build();
	}

	private void addRight(AbstractWidget widget) {
		rightWidgets.add(widget);
		rightWidgetBaseX.add(widget.getX());
		addRenderableWidget(widget);
	}

	@Nullable
	private KamiPower selectedPower() {
		return PowerRegistry.get(selectedEntry);
	}

	private boolean hasOffer() {
		return ClientSuccession.hasOffer(System.currentTimeMillis(), ClientKamiWorld.successionSeconds());
	}

	/** Why the selected power cannot be used right now, or {@code null} if it can. */
	@Nullable
	private Component blockedReason(KamiPower power, long now) {
		if (ClientKamiState.rank() < power.minRank()) {
			return tr("gui.kamipath.menu.needs", tr("rank.kamipath." + power.minRank()));
		}
		if (power.requiresTitle() && !ClientKamiState.isKami()) return tr("gui.kamipath.menu.needs", tr("rank.kamipath.5"));
		if (ClientKamiState.suspended()) return tr("gui.kamipath.menu.suspended");
		if (power.id().equals(KiLocatePower.ID) && ClientKiLocate.radarOn(now)) return null;
		long remaining = CooldownRules.remainingSeconds(ClientKamiState.readyAt(power.id()), now);
		if (remaining > 0) return tr("gui.kamipath.menu.recovering", formatTime(remaining));
		return null;
	}

	private void refreshPrimaryButton() {
		if (primaryButton == null) return;
		long now = System.currentTimeMillis();
		KamiPower power = selectedPower();
		if (power != null) {
			primaryButton.active = blockedReason(power, now) == null;
			if (power.id().equals(KiLocatePower.ID) && ClientKamiState.isKami()) {
				primaryButton.setMessage(tr(ClientKiLocate.radarOn(now) ? "gui.kamipath.menu.switch_off" : "gui.kamipath.menu.switch_on"));
			} else if (power.id().equals(CreateClothingPower.ID)) {
				primaryButton.setMessage(tr("gui.kamipath.menu.choose_outfit"));
			} else {
				primaryButton.setMessage(tr("gui.kamipath.menu.use"));
			}
		} else if (selectedEntry.equals(ENTRY_SUCCESSION)) {
			primaryButton.active = targetId != null;
			primaryButton.setMessage(tr("gui.kamipath.menu.succession.offer_short"));
		} else if (hasOffer()) {
			primaryButton.active = true;
			primaryButton.setMessage(tr("gui.kamipath.menu.succession.accept_short"));
		} else {
			primaryButton.active = true;
			primaryButton.setMessage(tr("gui.kamipath.menu.claim_short"));
		}
	}

	private void onPrimary() {
		KamiPower power = selectedPower();
		if (power != null) {
			usePower(power);
		} else if (selectedEntry.equals(ENTRY_SUCCESSION)) {
			if (targetId == null) return;
			KamiNetwork.sendToServer(new SuccessionC2S(Optional.of(targetId), false));
			onClose();
		} else if (hasOffer()) {
			answerOffer(true);
		} else {
			KamiNetwork.sendToServer(new UsePowerC2S(ClaimSeatPower.ID, Optional.empty(), "", 0));
			onClose();
		}
	}

	private void usePower(KamiPower power) {
		if (power.id().equals(CreateClothingPower.ID)) {
			if (minecraft != null) minecraft.setScreen(new ClothingPickerScreen(targetId, targetName));
			return;
		}
		String arg = "";
		int value = 0;
		if (power.id().equals(CreateWeightsPower.ID)) {
			arg = WEIGHT_TYPES.get(weightTypeIndex % WEIGHT_TYPES.size());
			try {
				value = Integer.parseInt(weightText);
			} catch (NumberFormatException e) {
				value = 1;
			}
		}
		KamiNetwork.sendToServer(new UsePowerC2S(power.id(), Optional.ofNullable(targetId), arg, value));
		// Short powers (a 3 second weight) are used again and again: only close for the ones that end the visit.
		if (!power.id().equals(CreateWeightsPower.ID) && !power.id().equals(KiLocatePower.ID)) onClose();
	}

	private void answerOffer(boolean accept) {
		KamiNetwork.sendToServer(new SuccessionC2S(Optional.empty(), accept));
		ClientSuccession.clear();
		onClose();
	}

	private Component weightTypeLabel() {
		return tr("gui.kamipath.weight." + WEIGHT_TYPES.get(weightTypeIndex % WEIGHT_TYPES.size()));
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
		refreshPrimaryButton();
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderMenuBackground(graphics, partialTick);
		int uiMouseX = (int) Math.round(toUiX(mouseX));
		int uiMouseY = (int) Math.round(toUiY(mouseY));

		beginUiScale(graphics);
		graphics.pose().pushPose();
		graphics.pose().translate(0.0f, getCenterPanelSwitchOffset(partialTick), 0.0f);
		renderPlayerModel(graphics, getUiWidth() / 2 + 5, getUiHeight() / 2 + 70, 75, uiMouseX, uiMouseY);
		graphics.pose().popPose();

		float leftOffset = getLeftPanelSwitchOffset(partialTick);
		graphics.pose().pushPose();
		graphics.pose().translate(leftOffset, 0.0f, 0.0f);
		renderLeftPanel(graphics, uiMouseX - Math.round(leftOffset), uiMouseY);
		graphics.pose().popPose();

		float rightOffset = getRightPanelSwitchOffset(partialTick);
		graphics.pose().pushPose();
		graphics.pose().translate(rightOffset, 0.0f, 0.0f);
		renderRightPanel(graphics);
		graphics.pose().popPose();
		for (int i = 0; i < rightWidgets.size(); i++) slideX(rightWidgets.get(i), rightWidgetBaseX.get(i), rightOffset);

		super.render(graphics, uiMouseX, uiMouseY, partialTick);
		if (weightBox != null && weightBox.isMouseOver(uiMouseX, uiMouseY)) {
			graphics.renderTooltip(font, Component.translatable("gui.kamipath.menu.weight_max", ClientKamiState.maxWeight()), uiMouseX, uiMouseY);
		}
		endUiScale(graphics);
	}

	private void renderLeftPanel(GuiGraphics graphics, int mouseX, int mouseY) {
		int x = 12;
		int y = panelY();
		RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
		blit(graphics, MENU_BIG, x, y, 0, 0, PANEL_WIDTH, PANEL_HEIGHT);
		blit(graphics, MENU_BIG, x + 17, y + 10, 142, 22, 107, 21);
		TextUtil.drawCenteredStringWithBorder(graphics, font, tr("gui.kamipath.menu.title").withStyle(ChatFormatting.BOLD),
				x + 70, y + 17, 0xFFFFD700);

		int titleRank = RankRules.titleRank(ClientKamiState.rank(), ClientKamiState.isKami());
		drawSmallCentered(graphics, tr("rank.kamipath." + titleRank), x + 70, y + 36, 0xFF7CFC7C);

		long now = System.currentTimeMillis();
		for (int i = 0; i < entries.size(); i++) {
			String entry = entries.get(i);
			int itemY = y + 50 + i * LIST_ITEM_HEIGHT;
			KamiPower power = PowerRegistry.get(entry);
			boolean usable = power == null || blockedReason(power, now) == null;
			int color;
			if (entry.equals(selectedEntry)) color = 0xFFFFD700;
			else if (isOverListItem(mouseX, mouseY, i)) color = 0xFF7CFDD6;
			else if (usable) color = 0xFFFFFFFF;
			else color = 0xFF888888;
			TextUtil.drawStringWithBorder(graphics, font, entryName(entry), x + 16, itemY, color);
		}
	}

	private Component entryName(String entry) {
		if (entry.equals(ENTRY_SUCCESSION)) return tr("gui.kamipath.menu.entry.succession");
		if (entry.equals(ENTRY_CLAIM)) return tr("gui.kamipath.menu.entry.claim");
		return tr("power.kamipath." + entry);
	}

	private boolean isOverListItem(double uiMouseX, double uiMouseY, int index) {
		int itemY = panelY() + 50 + index * LIST_ITEM_HEIGHT;
		return uiMouseX >= 12 + 14 && uiMouseX <= 12 + 127 && uiMouseY >= itemY - 3 && uiMouseY <= itemY + 11;
	}

	private void renderRightPanel(GuiGraphics graphics) {
		int x = rightPanelX();
		int y = panelY();
		RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
		blit(graphics, MENU_BIG, x, y, 0, 0, PANEL_WIDTH, PANEL_HEIGHT);
		blit(graphics, MENU_BIG, x + 17, y + 10, 142, 22, 107, 21);
		drawFitted(graphics, entryName(selectedEntry).copy().withStyle(ChatFormatting.BOLD), x + 70, y + 17, 100, 0xFFFFD700);

		long now = System.currentTimeMillis();
		int textY = y + 40;
		KamiPower power = selectedPower();
		if (power != null) {
			textY = drawWrappedCentered(graphics, tr("power.kamipath." + power.id() + ".desc"), x, textY, 0xFFE0E0E0) + 5;
			Component blocked = blockedReason(power, now);
			if (blocked != null) textY = drawWrappedCentered(graphics, blocked, x, textY, 0xFFFF7777) + 5;
			if (takesTarget(power)) {
				Component target = targetName != null ? tr("gui.kamipath.menu.target", targetName) : tr("gui.kamipath.menu.target_self");
				drawWrappedCentered(graphics, target, x, textY, targetName != null ? 0xFF7CFDD6 : 0xFFAAAAAA);
			}
		} else if (selectedEntry.equals(ENTRY_SUCCESSION)) {
			textY = drawWrappedCentered(graphics, tr("gui.kamipath.menu.succession.desc"), x, textY, 0xFFE0E0E0) + 5;
			Component target = targetName != null ? tr("gui.kamipath.menu.target", targetName) : tr("gui.kamipath.menu.succession.no_target");
			drawWrappedCentered(graphics, target, x, textY, targetName != null ? 0xFF7CFDD6 : 0xFFFF7777);
		} else {
			textY = drawWrappedCentered(graphics, tr("gui.kamipath.menu.claim.desc"), x, textY, 0xFFE0E0E0) + 5;
			if (hasOffer()) {
				drawWrappedCentered(graphics, tr("gui.kamipath.menu.succession.offered_by", ClientSuccession.offeredBy()), x, textY, 0xFF7CFDD6);
			}
		}
	}

	private static boolean takesTarget(KamiPower power) {
		return !power.id().equals(KiLocatePower.ID) && !power.id().equals("reunite");
	}

	private void drawSmallCentered(GuiGraphics graphics, Component text, int centerX, int y, int color) {
		graphics.pose().pushPose();
		graphics.pose().scale(TEXT_SCALE, TEXT_SCALE, TEXT_SCALE);
		TextUtil.drawCenteredStringWithBorder(graphics, font, text, (int) (centerX / TEXT_SCALE), (int) (y / TEXT_SCALE), color);
		graphics.pose().popPose();
	}

	/** Draws a title, shrinking it when it is wider than the header plate. */
	private void drawFitted(GuiGraphics graphics, Component text, int centerX, int y, int maxWidth, int color) {
		int width = font.width(text);
		float scale = width > maxWidth ? maxWidth / (float) width : 1.0f;
		graphics.pose().pushPose();
		graphics.pose().scale(scale, scale, scale);
		TextUtil.drawCenteredStringWithBorder(graphics, font, text, (int) (centerX / scale), (int) (y / scale), color);
		graphics.pose().popPose();
	}

	private int drawWrappedCentered(GuiGraphics graphics, FormattedText text, int panelX, int startY, int color) {
		List<FormattedCharSequence> lines = font.split(text, (int) (118 / TEXT_SCALE));
		int centerScaled = (int) ((panelX + 70) / TEXT_SCALE);
		graphics.pose().pushPose();
		graphics.pose().scale(TEXT_SCALE, TEXT_SCALE, TEXT_SCALE);
		int y = startY;
		for (FormattedCharSequence line : lines) {
			TextUtil.drawCenteredStringWithBorder(graphics, font, line, centerScaled, (int) (y / TEXT_SCALE), color);
			y += 9;
		}
		graphics.pose().popPose();
		return y;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		double uiMouseX = toUiX(mouseX);
		double uiMouseY = toUiY(mouseY);
		for (int i = 0; i < entries.size(); i++) {
			if (isOverListItem(uiMouseX, uiMouseY, i)) {
				if (!entries.get(i).equals(selectedEntry)) {
					selectedEntry = entries.get(i);
					rebuildWidgetsWithoutTransition();
				}
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		// While typing a weight, letters must not trigger the menu shortcuts.
		if (weightBox != null && weightBox.isFocused() && keyCode != 256) {
			return weightBox.keyPressed(keyCode, scanCode, modifiers) || true;
		}
		if (KamiClientEvents.OPEN_MENU.matches(keyCode, scanCode)) {
			onClose();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	private void renderPlayerModel(GuiGraphics graphics, int x, int y, int scale, float mouseX, float mouseY) {
		LivingEntity player = minecraft == null ? null : minecraft.player;
		if (player == null) return;
		int adjustedScale = getAdjustedModelScale(scale);
		float xRotation = (float) Math.atan((y - mouseY) / 40.0F);
		float yRotation = (float) Math.atan((x - mouseX) / 40.0F);
		Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
		Quaternionf cameraOrientation = new Quaternionf().rotateX(xRotation * 20.0F * ((float) Math.PI / 180F));
		pose.mul(cameraOrientation);

		float bodyRot = player.yBodyRot;
		float yRot = player.getYRot();
		float xRot = player.getXRot();
		float headRotO = player.yHeadRotO;
		float headRot = player.yHeadRot;
		player.yBodyRot = 180.0F + yRotation * 20.0F;
		player.setYRot(180.0F + yRotation * 40.0F);
		player.setXRot(-xRotation * 20.0F);
		player.yHeadRot = player.getYRot();
		player.yHeadRotO = player.getYRot();

		graphics.pose().pushPose();
		graphics.pose().translate(0.0D, 0.0D, 150.0D);
		InventoryScreen.renderEntityInInventory(graphics, x, y, adjustedScale, pose, cameraOrientation, player);
		graphics.pose().popPose();

		player.yBodyRot = bodyRot;
		player.setYRot(yRot);
		player.setXRot(xRot);
		player.yHeadRotO = headRotO;
		player.yHeadRot = headRot;
	}
}
