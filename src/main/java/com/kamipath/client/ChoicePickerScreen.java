package com.kamipath.client;

import java.util.List;

import com.kamipath.network.KamiNetwork;
import com.kamipath.network.c2s.WishChoiceC2S;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** A paged list of options for a wish follow-up (which race, which player, which skill, which place). */
@OnlyIn(Dist.CLIENT)
public final class ChoicePickerScreen extends Screen {
	private static final int ROWS_PER_PAGE = 8;
	private static final int ROW_HEIGHT = 22;
	private static final int BUTTON_WIDTH = 240;

	private final String kind;
	private final List<String> optionIds;
	private final List<Component> labels;
	private int page;

	public ChoicePickerScreen(String kind, List<String> optionIds, List<Component> labels) {
		super(Component.translatable("gui.kamipath.choice." + kind));
		this.kind = kind;
		this.optionIds = optionIds;
		this.labels = labels;
	}

	@Override
	protected void init() {
		int pages = Math.max(1, (optionIds.size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
		page = Math.max(0, Math.min(page, pages - 1));
		int left = (width - BUTTON_WIDTH) / 2;
		int top = Math.max(40, height / 2 - (ROWS_PER_PAGE * ROW_HEIGHT) / 2);
		int from = page * ROWS_PER_PAGE;
		for (int i = from; i < Math.min(optionIds.size(), from + ROWS_PER_PAGE); i++) {
			String id = optionIds.get(i);
			addRenderableWidget(Button.builder(labels.get(i), button -> choose(id))
					.bounds(left, top + (i - from) * ROW_HEIGHT, BUTTON_WIDTH, 20).build());
		}
		int bottom = top + ROWS_PER_PAGE * ROW_HEIGHT + 6;
		if (pages > 1) {
			addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(-1)).bounds(left, bottom, 20, 20).build()).active = page > 0;
			addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(1)).bounds(left + BUTTON_WIDTH - 20, bottom, 20, 20).build()).active = page < pages - 1;
		}
		addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
				.bounds(width / 2 - 50, bottom, 100, 20).build());
	}

	private void turn(int delta) {
		page += delta;
		rebuildWidgets();
	}

	private void choose(String id) {
		KamiNetwork.sendToServer(new WishChoiceC2S(kind, id));
		onClose();
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBackground(graphics);
		graphics.drawCenteredString(font, title, width / 2, 16, 0xFFE680);
		graphics.drawCenteredString(font, Component.translatable("gui.kamipath.choice.hint"), width / 2, 28, 0xAAAAAA);
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
