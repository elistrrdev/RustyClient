package com.rustyclient.legacy.mixin;

import com.rustyclient.legacy.LegacyAccessors;
import net.minecraft.client.shader.Shader;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.client.shader.ShaderManager;
import net.minecraft.client.shader.ShaderUniform;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;

@Mixin(ShaderGroup.class)
public abstract class ShaderGroupMixin implements LegacyAccessors.ShaderBlurAccess {
	@Shadow
	@Final
	private List<Shader> listShaders;

	@Override
	public void rusty$setRadius(float radius) {
		if (listShaders == null) {
			return;
		}
		for (Shader s : listShaders) {
			ShaderManager mgr = s.getShaderManager();
			if (mgr != null) {
				ShaderUniform u = mgr.getShaderUniform("Radius");
				if (u != null) {
					u.set(radius);
				}
			}
		}
	}
}
