package com.elementalawakening.ability;

import com.elementalawakening.element.Element;
import com.elementalawakening.entity.FxEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Fio (marionete): o elemento do CONTROLE. Nenhum outro elemento prende e arrasta o alvo; aqui cada golpe
 * amarra, puxa ou move quem for atingido. Visual: fios finos (feixes), cruz de controle no alto, redes no chao.
 *
 * Puppet String, Stitch Web, Marionette, Thread Snap + especial Loom of Fate.
 * Todos so atingem alvos permitidos (AbilityUtil.canTarget), entao respeitam o PvP desligado.
 */
public final class ThreadAbilities {
    private static final Element E = Element.THREAD;
    private static final int PALE = 0xFFD6E4;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    public static final AbilitySet SET = new AbilitySet()
            .add("Puppet String", 120, ThreadAbilities::puppetString)
            .add("Stitch Web", 220, ThreadAbilities::stitchWeb)
            .add("Marionette", 320, ThreadAbilities::marionette)
            .add("Thread Snap", 260, ThreadAbilities::threadSnap)
            .special("Loom of Fate", 900, ThreadAbilities::loom);

    private ThreadAbilities() {}

    /** Um fio fino e reto entre dois pontos (feixe), para "amarrar" visualmente. */
    private static void strand(ServerLevel level, Vec3 a, Vec3 b, int life) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.2) return;
        Fx.make(level, FxEntity.BEAM, a, d.normalize(), E.color, 0.05F, (float) len, life, FxEntity.FLICKER);
        Fx.make(level, FxEntity.BEAM, a, d.normalize(), PALE, 0.02F, (float) len, life, 0);
    }

    /** Cruz de controle (o "pau" da marionete) pairando acima de uma cabeca: haste + travessa + fios descendo. */
    private static void controlBar(ServerLevel level, Vec3 head, int life) {
        Vec3 top = head.add(0, 2.4, 0);
        FxEntity.spawn(level, new FxEntity.Spec(FxEntity.BEAM).pos(top.add(-0.8, 0, 0)).dir(new Vec3(1, 0, 0)).color(PALE).r(0.05F)
                .h(1.6F).life(life).style(FxEntity.FLICKER));
        FxEntity.spawn(level, new FxEntity.Spec(FxEntity.BEAM).pos(top.add(0, -0.4, 0)).dir(UP).color(PALE).r(0.05F)
                .h(0.9F).life(life).style(FxEntity.FLICKER));
        for (int k = -1; k <= 1; k++) strand(level, top.add(k * 0.7, 0, 0), head.add(k * 0.25, 0.6, 0), life);
    }

    /** Fio que prende o alvo mirado e o ARRASTA ate voce. */
    private static boolean puppetString(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        LivingEntity t = AbilityUtil.targetEntity(p, 28);
        if (t == null) {
            AbilityUtil.actionbar(p, "Sem alvo na mira.");
            return false;
        }
        Vec3 from = p.getEyePosition().add(0, -0.3, 0);
        AbilityUtil.sound(level, p.position(), SoundEvents.CROSSBOW_SHOOT, 1.0F, 1.6F);
        strand(level, from, t.position().add(0, 1.0, 0), 14);
        Fx.make(level, FxEntity.SPHERE, t.position().add(0, 1.0, 0), null, E.color, 0.5F, 0F, 14, FxEntity.PULSE | FxEntity.FLICKER);
        AbilityUtil.hit(p, t, 4.0F);
        AbilityUtil.stun(t, 20);
        // puxa em 3 trancos, o fio acompanha o alvo
        Scheduler.repeat(3, 4, i -> {
            if (!t.isAlive()) return;
            AbilityUtil.pull(t, p.position().add(0, 0.5, 0), 0.9);
            strand(level, p.getEyePosition().add(0, -0.3, 0), t.position().add(0, 1.0, 0), 5);
        });
        return true;
    }

    /** Rede de fios costurada no chao: estacas finas em grade + lentidao em quem pisa. */
    private static boolean stitchWeb(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = AbilityUtil.cursor(p, 30);
        Vec3 g = AbilityUtil.ground(level, c);
        double radius = 4.5;
        AbilityUtil.sound(level, c, SoundEvents.SPIDER_AMBIENT, 1.2F, 0.6F);
        // grade: 3 fios cruzando em X no chao + aneis concentricos baixos
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(k * 30);
            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)).scale(radius);
            strand(level, g.subtract(d).add(0, 0.15, 0), g.add(d).add(0, 0.15, 0), 160);
        }
        for (double r = 1.5; r <= radius; r += 1.5) {
            Fx.make(level, FxEntity.RING, g.add(0, 0.15, 0), UP, E.color, (float) r, 0.04F, 160, FxEntity.FLICKER);
        }
        Shapes.spikes(level, g, PALE, 10, radius, 0.12F, 1.1F, 160);
        Scheduler.repeat(16, 10, i -> {
            for (LivingEntity e : AbilityUtil.around(p, g, radius, 3)) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4, false, false));
                if (i % 4 == 0) AbilityUtil.hit(p, e, 1.5F);
            }
        });
        return true;
    }

    /** Assume o controle do alvo mirado: por 3s ele e empurrado para onde VOCE olha. */
    private static boolean marionette(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        LivingEntity t = AbilityUtil.targetEntity(p, 26);
        if (t == null) {
            AbilityUtil.actionbar(p, "Sem alvo na mira.");
            return false;
        }
        AbilityUtil.sound(level, t.position(), SoundEvents.EVOKER_CAST_SPELL, 1.2F, 1.4F);
        controlBar(level, t.position(), 60);
        Scheduler.repeat(12, 5, i -> {
            if (!t.isAlive() || !p.isAlive()) return;
            Vec3 look = AbilityUtil.flat(p.getLookAngle());
            AbilityUtil.launch(t, look.x * 0.55, t.onGround() ? 0.12 : t.getDeltaMovement().y, look.z * 0.55);
            AbilityUtil.stun(t, 8);
            if (i % 3 == 0) strand(level, t.position().add(0, 3.0, 0), t.position().add(0, 1.0, 0), 6);
        });
        return true;
    }

    /** Estala todos os fios: quem esta na frente, em arco, e lancado para cima e para tras. */
    private static boolean threadSnap(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = p.position();
        Vec3 look = AbilityUtil.flat(p.getLookAngle());
        AbilityUtil.sound(level, c, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6F, 2.0F);
        // leque de fios que se abre e estala
        for (int k = -3; k <= 3; k++) {
            double a = Math.atan2(look.z, look.x) + Math.toRadians(k * 14);
            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)).scale(7.0);
            strand(level, c.add(0, 1.0, 0), c.add(d).add(0, 1.0, 0), 10);
        }
        Fx.shockwave(level, AbilityUtil.ground(level, c), E.color, 6.0F);
        List<LivingEntity> hit = AbilityUtil.cone(p, 7.5, 0.55);
        for (LivingEntity e : hit) {
            AbilityUtil.hit(p, e, 7.0F);
            AbilityUtil.launch(e, look.x * 1.1, 0.9, look.z * 1.1);
        }
        return true;
    }

    /** ULT: tece uma cupula de fios sobre a area; todos sao puxados para o centro e presos. */
    private static boolean loom(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = AbilityUtil.cursor(p, 30);
        Vec3 g = AbilityUtil.ground(level, c);
        double radius = 7.0;
        AbilityUtil.sound(level, c, SoundEvents.ENDER_DRAGON_GROWL, 0.7F, 1.6F);
        // cupula de fios: meridianos (feixes do chao ao topo) + um anel girando no alto
        Vec3 apex = g.add(0, radius * 0.9, 0);
        for (int k = 0; k < 12; k++) {
            double a = Math.toRadians(k * 30);
            strand(level, g.add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius), apex, 120);
        }
        Fx.make(level, FxEntity.DOME, g, null, E.color, (float) radius, 0F, 120, FxEntity.PULSE | FxEntity.FLICKER);
        Fx.make(level, FxEntity.RING, g.add(0, radius * 0.55, 0), UP, PALE, (float) radius * 0.55F, 0.05F, 120, FxEntity.SPIN);
        Fx.make(level, FxEntity.SPHERE, apex, null, PALE, 0.7F, 0F, 120, FxEntity.PULSE | FxEntity.FLICKER);
        Scheduler.repeat(12, 10, i -> {
            for (LivingEntity e : AbilityUtil.around(p, g, radius, radius)) {
                AbilityUtil.pull(e, g.add(0, 1.0, 0), 0.7);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 3, false, false));
                AbilityUtil.hit(p, e, 2.5F);
                strand(level, apex, e.position().add(0, 1.0, 0), 8);
            }
        });
        Scheduler.run(120, () -> {
            AbilityUtil.sound(level, c, SoundEvents.GENERIC_EXPLODE, 1.4F, 1.4F);
            Fx.shockwave(level, g, E.color, (float) radius);
            AbilityUtil.blast(p, g, radius * 0.7, 10.0F, 30, 0.6, 0.8);
        });
        return true;
    }
}
