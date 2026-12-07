package com.elementalawakening.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Cria os RenderTypes que usam os shaders do mod.
 * Estende RenderType so para alcançar os campos protegidos de RenderStateShard (ADDITIVE_TRANSPARENCY,
 * NO_CULL...). Padrao comum em mods; a classe nunca e instanciada.
 */
final class ModRenderTypes extends RenderType {
    private ModRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int buffer,
                           boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
        super(name, format, mode, buffer, affectsCrumbling, sortOnUpload, setup, clear);
        throw new UnsupportedOperationException();
    }

    // um RenderType por textura, criado uma vez so (o jogo guarda cada um em mapas internos)
    private static final Map<ResourceLocation, RenderType> CIRCLE_CACHE = new ConcurrentHashMap<>();
    private static RenderType energy;

    static RenderType circle(ResourceLocation texture, Supplier<ShaderInstance> shader) {
        return CIRCLE_CACHE.computeIfAbsent(texture, tex -> create(
                "elementalawakening_circle",
                DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(shader))
                        .setTextureState(new TextureStateShard(tex, false, false))
                        .setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .setLightmapState(NO_LIGHTMAP)
                        .setOverlayState(NO_OVERLAY)
                        .createCompositeState(false)));
    }

    static synchronized RenderType energy(Supplier<ShaderInstance> shader) {
        if (energy == null) {
            energy = create("elementalawakening_energy",
                    DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
                    CompositeState.builder()
                            .setShaderState(new ShaderStateShard(shader))
                            .setTransparencyState(ADDITIVE_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setDepthTestState(LEQUAL_DEPTH_TEST)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false));
        }
        return energy;
    }
}
