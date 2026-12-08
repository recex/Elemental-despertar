package com.elementalawakening.ability;

import com.elementalawakening.entity.FxEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Formas de golpe reutilizaveis, uma por "assinatura" que os jogos de elementos do Roblox usam (ver
 * docs/comparativo/COMPARATIVO.md): pilar, espinhos saindo do chao, parede, tornado, buraco negro,
 * chuva do ceu, lamina, nuvem/poca. Cada golpe escolhe a sua em vez de todos repetirem circulo + explosao.
 * Tudo e FxEntity (formas 3D sem textura, ja ligadas ao shader de energia).
 */
public final class Shapes {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private Shapes() {}

    private static Vec3 ring(Vec3 c, double r, double angDeg, double y) {
        double a = Math.toRadians(angDeg);
        return c.add(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    /** Pilar grosso que brota do chao, com nucleo fino mais claro e cupula na base. */
    public static void pillar(ServerLevel l, Vec3 g, int color, float radius, float height, int life) {
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.PILLAR).pos(g).color(color).r(radius).h(height).life(life)
                .style(FxEntity.RISE | FxEntity.FLICKER).grow(FxEntity.POP));
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.PILLAR).pos(g).color(0xFFFFFF).r(radius * 0.4F).h(height * 1.05F)
                .life(life).grow(FxEntity.POP));
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.DOME).pos(g).color(color).r(radius * 1.6F).life(Math.max(8, life / 3))
                .style(FxEntity.EXPAND).grow(FxEntity.POP));
    }

    /** Espinhos saindo do chao em leque, cada um inclinado para fora e com atraso proprio (efeito "estoura em onda"). */
    public static void spikes(ServerLevel l, Vec3 g, int color, int count, double reach, float radius, float height, int life) {
        for (int i = 0; i < count; i++) {
            double ang = i * (360.0 / count) + (i % 2) * 7;
            double r = reach * (0.35 + 0.65 * ((i * 37) % 100) / 100.0);
            Vec3 p = ring(g, r, ang, 0);
            Vec3 lean = new Vec3(Math.cos(Math.toRadians(ang)) * 0.35, 1, Math.sin(Math.toRadians(ang)) * 0.35);
            FxEntity.spawn(l, new FxEntity.Spec(FxEntity.SPIKE).pos(p).dir(lean).color(color).r(radius)
                    .h(height * (0.7F + 0.6F * ((i * 53) % 100) / 100F)).life(life).delay(i % 5 * 2).grow(FxEntity.POP));
        }
    }

    /** Parede: fileira de blocos/rochas lado a lado, perpendicular a direcao 'dir', que sobe do chao. */
    public static void wall(ServerLevel l, Vec3 g, Vec3 dir, int color, int segments, float segW, float height, int life) {
        Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize();
        for (int i = 0; i < segments; i++) {
            double off = (i - (segments - 1) / 2.0) * segW * 1.9;
            Vec3 p = g.add(side.scale(off));
            FxEntity.spawn(l, new FxEntity.Spec(FxEntity.BOX).pos(p).dir(UP).color(color).r(segW).h(height * (0.85F + 0.3F * (i % 3) / 2F))
                    .life(life).delay(Math.abs(i - segments / 2)).style(FxEntity.SOLID | FxEntity.RISE).grow(FxEntity.POP));
        }
    }

    /** Tornado: funis empilhados girando em velocidades diferentes, mais detritos orbitando. */
    public static void tornado(ServerLevel l, Vec3 g, int color, float radius, float height, int life) {
        for (int k = 0; k < 3; k++) {
            float s = 1.0F - k * 0.25F;
            FxEntity.spawn(l, new FxEntity.Spec(FxEntity.FUNNEL).pos(g.add(0, k * height * 0.12, 0)).color(k == 1 ? 0xFFFFFF : color)
                    .r(radius * s).h(height * s).life(life).style(FxEntity.SPIN | FxEntity.FLICKER).spin(18F + k * 11F).grow(FxEntity.SLOW));
        }
        for (int i = 0; i < 8; i++) {
            FxEntity.spawn(l, new FxEntity.Spec(FxEntity.ROCK).pos(g.add(0, 0.5 + i * height / 9, 0)).color(color).r(0.22F).life(life)
                    .style(FxEntity.SOLID | FxEntity.SPIN).orbit(radius * (0.5F + 0.07F * i), 0.28F + 0.03F * i, i * 45F));
        }
    }

    /** Buraco negro: esfera escura no centro, disco de acrecao girando e anel que se contrai (puxa para dentro). */
    public static void blackHole(ServerLevel l, Vec3 c, int color, float radius, int life) {
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.SPHERE).pos(c).color(0x050010).r(radius * 0.45F).life(life)
                .style(FxEntity.SOLID | FxEntity.PULSE).grow(FxEntity.POP));
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.DISC).pos(c).dir(new Vec3(0.2, 1, 0.1)).color(color).r(radius).h(radius * 0.4F)
                .life(life).style(FxEntity.SPIN | FxEntity.FLICKER).spin(24F));
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.RING).pos(c).dir(UP).color(0xFFFFFF).r(radius * 1.5F).h(0.1F).life(life)
                .style(FxEntity.SPIN).spin(-30F));
    }

    /** Chuva do ceu: varias lancas/meteoros caindo em pontos espalhados, cada um com atraso e inclinacao. */
    public static void skyRain(ServerLevel l, Vec3 g, int color, int count, double spread, float size, float fromHeight, int fallTicks, boolean spear) {
        for (int i = 0; i < count; i++) {
            double ang = i * 137.5;                              // espalha sem repetir padrao
            double r = spread * Math.sqrt((i + 0.5) / count);
            Vec3 target = ring(g, r, ang, 0);
            Vec3 start = target.add(0.6 * (i % 3 - 1), fromHeight, 0.6 * (i % 2 - 0.5));
            FxEntity.spawn(l, new FxEntity.Spec(spear ? FxEntity.SPIKE : FxEntity.SPHERE).pos(start).color(color).r(size)
                    .h(spear ? size * 7F : 0F).dir(target.subtract(start)).life(fallTicks).delay(i * 2)
                    .vel(0, -fromHeight / fallTicks, 0).style(spear ? 0 : FxEntity.FLICKER).grow(FxEntity.POP));
        }
    }

    /** Laser vertical: feixe fino e comprido, com esfera de carga na ponta (usado por luz, metal, eclipse). */
    public static void beamDown(ServerLevel l, Vec3 g, int color, float width, float height, int life) {
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.BEAM).pos(g).dir(UP).color(color).r(width).h(height).life(life)
                .style(FxEntity.FLICKER).grow(FxEntity.POP));
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.BEAM).pos(g).dir(UP).color(0xFFFFFF).r(width * 0.35F).h(height).life(life)
                .grow(FxEntity.POP));
    }

    /** Poca/nuvem que fica no chao: disco baixo e achatado, pulsando (sangue, agua, veneno). */
    public static void pool(ServerLevel l, Vec3 g, int color, float radius, int life) {
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.DISC).pos(g.add(0, 0.05, 0)).dir(UP).color(color).r(radius).h(0F).life(life)
                .style(FxEntity.PULSE).grow(FxEntity.SLOW));
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.DOME).pos(g).color(color).r(radius * 0.8F).life(life)
                .style(FxEntity.PULSE | FxEntity.FLICKER).grow(FxEntity.SLOW));
    }

    /** Lamina gigante que corta em arco: faixa fina que varre o angulo (espada de luz, de sangue, de agua). */
    public static void blade(ServerLevel l, Vec3 from, Vec3 dir, int color, float length, int life) {
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.BEAM).pos(from).dir(dir).color(color).r(0.35F).h(length).life(life)
                .style(FxEntity.FLICKER).grow(FxEntity.POP));
        FxEntity.spawn(l, new FxEntity.Spec(FxEntity.BEAM).pos(from).dir(dir).color(0xFFFFFF).r(0.12F).h(length).life(life)
                .grow(FxEntity.POP));
    }
}
