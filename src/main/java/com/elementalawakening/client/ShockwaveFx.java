package com.elementalawakening.client;

import com.elementalawakening.ElementalMod;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;

/**
 * Onda de choque em tela cheia (post-processing GLSL: shaders/post/shockwave.json).
 * Roda depois do clima e antes da GUI, entao distorce o mundo mas nao os menus.
 * Qualquer falha ao criar o PostChain (GLSL invalido, placa sem suporte) desliga o efeito em vez de derrubar o jogo.
 */
@Mod.EventBusSubscriber(modid = ElementalMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ShockwaveFx {
    private ShockwaveFx() {}

    private static final ResourceLocation CHAIN = new ResourceLocation(ElementalMod.MODID, "shaders/post/shockwave.json");

    private static PostChain chain;
    private static int lastW = -1, lastH = -1;
    private static boolean broken;          // se falhou uma vez, nao tenta de novo (evita spam de erro a cada frame)

    private static int ticks, max;
    private static float strength;
    private static float tr = 1.0F, tg = 1.0F, tb = 1.0F;

    /** Dispara a onda. centerX/Y em 0..1 (posicao na tela); aqui sempre o centro. */
    public static void start(int durationTicks, float power, int rgb) {
        if (broken) return;
        ticks = Math.max(1, durationTicks);
        max = ticks;
        strength = Math.max(0.0F, Math.min(1.5F, power));
        tr = ((rgb >> 16) & 0xFF) / 255.0F;
        tg = ((rgb >> 8) & 0xFF) / 255.0F;
        tb = (rgb & 0xFF) / 255.0F;
    }

    public static void tick() {
        if (ticks > 0) ticks--;
    }

    public static boolean active() {
        return ticks > 0 && !broken;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        if (!active()) return;

        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        try {
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), main, CHAIN);
                lastW = -1;
            }
            if (lastW != main.width || lastH != main.height) {
                chain.resize(main.width, main.height);
                lastW = main.width;
                lastH = main.height;
            }
            // progresso 0 -> 1 ao longo da duracao (com parcial do tick para ficar fluido)
            float progress = 1.0F - (ticks - event.getPartialTick()) / Math.max(1, max);
            progress = Math.max(0.0F, Math.min(1.0F, progress));
            for (EffectInstance fx : effects(chain)) {
                set(fx, "Progress", progress);
                set(fx, "Strength", strength);
                set(fx, "Center", 0.5F, 0.5F);
                set(fx, "Tint", tr, tg, tb);
            }
            chain.process(event.getPartialTick());
            main.bindWrite(false);   // devolve o alvo principal para o resto do frame
        } catch (IOException | RuntimeException e) {
            broken = true;
            ElementalMod.LOGGER.error("Onda de choque desativada (falha no post-processing): {}", e.toString());
            close();
        }
    }

    private static void set(EffectInstance fx, String name, float... v) {
        var u = fx.getUniform(name);   // null se o programa nao declara esse uniform
        if (u == null) return;
        switch (v.length) {
            case 1 -> u.set(v[0]);
            case 2 -> u.set(v[0], v[1]);
            case 3 -> u.set(v[0], v[1], v[2]);
            default -> { }
        }
    }

    /** PostChain nao expoe a lista de passes; le por reflexao uma vez e guarda. */
    private static Field passesField;

    @SuppressWarnings("unchecked")
    private static List<EffectInstance> effects(PostChain c) {
        try {
            if (passesField == null) {
                for (Field f : PostChain.class.getDeclaredFields()) {
                    if (List.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        Object o = f.get(c);
                        if (o instanceof List<?> l && !l.isEmpty() && l.get(0) instanceof net.minecraft.client.renderer.PostPass) {
                            passesField = f;
                            break;
                        }
                    }
                }
            }
            List<net.minecraft.client.renderer.PostPass> passes = (List<net.minecraft.client.renderer.PostPass>) passesField.get(c);
            return passes.stream().map(net.minecraft.client.renderer.PostPass::getEffect).toList();
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("nao deu para ler os passes do PostChain", e);
        }
    }

    private static void close() {
        if (chain != null) {
            chain.close();
            chain = null;
        }
    }
}
