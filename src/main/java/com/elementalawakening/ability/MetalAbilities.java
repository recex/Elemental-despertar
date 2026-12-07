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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Metal: Metal Blast, Magnetism, Spike Upheaval, Metal Bombardment + especial Metal Rod (R). */
public final class MetalAbilities {
    private static final Element E = Element.METAL;

    public static final AbilitySet SET = new AbilitySet()
            .add("Metal Blast", 30, MetalAbilities::metalBlast)
            .add("Magnetism", 160, MetalAbilities::magnetism)
            .add("Spike Upheaval", 160, MetalAbilities::spikeUpheaval)
            .add("Metal Bombardment", 300, MetalAbilities::bombardment)
            .special("Metal Rod", 120, MetalAbilities::metalRod);

    private MetalAbilities() {}

    private static boolean metalBlast(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        AbilityUtil.sound(level, p.position(), SoundEvents.ANVIL_LAND, 0.6F, 1.6F);
        Shots.shoot(p, 1.3, 30, ParticleTypes.CRIT, (pos, target) -> {
            AbilityUtil.sound(level, pos, SoundEvents.GENERIC_EXPLODE, 0.8F, 1.6F);
            AbilityUtil.fx(level, ParticleTypes.CRIT, pos, 50, 1.0, 0.3);
            AbilityUtil.blast(p, pos, 2.5, 5.0F, 0, 0.3, 0.3);
            Vec3 g = AbilityUtil.ground(level, pos);
            // campo de espinhos de metal ao redor do impacto (sem circulo)
            Shapes.spikes(level, g, E.color, 10, 3.0, 0.3F, 2.0F, 130);
            Scheduler.repeat(12, 10, i -> {
                AbilityUtil.fx(level, ParticleTypes.CRIT, g.add(0, 0.3, 0), 15, 1.5, 0.05);
                for (LivingEntity e : AbilityUtil.around(p, g, 3, 2)) AbilityUtil.hit(p, e, 2.0F);
            });
        });
        return true;
    }

    private static boolean magnetism(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = p.position();
        // MAGNETISM: aneis de ferro contraindo rumo ao centro (puxa tudo), sem circulo
        Fx.make(level, FxEntity.RING, AbilityUtil.ground(level, c).add(0, 1.0, 0), new Vec3(0, 1, 0), E.color, 5.0F, 0.15F, 25, FxEntity.SPIN | FxEntity.PULSE);
        Fx.make(level, FxEntity.RING, AbilityUtil.ground(level, c).add(0, 1.0, 0), new Vec3(0, 1, 0), 0xE8EEF5, 3.0F, 0.1F, 25, FxEntity.SPIN | FxEntity.PULSE);
        AbilityUtil.sound(level, c, SoundEvents.ANVIL_LAND, 1.0F, 0.6F);
        AbilityUtil.ring(level, c, 5, ParticleTypes.ENCHANTED_HIT);
        AbilityUtil.blast(p, c, 5, 5.0F, 0, 0.8, 1.2);
        return true;
    }

    private static boolean spikeUpheaval(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = AbilityUtil.cursor(p, 30);
        AbilityUtil.sound(level, c, SoundEvents.ANVIL_LAND, 1.0F, 0.5F);
        // UM ESPINHO grande de metal saindo do chao no cursor, cercado de estacas menores (wiki: "large spike"), sem circulo
        Vec3 g = AbilityUtil.ground(level, c);
        Shapes.spikes(level, g, E.color, 9, 1.8, 0.42F, 2.6F, 36);
        FxEntity.spawn(level, new FxEntity.Spec(FxEntity.SPIKE).pos(g).dir(new Vec3(0, 1, 0)).color(0xE8EEF5).r(0.9F).h(7.0F)
                .life(40).style(FxEntity.SOLID | FxEntity.RISE).grow(FxEntity.POP));
        AbilityUtil.blast(p, c, 2.5, 6.0F, 0, 1.0, 0);
        return true;
    }

    private static boolean bombardment(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = AbilityUtil.cursor(p, 30);
        // METAL BOMBARDMENT: chuva de projeteis de metal do ceu (barragem), sem circulo
        Shapes.skyRain(level, AbilityUtil.ground(level, c), 0xE8EEF5, 12, 4.5, 0.3F, 16.0F, 12, false);
        Scheduler.repeat(8, 5, i -> {
            Vec3 q = AbilityUtil.randomInDisc(p.getRandom(), c, 5);
            AbilityUtil.line(level, ParticleTypes.CRIT, q.add(0, 12, 0), q, 14);
            AbilityUtil.sound(level, q, SoundEvents.ANVIL_LAND, 0.8F, 0.8F);
            AbilityUtil.fx(level, ParticleTypes.EXPLOSION, q, 2, 0.5, 0);
            AbilityUtil.blast(p, q, 2.2, 5.0F, 0, 0.4, 0.4);
        });
        return true;
    }

    private static boolean metalRod(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = AbilityUtil.cursor(p, 30);
        // METAL ROD: haste de metal cravada no chao no cursor, com esfera eletrica no topo, sem circulo
        FxEntity.spawn(level, new FxEntity.Spec(FxEntity.PILLAR).pos(AbilityUtil.ground(level, c)).dir(new Vec3(0, 1, 0)).color(0xE8EEF5).r(0.22F).h(5.5F).life(70).style(FxEntity.SOLID | FxEntity.RISE).grow(FxEntity.POP));
        Fx.make(level, FxEntity.SPHERE, AbilityUtil.ground(level, c).add(0, 5.6, 0), null, E.color, 0.5F, 0F, 70, FxEntity.PULSE | FxEntity.FLICKER);
        AbilityUtil.column(level, ParticleTypes.ENCHANTED_HIT, c, 5, 6, 0.1);
        for (LivingEntity e : AbilityUtil.around(p, c, 2, 3)) {
            AbilityUtil.stun(e, 60);
            AbilityUtil.hit(p, e, 3.0F);
        }
        return true;
    }
}
