package com.elementalawakening.ability;

import com.elementalawakening.element.Element;
import com.elementalawakening.entity.FxEntity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Reality Collapse: Sphere of Distortion/Fracture/Collapse, Dissonance, Traveler, The Black Sun + especial Collapse (R). */
public final class RealityAbilities {
    private static final Element E = Element.REALITY_COLLAPSE;

    public static final AbilitySet SET = new AbilitySet()
            .add("Sphere of Distortion", 40, RealityAbilities::distortion)
            .add("Sphere of Fracture", 100, RealityAbilities::fracture)
            .add("Sphere of Collapse", 240, RealityAbilities::sphereCollapse)
            .add("Dissonance", 160, RealityAbilities::dissonance)
            .add("Traveler", 300, RealityAbilities::traveler)
            .add("The Black Sun", 900, RealityAbilities::blackSun)
            .special("Collapse", 160, RealityAbilities::collapse);

    private RealityAbilities() {}

    private static boolean distortion(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        AbilityUtil.sound(level, p.position(), SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.5F);
        Shots.shoot(p, 2.2, 25, ParticleTypes.PORTAL, (pos, target) -> {
            AbilityUtil.sound(level, pos, SoundEvents.GENERIC_EXPLODE, 1.5F, 0.7F);
            AbilityUtil.fx(level, ParticleTypes.EXPLOSION_EMITTER, pos, 1, 0, 0);
            AbilityUtil.fx(level, ParticleTypes.REVERSE_PORTAL, pos, 60, 1.5, 0.2);
            AbilityUtil.blast(p, pos, 4, 8.0F, 0, 0.8, 0.8);
            // DISTORTION: esfera de distorcao que incha e racha (sem circulo)
            Fx.make(level, FxEntity.SPHERE, pos, null, E.color, 2.6F, 0F, 14, FxEntity.EXPAND | FxEntity.FLICKER);
            Fx.shockwave(level, AbilityUtil.ground(level, pos), E.color, 4.4F);
        });
        return true;
    }

    private static boolean fracture(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = AbilityUtil.cursor(p, 30);
        Vec3 sphere = c.add(0, 1.2, 0);
        // FRACTURE: esfera de energia caotica pairando (estoura depois), sem circulo
        Fx.make(level, FxEntity.SPHERE, c.add(0, 1.5, 0), null, E.color, 1.1F, 0F, 100, FxEntity.PULSE | FxEntity.FLICKER);
        Fx.make(level, FxEntity.RING, c.add(0, 1.5, 0), new Vec3(0.4, 1, 0.2), 0xFFFFFF, 1.6F, 0.05F, 100, FxEntity.SPIN | FxEntity.FLICKER);
        Scheduler.repeat(8, 10, i -> {
            AbilityUtil.fx(level, ParticleTypes.REVERSE_PORTAL, sphere, 40, 0.8, 0.2);
            AbilityUtil.fx(level, ParticleTypes.PORTAL, sphere, 20, 0.6, 0.3);
            AbilityUtil.blast(p, c, 2.5, 2.0F, 0, 0.2, 0.2);
        });
        return true;
    }

    /** Envia o alvo "para outro lugar" (atordoado e cego) e ele volta tomando dano pesado. */
    private static boolean sphereCollapse(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Shots.shoot(p, 1.5, 40, ParticleTypes.REVERSE_PORTAL, (pos, target) -> {
            if (target == null) return;
            // SPHERE OF COLLAPSE: o alvo some para um buraco sob ele (funil que o engole), sem circulo
            Fx.make(level, FxEntity.FUNNEL, AbilityUtil.ground(level, target.position()), new Vec3(0, 1, 0), 0x050010, 2.4F, 3.0F, 60, FxEntity.SPIN | FxEntity.FLICKER);
            AbilityUtil.stun(target, 60);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            AbilityUtil.fx(level, ParticleTypes.PORTAL, target.position().add(0, 1, 0), 60, 0.6, 0.5);
            Scheduler.run(60, () -> {
                if (!target.isAlive()) return;
                AbilityUtil.sound(level, target.position(), SoundEvents.GENERIC_EXPLODE, 1.5F, 0.8F);
                AbilityUtil.fx(level, ParticleTypes.EXPLOSION, target.position().add(0, 1, 0), 5, 0.6, 0);
                AbilityUtil.hit(p, target, 14.0F);
            });
        });
        return true;
    }

