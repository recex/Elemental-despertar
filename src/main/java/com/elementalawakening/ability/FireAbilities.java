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

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.SmallFireball;

/** Fogo: Fireball, Eruption, Fire Pulse, Itto Kaso. Cooldowns sao nossos (a wiki nao informa). */
public final class FireAbilities {
    private static final Element ELEMENT = Element.FIRE;

    public static final AbilitySet SET = new AbilitySet()
            .addCharge("Fireball", 30, FireAbilities::fireball)
            .add("Eruption", 120, FireAbilities::eruption)
            .add("Fire Pulse", 200, FireAbilities::firePulse)
            .add("Itto Kaso", 600, FireAbilities::ittoKaso);

    private FireAbilities() {}

    /** Fireball: bola de fogo 3D que voa e explode. MAX CAST (segurar): 4 lasers de fogo convergem no cursor. */
    private static boolean fireball(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        boolean max = Charge.full(p);
        AbilityUtil.sound(level, p.position(), SoundEvents.BLAZE_SHOOT, 1.0F, max ? 0.6F : 1.0F);
        // FIREBALL (carga): bola de fogo crescendo na frente da mao, sem circulo
        Fx.make(level, FxEntity.SPHERE, p.getEyePosition().add(AbilityUtil.flat(p.getLookAngle()).scale(1.2)).add(0, -0.4, 0), null, ELEMENT.color, 0.5F, 0F, 14, FxEntity.PULSE | FxEntity.FLICKER);

        if (!max) {
            Shots.shoot(p, 1.3, 40, ParticleTypes.FLAME, (pos, t) -> {
                AbilityUtil.sound(level, pos, SoundEvents.GENERIC_EXPLODE, 0.9F, 1.2F);
                AbilityUtil.blast(p, pos, 2.4, 6.0F, 0, 0.4, 0.5);
                for (LivingEntity e : AbilityUtil.around(p, pos, 2.4, 3)) e.setSecondsOnFire(3);
            });
            return true;
        }

        Vec3 target = AbilityUtil.cursor(p, 40);
        Vec3 look = p.getLookAngle();
        Vec3 f = AbilityUtil.flat(look);
        Vec3 right = new Vec3(-f.z, 0, f.x);
        Vec3 origin = p.getEyePosition().add(look.scale(0.8));
        double[][] offs = {{1.6, 0.9}, {-1.6, 0.9}, {1.6, -0.6}, {-1.6, -0.6}};
        for (int i = 0; i < 4; i++) {
            final Vec3 start = origin.add(right.scale(offs[i][0])).add(0, offs[i][1], 0);
            Scheduler.run(i * 2, () -> Shots.beamFrom(p, start, target.subtract(start), 45, 0.5, ParticleTypes.FLAME, e -> {
                AbilityUtil.hit(p, e, 5.0F);
                e.setSecondsOnFire(4);
            }));
        }
        Scheduler.run(10, () -> {
            AbilityUtil.sound(level, target, SoundEvents.GENERIC_EXPLODE, 1.5F, 0.7F);
            AbilityUtil.blast(p, target, 4.0, 8.0F, 20, 0.6, 0.8);
            AbilityUtil.circle(level, target, ELEMENT, 5.5F, 50);
        });
        return true;
    }

    /** Eruption: PILAR de fogo que brota no cursor (wiki: "casts a pillar of fire on the cursor"). Sem circulo: so um aviso curto no chao. */
    private static boolean eruption(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = AbilityUtil.cursor(p, 30);
        Vec3 g = AbilityUtil.ground(level, c);
        AbilityUtil.sound(level, c, SoundEvents.BLAZE_SHOOT, 1.5F, 0.6F);
        AbilityUtil.ring(level, g, 2.4, ParticleTypes.FLAME);   // aviso: anel de brasas antes do pilar

        Scheduler.run(10, () -> {
            AbilityUtil.sound(level, g, SoundEvents.GENERIC_EXPLODE, 1.4F, 0.8F);
            Shapes.pillar(level, g, ELEMENT.color, 1.6F, 13.0F, 46);
            Fx.shockwave(level, g, ELEMENT.color, 3.5F);
        });
        Scheduler.repeat(12, 5, i -> {
            for (LivingEntity e : AbilityUtil.around(p, g, 2.5, 7)) {
                AbilityUtil.hit(p, e, 3.0F);
                e.setSecondsOnFire(4);
                AbilityUtil.launch(e, e.getDeltaMovement().x, 0.4, e.getDeltaMovement().z);
            }
        });
        return true;
    }

    /** Fire Pulse: atordoa e, num segundo pulso maior, empurra e fere (wiki). Duas ondas de choque em anel, sem circulo no chao. */
    private static boolean firePulse(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = p.position();
        Vec3 g = AbilityUtil.ground(level, c);
        double radius = 6.0;

        AbilityUtil.sound(level, c, SoundEvents.BLAZE_AMBIENT, 2.0F, 0.5F);
        Fx.shockwave(level, g, ELEMENT.color, 5.0F);            // 1o pulso: onda baixa, atordoa
        for (LivingEntity e : AbilityUtil.around(p, c, radius, 3)) AbilityUtil.stun(e, 25);

        Scheduler.run(20, () -> {                                // 2o pulso: maior, com cupula, empurra
            AbilityUtil.sound(level, c, SoundEvents.GENERIC_EXPLODE, 1.2F, 1.2F);
            Fx.shockwave(level, g, 0xFFE3A0, (float) radius + 1.5F);
            Fx.make(level, FxEntity.DOME, g, null, ELEMENT.color, (float) radius, 0F, 10, FxEntity.EXPAND);
            for (LivingEntity e : AbilityUtil.around(p, c, radius, 3)) {
                AbilityUtil.hit(p, e, 6.0F);
                e.setSecondsOnFire(3);
                Vec3 dir = e.position().subtract(c).multiply(1, 0, 1);
                dir = dir.lengthSqr() < 1.0E-4 ? Vec3.ZERO : dir.normalize();
                AbilityUtil.launch(e, dir.x * 1.2, 0.6, dir.z * 1.2);
            }
        });
        return true;
    }

    /** Itto Kaso: PILAR ENORME que atordoa e acerta 8 vezes (wiki). Dois pilares concentricos, bem maiores que a Eruption. */
    private static boolean ittoKaso(ServerPlayer p) {
        if (!AbilityUtil.payHealth(p, 0.2F)) return false;

        ServerLevel level = p.serverLevel();
        Vec3 c = AbilityUtil.cursor(p, 30);
        Vec3 g = AbilityUtil.ground(level, c);
        double radius = 4.5;

        AbilityUtil.sound(level, c, SoundEvents.GENERIC_EXPLODE, 2.0F, 0.5F);
        for (LivingEntity e : AbilityUtil.around(p, g, radius, 14)) AbilityUtil.stun(e, 45);

        Scheduler.run(8, () -> {
            Shapes.pillar(level, g, ELEMENT.color, 3.6F, 28.0F, 60);
            Shapes.pillar(level, g, 0xFFB347, 2.2F, 32.0F, 60);
            Fx.shockwave(level, g, ELEMENT.color, 8.0F);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, g.x, g.y + 1, g.z, 1, 0, 0, 0, 0);
        });
        Scheduler.repeat(8, 5, i -> {
            for (LivingEntity e : AbilityUtil.around(p, g, radius, 14)) {
                AbilityUtil.hit(p, e, 4.0F);
                e.setSecondsOnFire(5);
            }
        });
        return true;
    }
}
