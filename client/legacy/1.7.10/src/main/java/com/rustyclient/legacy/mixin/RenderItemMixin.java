package com.rustyclient.legacy.mixin;

import com.rustyclient.core.Modules;
import com.rustyclient.module.visual.ItemPhysics;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderItem.class)
public abstract class RenderItemMixin {
	@Shadow
	public static boolean renderInFrame;

	@Unique
	private EntityItem rusty$item;

	@Unique
	private float rusty$partial;

	@Inject(method = "doRender(Lnet/minecraft/entity/item/EntityItem;DDDFF)V", at = @At("HEAD"))
	private void rustyclient$capture(EntityItem item, double x, double y, double z, float yaw, float partialTicks, CallbackInfo ci) {
		rusty$item = item;
		rusty$partial = partialTicks;
	}

	@Redirect(method = "doRender(Lnet/minecraft/entity/item/EntityItem;DDDFF)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glTranslatef(FFF)V", ordinal = 0, remap = false))
	private void rustyclient$physicsTranslate(float tx, float ty, float tz) {
		ItemPhysics phys = Modules.get(ItemPhysics.class);
		if (phys == null || !phys.enabled() || renderInFrame || rusty$item == null) {
			GL11.glTranslatef(tx, ty, tz);
			return;
		}
		ItemStack stack = rusty$item.getEntityItem();
		boolean block = stack != null && stack.getItemSpriteNumber() == 0 && stack.getItem() instanceof ItemBlock
			&& RenderBlocks.renderItemIn3d(Block.getBlockFromItem(stack.getItem()).getRenderType());
		boolean flat = !block || phys.flatBlocks.on();
		float k = phys.itemSize.f();
		float yaw = phys.randomRotation.on() ? Math.abs(rusty$item.getEntityId() * 31 + Float.floatToIntBits(rusty$item.hoverStart)) % 360 : 0f;
		float speed = (float) Math.sqrt(rusty$item.motionX * rusty$item.motionX + rusty$item.motionY * rusty$item.motionY + rusty$item.motionZ * rusty$item.motionZ);
		float age = rusty$item.age + rusty$partial;
		float tumble = phys.airRotation.on() ? phys.tumble(rusty$item.getEntityId(), age, rusty$item.onGround, rusty$item.isInWater(), speed, flat ? 180f : 90f) : 0f;

		float baseY = ty - (float) (Math.sin(((float) rusty$item.age + rusty$partial) / 10.0F + rusty$item.hoverStart) * 0.1F + 0.1F);
		GL11.glTranslatef(tx, baseY, tz);
		if (!flat) {
			GL11.glTranslatef(0f, -0.125f + 0.125f * k, 0f);
			GL11.glRotatef(yaw, 0f, 1f, 0f);
			if (Math.abs(tumble) >= 0.01f) {
				GL11.glRotatef(tumble, 1f, 0f, 0f);
			}
			if (Math.abs(k - 1f) > 0.001f) {
				GL11.glScalef(k, k, k);
			}
		} else {
			GL11.glTranslatef(0f, -0.105f, 0f);
			GL11.glRotatef(-yaw, 0f, 1f, 0f);
			GL11.glRotatef(90f + tumble, 1f, 0f, 0f);
			if (Math.abs(k - 1f) > 0.001f) {
				GL11.glScalef(k, k, k);
			}
		}
	}

	@Redirect(method = "doRender(Lnet/minecraft/entity/item/EntityItem;DDDFF)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glRotatef(FFFF)V", ordinal = 0, remap = false))
	private void rustyclient$noBlockSpin(float angle, float x, float y, float z) {
		if (!renderInFrame && ItemPhysics.active() != null && x == 0f && y == 1f && z == 0f) {
			return;
		}
		GL11.glRotatef(angle, x, y, z);
	}

	@Redirect(method = "renderDroppedItem(Lnet/minecraft/entity/item/EntityItem;Lnet/minecraft/util/IIcon;IFFFFI)V", remap = false, require = 0, at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glRotatef(FFFF)V", remap = false))
	private void rustyclient$noItemBillboardSpin(float angle, float x, float y, float z) {
		if (!renderInFrame && ItemPhysics.active() != null && x == 0f && y == 1f && z == 0f && angle != 180f) {
			return;
		}
		GL11.glRotatef(angle, x, y, z);
	}
}
