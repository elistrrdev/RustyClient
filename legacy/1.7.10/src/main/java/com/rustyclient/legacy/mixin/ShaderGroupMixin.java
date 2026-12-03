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
	private List<?> listShaders;

	@Override
	public void rusty$setRadius(float radius) {
		if (listShaders == null) {
			return;
		}
		for (Object o : listShaders) {
			if (o instanceof Shader) {
				ShaderManager mgr = ((Shader) o).getShaderManager();
				if (mgr != null) {
					ShaderUniform u = mgr.func_147991_a("Radius");
					if (u != null) {
						u.func_148090_a(radius);
					}
				}
			}
		}
	}
}
