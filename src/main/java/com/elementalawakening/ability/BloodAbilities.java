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

/** Sangue: Transfusion, Plague, Blood Barrier, Blood Manipulation + especial Blood Sentinels (R). */
public final class BloodAbilities {
    private static final Element E = Element.BLOOD;

    public static final AbilitySet SET = new AbilitySet()
            .add("Transfusion", 80, BloodAbilities::transfusion)
            .add("Plague", 240, BloodAbilities::plague)
            .add("Blood Barrier", 300, BloodAbilities::barrier)
            .add("Blood Manipulation", 200, BloodAbilities::manipulation)
            .special("Blood Sentinels", 400, BloodAbilities::sentinels);

    private BloodAbilities() {}

    private static boolean transfusion(ServerPlayer p) {
        LivingEntity t = AbilityUtil.targetEntity(p, 12);
        if (t == null) {
            AbilityUtil.actionbar(p, "Mire em um alvo.");
            return false;
        }
        ServerLevel level = p.serverLevel();
        AbilityUtil.hit(p, t, 5.0F);
        p.heal(p.getMaxHealth() * 0.1F);
        AbilityUtil.line(level, AbilityUtil.BLOOD_DUST, t.position().add(0, 1, 0), p.position().add(0, 1, 0), 16);
        // TRANSFUSION: esferas de sangue sugadas do alvo para voce, sem circulo
        Fx.make(level, FxEntity.SPHERE, t.position().add(0, 1.0, 0), null, E.color, 0.7F, 0F, 14, FxEntity.PULSE | FxEntity.FLICKER);
        Fx.make(level, FxEntity.SPHERE, p.position().add(0, 1.2, 0), null, E.color, 0.5F, 0F, 14, FxEntity.PULSE);
        return true;
    }

    private static boolean plague(ServerPlayer p) {
        if (!AbilityUtil.payHealth(p, 0.05F)) return false;
        ServerLevel level = p.serverLevel();
        Vec3 c = AbilityUtil.cursor(p, 30);
        // PLAGUE: POCA de sangue no chao por 16s (wiki: "puddle of blood"); circulo so como aro fino
        AbilityUtil.circle(level, c, E, 1.8F, 330);
        Shapes.pool(level, AbilityUtil.ground(level, c), E.color, 3.2F, 330);
        Scheduler.repeat(16, 20, i -> {
            AbilityUtil.fx(level, AbilityUtil.BLOOD_DUST, c.add(0, 0.3, 0), 40, 1.6, 0.02);
            for (LivingEntity e : AbilityUtil.around(p, c, 3, 3)) {
                AbilityUtil.hit(p, e, 1.0F);
                AbilityUtil.stun(e, 10);
                Buffs.set(e, "plague", 100); // recebe 1.25x de dano por 5s
            }
        });
        return true;
    }

    private static boolean barrier(ServerPlayer p) {
        if (!AbilityUtil.payHealth(p, 0.10F)) return false;
        ServerLevel level = p.serverLevel();
        Buffs.set(p, "barrier", 80); // 4s sem receber dano
        // BLOOD BARRIER: bolha de sangue envolvendo voce por 4s (cupula + esfera pulsando), sem circulo
        Fx.make(level, FxEntity.DOME, p.position(), null, E.color, 1.8F, 0F, 80, FxEntity.PULSE | FxEntity.FLICKER);
        Fx.make(level, FxEntity.SPHERE, p.position().add(0, 1.0, 0), null, E.color, 1.5F, 0F, 80, FxEntity.PULSE | FxEntity.FLICKER);
        Scheduler.repeat(4, 20, i -> {
            if (p.isAlive()) AbilityUtil.ring(level, p.position(), 1.2, AbilityUtil.BLOOD_DUST);
        });
        return true;
    }

    private static boolean manipulation(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = p.position();
        // BLOOD MANIPULATION: estacas de sangue brotando em volta (wiki: tracking projectiles), sem circulo
        Shapes.spikes(level, AbilityUtil.ground(level, c), E.color, 14, 8.0, 0.4F, 2.8F, 36);
        Fx.shockwave(level, AbilityUtil.ground(level, c), E.color, 9.0F);
        for (LivingEntity e : AbilityUtil.around(p, c, 9, 4)) {
            AbilityUtil.hit(p, e, Buffs.active(e, "plague") ? 8.0F : 4.0F);
            p.heal(p.getMaxHealth() * 0.05F);
            AbilityUtil.line(level, AbilityUtil.BLOOD_DUST, e.position().add(0, 1, 0), p.position().add(0, 1, 0), 14);
        }
        AbilityUtil.ring(level, c, 9, AbilityUtil.BLOOD_DUST);
        return true;
    }

    private static boolean sentinels(ServerPlayer p) {
        if (!AbilityUtil.payHealth(p, 0.15F)) return false;
        ServerLevel level = p.serverLevel();
        Vec3 c = AbilityUtil.cursor(p, 30);
        Vec3 orb = c.add(0, 1.5, 0);
        // BLOOD SENTINELS: sentinelas de sangue: estacas ao redor que ficam por 10s, sem circulo
        Shapes.spikes(level, AbilityUtil.ground(level, c), E.color, 6, 2.2, 0.3F, 2.4F, 200);
        Scheduler.repeat(13, 15, i -> {
            AbilityUtil.fx(level, AbilityUtil.BLOOD_DUST, orb, 20, 0.3, 0.02);
            List<LivingEntity> list = AbilityUtil.around(p, c, 8, 6);
            if (!list.isEmpty()) {
                LivingEntity t = list.get(0);
                AbilityUtil.line(level, AbilityUtil.BLOOD_DUST, orb, t.position().add(0, 1, 0), 12);
                AbilityUtil.hit(p, t, 2.5F);
            }
        });
        return true;
    }
}
