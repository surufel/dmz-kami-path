package com.kamipath.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.kamipath.network.KamiNetwork;
import com.kamipath.network.c2s.UsePowerC2S;
import com.kamipath.power.ClothingSets;
import com.kamipath.power.CreateClothingPower;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * An inventory-style grid of every outfit the server allows. Each set is shown by its chestplate (or its
 * first existing piece); clicking one asks the server to create the whole set.
 */
@OnlyIn(Dist.CLIENT)
public final class ClothingPickerScreen extends Screen {
	private static final int COLUMNS = 9;
	private static final int ROWS = 6;
	private static final int SLOT = 18;
	private static final int PADDING = 8;
	private static final int HEADER = 18;
	private static final int PANEL_WIDTH = COLUMNS * SLOT + PADDING * 2 + 8;
	private static final int PANEL_HEIGHT = ROWS * SLOT + HEADER + PADDING * 2;

	private record Outfit(String set, ItemStack icon) {
	}

	@Nullable
	private final UUID targetId;
	@Nullable
	private final String targetName;
	private final List<Outfit> outfits = new ArrayList<>();
	private int scrollRow;

	public ClothingPickerScreen(@Nullable UUID targetId, @Nullable String targetName) {
		super(Component.translatable("gui.kamipath.clothing.title"));
		this.targetId = targetId;
		this.targetName = targetName;
		Set<String> dmzItems = new HashSet<>();
		for (ResourceLocation id : ForgeRegistries.ITEMS.getKeys()) {
			if (id.getNamespace().equals("dragonminez")) dmzItems.add(id.getPath());
		}
		for (String set : ClientKamiWorld.clothingSets()) {
			String iconPath = ClothingSets.iconPath(set, dmzItems);
			if (iconPath == null) continue;
			Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("dragonminez", iconPath));
			if (item != null && item != Items.AIR) outfits.add(new Outfit(set, new ItemStack(item)));
		}
	}

	private int left() {
		return (width - PANEL_WIDTH) / 2;
	}

	private int top() {
		return (height - PANEL_HEIGHT) / 2;
	}

	private int maxScrollRow() {
		int rows = (outfits.size() + COLUMNS - 1) / COLUMNS;
		return Math.max(0, rows - ROWS);
	}

	/** Index of the outfit under the mouse, or -1. */
	private int outfitAt(double mouseX, double mouseY) {
		int gridX = left() + PADDING;
		int gridY = top() + PADDING + HEADER;
		if (mouseX < gridX || mouseY < gridY) return -1;
		int column = (int) ((mouseX - gridX) / SLOT);
		int row = (int) ((mouseY - gridY) / SLOT);
		if (column >= COLUMNS || row >= ROWS) return -1;
		int index = (scrollRow + row) * COLUMNS + column;
		return index < outfits.size() ? index : -1;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBackground(graphics);
		int left = left();
		int top = top();
		// A vanilla-style container panel.
		graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFF000000);
		graphics.fill(left + 1, top + 1, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, 0xFFC6C6C6);
		graphics.fill(left + 1, top + 1, left + PANEL_WIDTH - 2, top + 2, 0xFFFFFFFF);
		graphics.fill(left + 1, top + 1, left + 2, top + PANEL_HEIGHT - 2, 0xFFFFFFFF);
		graphics.fill(left + 2, top + PANEL_HEIGHT - 2, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, 0xFF555555);
		graphics.fill(left + PANEL_WIDTH - 2, top + 2, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, 0xFF555555);

		Component header = targetName != null ? Component.translatable("gui.kamipath.clothing.title_for", targetName) : title;
		graphics.drawString(font, header, left + PADDING, top + PADDING, 0x404040, false);

		int gridX = left + PADDING;
		int gridY = top + PADDING + HEADER;
		int hovered = outfitAt(mouseX, mouseY);
		for (int row = 0; row < ROWS; row++) {
			for (int column = 0; column < COLUMNS; column++) {
				int x = gridX + column * SLOT;
				int y = gridY + row * SLOT;
				graphics.fill(x, y, x + SLOT, y + SLOT, 0xFF373737);
				graphics.fill(x + 1, y + 1, x + SLOT, y + SLOT, 0xFFFFFFFF);
				graphics.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xFF8B8B8B);
				int index = (scrollRow + row) * COLUMNS + column;
				if (index >= outfits.size()) continue;
				graphics.renderItem(outfits.get(index).icon(), x + 1, y + 1);
				if (index == hovered) graphics.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x80FFFFFF);
			}
		}

		// Scroll bar.
		int barX = gridX + COLUMNS * SLOT + 3;
		int barHeight = ROWS * SLOT;
		graphics.fill(barX, gridY, barX + 5, gridY + barHeight, 0xFF8B8B8B);
		int max = maxScrollRow();
		int thumbHeight = max == 0 ? barHeight : Math.max(10, barHeight * ROWS / (ROWS + max));
		int thumbY = max == 0 ? gridY : gridY + (barHeight - thumbHeight) * scrollRow / max;
		graphics.fill(barX, thumbY, barX + 5, thumbY + thumbHeight, 0xFF404040);

		super.render(graphics, mouseX, mouseY, partialTick);
		if (hovered >= 0) {
			Outfit outfit = outfits.get(hovered);
			graphics.renderTooltip(font, List.of(outfitName(outfit),
					Component.translatable("gui.kamipath.clothing.click").withStyle(net.minecraft.ChatFormatting.GRAY)),
					Optional.empty(), mouseX, mouseY);
		}
		if (outfits.isEmpty()) {
			graphics.drawCenteredString(font, Component.translatable("gui.kamipath.menu.no_sets"), width / 2, gridY + 40, 0xFF5555);
		}
	}

	private static Component outfitName(Outfit outfit) {
		String name = outfit.set().replace("_armor", "").replace('_', ' ');
		StringBuilder out = new StringBuilder();
		for (String word : name.split(" ")) {
			if (word.isEmpty()) continue;
			if (out.length() > 0) out.append(' ');
			out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return Component.literal(out.toString());
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		int index = outfitAt(mouseX, mouseY);
		if (button == 0 && index >= 0) {
			KamiNetwork.sendToServer(new UsePowerC2S(CreateClothingPower.ID, Optional.ofNullable(targetId), outfits.get(index).set(), 0));
			onClose();
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		scrollRow = Math.max(0, Math.min(maxScrollRow(), scrollRow - (int) Math.signum(delta)));
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
