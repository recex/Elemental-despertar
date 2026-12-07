package com.elementalawakening.client;

import com.elementalawakening.ElementalMod;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;

/**
 * Shaders GLSL proprios do mod (assets/elementalawakening/shaders/core).
 *  - magic_circle: aneis de energia que fluem, raios girando, runas com brilho e plasma (circulos magicos)
 *  - energy_fx:    plasma 3D turbulento + brilho de borda (esferas, pilares e feixes)
 *
 * O ShaderInstance so existe depois do RegisterShadersEvent, entao os RenderTypes recebem um Supplier
 * que le o campo na hora de desenhar. Se o shader falhar ao carregar (placa de video antiga, erro de GLSL),
 * o campo fica null e os renderers voltam para o visual antigo em vez de crashar o jogo.
 */
@Mod.EventBusSubscriber(modid = ElementalMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModShaders {
    private ModShaders() {}

    private static ShaderInstance magicCircle;
    private static ShaderInstance energyFx;

    /** true se o shader carregou; os renderers usam isso para escolher entre o visual novo e o antigo. */
    public static boolean circleReady() { return magicCircle != null; }
    public static boolean energyReady() { return energyFx != null; }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        magicCircle = load(event, "magic_circle", DefaultVertexFormat.NEW_ENTITY);
        energyFx = load(event, "energy_fx", DefaultVertexFormat.POSITION_COLOR);
    }

    private static ShaderInstance load(RegisterShadersEvent event, String name, VertexFormat format) {
        try {
            ShaderInstance s = new ShaderInstance(event.getResourceProvider(),
                    new ResourceLocation(ElementalMod.MODID, name), format);
            event.registerShader(s, loaded -> { });
            return s;
        } catch (IOException | RuntimeException e) {
            // GLSL invalido ou formato incompativel: nao derruba o jogo, so desliga o efeito novo
            ElementalMod.LOGGER.error("Falha ao carregar o shader {}: {}", name, e.toString());
            return null;
        }
    }

    // ------------------------------------------------------------ RenderTypes
    /** Circulo magico com o shader novo. Chame so se circleReady(). */
    public static RenderType circle(ResourceLocation texture) {
        return ModRenderTypes.circle(texture, () -> magicCircle);
    }

    /** Esferas, pilares e feixes com o shader de energia. Chame so se energyReady(). */
    public static RenderType energy() {
        return ModRenderTypes.energy(() -> energyFx);
    }
}