    private static boolean dissonance(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = p.position();
        // DISSONANCE: onda de choque que lanca no ar: dois aneis dessincronizados e uma cupula rachando (sem circulo)
        Fx.shockwave(level, AbilityUtil.ground(level, c), E.color, 8.0F);
        Fx.make(level, FxEntity.RING, AbilityUtil.ground(level, c).add(0, 0.3, 0), new Vec3(0, 1, 0), 0xFFFFFF, 3.0F, 0.15F, 18, FxEntity.EXPAND | FxEntity.FLICKER);
        Fx.make(level, FxEntity.DOME, AbilityUtil.ground(level, c), null, E.color, 6.0F, 0F, 14, FxEntity.EXPAND | FxEntity.FLICKER);
        AbilityUtil.sound(level, c, SoundEvents.GENERIC_EXPLODE, 1.2F, 0.5F);
        for (double r = 2; r <= 8; r += 2) AbilityUtil.ring(level, c, r, ParticleTypes.REVERSE_PORTAL);
        AbilityUtil.blast(p, c, 8, 5.0F, 30, 1.0, 0.4);
        return true;
    }

    private static boolean traveler(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Buffs.set(p, "traveler", 300); // dano 1.5x por 15s
        p.heal(p.getMaxHealth() * 0.2F);
        // TRAVELER: fendas de teletransporte: dois aneis verticais em volta do corpo, sem circulo
        Fx.make(level, FxEntity.RING, p.position().add(0, 1.0, 0), new Vec3(1, 0, 0.3), E.color, 1.3F, 0.06F, 300, FxEntity.SPIN | FxEntity.FLICKER);
        Fx.make(level, FxEntity.RING, p.position().add(0, 1.0, 0), new Vec3(0.3, 0, 1), 0xFFFFFF, 1.1F, 0.05F, 300, FxEntity.SPIN | FxEntity.FLICKER);
        Vec3 end = AbilityUtil.rayEnd(p, 8).subtract(0, p.getEyeHeight(), 0);
        AbilityUtil.teleport(p, end);
        Scheduler.repeat(15, 20, i -> {
            if (p.isAlive()) AbilityUtil.fx(level, ParticleTypes.REVERSE_PORTAL, p.position().add(0, 1, 0), 12, 0.5, 0.1);
        });
        AbilityUtil.actionbar(p, "Traveler: dano 1.5x por 15s.");
        return true;
    }

    private static boolean blackSun(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = AbilityUtil.cursor(p, 35);
        Vec3 core = c.add(0, 3, 0);
        // THE BLACK SUN: singularidade (wiki): buraco negro enorme pairando, sem circulo
        Shapes.blackHole(level, core, E.color, 7.0F, 130);
        AbilityUtil.sound(level, c, SoundEvents.ENDERMAN_TELEPORT, 2.0F, 0.4F);
        Scheduler.repeat(12, 10, i -> {
            AbilityUtil.fx(level, ParticleTypes.SQUID_INK, core, 60, 1.0, 0.05);
            AbilityUtil.ring(level, c.add(0, 3, 0), 3.0 + (i % 4), ParticleTypes.REVERSE_PORTAL);
            for (LivingEntity e : AbilityUtil.around(p, c, 10, 8)) {
                AbilityUtil.pull(e, core, 0.6);
                AbilityUtil.hit(p, e, 3.0F);
            }
        });
        Scheduler.run(120, () -> {
            AbilityUtil.sound(level, c, SoundEvents.GENERIC_EXPLODE, 3.0F, 0.4F);
            AbilityUtil.fx(level, ParticleTypes.EXPLOSION_EMITTER, core, 3, 1.5, 0);
            AbilityUtil.blast(p, c, 6, 12.0F, 40, 1.0, 1.0);
        });
        return true;
    }

    private static boolean collapse(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        // COLLAPSE (saida): o corpo se dobra em uma esfera que se fecha, sem circulo
        Fx.make(level, FxEntity.SPHERE, p.position().add(0, 1.0, 0), null, E.color, 1.6F, 0F, 12, FxEntity.PULSE | FxEntity.FLICKER);
        Vec3 end = AbilityUtil.rayEnd(p, 30).subtract(0, p.getEyeHeight(), 0);
        AbilityUtil.teleport(p, end);
        // COLLAPSE (chegada): explosao de realidade no destino, sem circulo
        Fx.make(level, FxEntity.SPHERE, end.add(0, 1.0, 0), null, E.color, 2.4F, 0F, 12, FxEntity.EXPAND | FxEntity.FLICKER);
        Fx.shockwave(level, AbilityUtil.ground(level, end), E.color, 3.6F);
        AbilityUtil.fx(level, ParticleTypes.EXPLOSION, end.add(0, 1, 0), 5, 0.8, 0);
        AbilityUtil.blast(p, end, 3, 6.0F, 0, 0.5, 0.8);
        return true;
    }
}
