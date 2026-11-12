package com.kamipath.client;

import com.kamipath.init.KamiItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Draws the Kami Staff slung across the back while it is carried but not held. Purely cosmetic.
 * A client only knows its own inventory, so the back render shows for the local player;
 * other players see the staff when it is held in hand (vanilla rendering).
 */
@OnlyIn(Dist.CLIENT)
public final class KamiStaffRenderer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private final ItemRenderer itemRenderer;

	public KamiStaffRenderer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ItemRenderer itemRenderer) {
		super(parent);
		this.itemRenderer = itemRenderer;
	}

	@Override
	public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
					   float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
		if (player != Minecraft.getInstance().player || player.isInvisible()) return;
		if (player.getMainHandItem().is(KamiItems.KAMI_STAFF.get()) || player.getOffhandItem().is(KamiItems.KAMI_STAFF.get())) return;
		ItemStack staff = ItemStack.EMPTY;
		for (ItemStack stack : player.getInventory().items) {
			if (stack.is(KamiItems.KAMI_STAFF.get())) {
				staff = stack;
				break;
			}
		}
		if (staff.isEmpty()) return;

		poseStack.pushPose();
		getParentModel().body.translateAndRotate(poseStack);
		poseStack.translate(0.0, 0.35, 0.16);
		poseStack.mulPose(Axis.ZP.rotationDegrees(160f));
		poseStack.scale(1.1f, 1.1f, 1.1f);
		itemRenderer.renderStatic(staff, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer,
				player.level(), player.getId());
		poseStack.popPose();
	}
}
