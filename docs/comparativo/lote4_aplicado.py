import re
S='src/main/java/com/elementalawakening/ability/'
IMP='import com.elementalawakening.entity.FxEntity;'
G='AbilityUtil.ground(level, %s)'
def corpo_range(s,m):
    a=s.index(f'private static boolean {m}('); b=s.index('\n    }\n',a)+7; return a,b
def troca_no_golpe(arq,golpe,antigo,novo):
    p=S+arq; s=open(p,encoding='utf-8').read(); a,b=corpo_range(s,golpe); c=s[a:b]
    assert c.count(antigo)==1,f"{arq}.{golpe}: '{antigo[:60]}' aparece {c.count(antigo)}x"
    s=s[:a]+c.replace(antigo,novo,1)+s[b:]
    if IMP not in s: s=s.replace('import com.elementalawakening.element.Element;','import com.elementalawakening.element.Element;\n'+IMP,1)
    open(p,'w',encoding='utf-8').write(s)
F='Fx.make(level, FxEntity.'
UP='new Vec3(0, 1, 0)'
T=[
# REALIDADE (assinatura: esferas caoticas, fendas, singularidade)
('RealityAbilities.java','distortion','AbilityUtil.circle(level, pos, E, 4.4F, 40);', f'// DISTORTION: esfera de distorcao que incha e racha (sem circulo)\n            {F}SPHERE, pos, null, E.color, 2.6F, 0F, 14, FxEntity.EXPAND | FxEntity.FLICKER);\n            Fx.shockwave(level, {G%"pos"}, E.color, 4.4F);'),
('RealityAbilities.java','fracture','AbilityUtil.circle(level, c, E, 3.0F, 100);', f'// FRACTURE: esfera de energia caotica pairando (estoura depois), sem circulo\n        {F}SPHERE, c.add(0, 1.5, 0), null, E.color, 1.1F, 0F, 100, FxEntity.PULSE | FxEntity.FLICKER);\n        {F}RING, c.add(0, 1.5, 0), new Vec3(0.4, 1, 0.2), 0xFFFFFF, 1.6F, 0.05F, 100, FxEntity.SPIN | FxEntity.FLICKER);'),
('RealityAbilities.java','sphereCollapse','AbilityUtil.circle(level, target.position(), E, 3.0F, 60);', f'// SPHERE OF COLLAPSE: o alvo some para um buraco sob ele (funil que o engole), sem circulo\n            {F}FUNNEL, {G%"target.position()"}, {UP}, 0x050010, 2.4F, 3.0F, 60, FxEntity.SPIN | FxEntity.FLICKER);'),
('RealityAbilities.java','traveler','AbilityUtil.circle(level, p.position(), E, 2.8F, 300);', f'// TRAVELER: fendas de teletransporte: dois aneis verticais em volta do corpo, sem circulo\n        {F}RING, p.position().add(0, 1.0, 0), new Vec3(1, 0, 0.3), E.color, 1.3F, 0.06F, 300, FxEntity.SPIN | FxEntity.FLICKER);\n        {F}RING, p.position().add(0, 1.0, 0), new Vec3(0.3, 0, 1), 0xFFFFFF, 1.1F, 0.05F, 300, FxEntity.SPIN | FxEntity.FLICKER);'),
('RealityAbilities.java','collapse','AbilityUtil.circle(level, p.position(), E, 2.4F, 20);', f'// COLLAPSE (saida): o corpo se dobra em uma esfera que se fecha, sem circulo\n        {F}SPHERE, p.position().add(0, 1.0, 0), null, E.color, 1.6F, 0F, 12, FxEntity.SHRINK_PLACEHOLDER);'),
('RealityAbilities.java','collapse','AbilityUtil.circle(level, end, E, 3.6F, 30);', f'// COLLAPSE (chegada): explosao de realidade no destino, sem circulo\n        {F}SPHERE, end.add(0, 1.0, 0), null, E.color, 2.4F, 0F, 12, FxEntity.EXPAND | FxEntity.FLICKER);\n        Fx.shockwave(level, {G%"end"}, E.color, 3.6F);'),
# CELESTIAL (assinatura: astros)
('CelestialAbilities.java','solfire','AbilityUtil.circle(level, p.position(), E, 2.8F, 200);', f'// SOLFIRE: pequeno sol em chamas orbitando o corpo (buff de dano 1.75x), sem circulo\n        {F}SPHERE, p.position().add(0, 1.0, 0), null, 0xFFB347, 0.7F, 0F, 200, FxEntity.PULSE | FxEntity.FLICKER);\n        FxEntity.spawn(level, new FxEntity.Spec(FxEntity.SPHERE).pos(p.position().add(0, 1.0, 0)).color(E.color).r(0.25F).life(200).style(FxEntity.PULSE).orbit(1.3F, 0.3F, 0F));'),
('CelestialAbilities.java','planetThrow','AbilityUtil.circle(level, pos, E, 3.4F, 40);', f'// PLANET THROW: o planeta (esfera) que bate, com anel de Saturno e onda, sem circulo\n            {F}SPHERE, pos, null, E.color, 1.8F, 0F, 20, FxEntity.EXPAND | FxEntity.FLICKER);\n            {F}RING, pos, new Vec3(0.3, 1, 0), 0xFFE9B0, 2.6F, 0.1F, 20, FxEntity.SPIN | FxEntity.EXPAND);\n            Fx.shockwave(level, {G%"pos"}, E.color, 3.4F);'),
('CelestialAbilities.java','lariat','AbilityUtil.circle(level, p.position(), E, 2.4F, 20);', f'// LIGHTSPEED LARIAT: faixa de luz do dash (feixe deitado ao longo da direcao), sem circulo\n        Fx.make(level, FxEntity.BEAM, p.position().add(0, 1.0, 0), AbilityUtil.flat(p.getLookAngle()), E.color, 0.5F, 7.0F, 14, FxEntity.FLICKER);'),
# ESCURIDAO
('DarknessAbilities.java','chains','AbilityUtil.circle(level, c, E, 6.4F, 70);', f'// DARK CHAINS: correntes de trevas: aneis finos girando e estacas negras ao redor, sem circulo\n        Shapes.spikes(level, {G%"c"}, 0x0A0014, 10, 5.5, 0.22F, 2.2F, 70);\n        {F}RING, {G%"c"}.add(0, 1.0, 0), {UP}, E.color, 5.0F, 0.12F, 70, FxEntity.SPIN | FxEntity.FLICKER);'),
('DarknessAbilities.java','imbue','AbilityUtil.circle(level, c, E, 3.4F, 40);', f'// IMBUE: aura de trevas sobe pelo corpo (coluna de funil escuro), sem circulo\n        {F}FUNNEL, {G%"c"}, {UP}, E.color, 1.3F, 3.6F, 40, FxEntity.SPIN | FxEntity.RISE);'),
# TERRA
('EarthAbilities.java','tremor','AbilityUtil.circle(level, c, E, 2.6F, 40);', f'// TREMOR: rochas que saltam do chao ao redor e onda baixa, sem circulo\n        Shapes.spikes(level, {G%"c"}, E.color, 8, 2.4, 0.5F, 1.6F, 30);\n        Fx.shockwave(level, {G%"c"}, E.color, 3.0F);'),
('EarthAbilities.java','stoneskin','AbilityUtil.circle(level, p.position(), E, 2.6F, 60);', f'// STONESKIN: casca de pedra cobrindo o corpo (cupula rochosa), sem circulo\n        FxEntity.spawn(level, new FxEntity.Spec(FxEntity.DOME).pos(p.position()).color(E.color).r(1.5F).life(60).style(FxEntity.SOLID | FxEntity.PULSE).grow(FxEntity.POP));'),
# LUZ
('LightAbilities.java','radiance','AbilityUtil.circle(level, c, E, 8.4F, 310);', f'// STUNNING RADIANCE: sol de luz acima de voce (esfera + raios em leque), sem circulo gigante\n        {F}SPHERE, c.add(0, 7, 0), null, 0xFFFFFF, 1.6F, 0F, 310, FxEntity.PULSE | FxEntity.FLICKER);\n        {F}DOME, {G%"c"}, null, E.color, 8.0F, 0F, 310, FxEntity.PULSE | FxEntity.FLICKER);'),
('LightAbilities.java','blink','AbilityUtil.circle(p.serverLevel(), p.position(), E, 2.0F, 20);', f'// BLINK: raio de luz subindo no ponto de partida, sem circulo\n        Shapes.beamDown(p.serverLevel(), AbilityUtil.ground(p.serverLevel(), p.position()), E.color, 0.4F, 6.0F, 12);'),
# RAIO
('LightningAbilities.java','thunderbolt','AbilityUtil.circle(level, end, E, 5.5F, 90);', f'// THUNDERBOLT: descarga na chegada: esfera eletrica que estoura + onda, aro pequeno no chao\n            AbilityUtil.circle(level, end, E, 2.4F, 90);\n            {F}SPHERE, end.add(0, 1.0, 0), null, E.color, 2.6F, 0F, 12, FxEntity.EXPAND | FxEntity.FLICKER);\n            Fx.shockwave(level, {G%"end"}, E.color, 5.5F);'),
('LightningAbilities.java','cloak','AbilityUtil.circle(level, p.position(), E, 2.6F, 200);', f'// LIGHTNING CLOAK: manto eletrico: aneis girando em volta do corpo e esfera pulsando, sem circulo\n        {F}RING, p.position().add(0, 1.0, 0), new Vec3(0.2, 1, 0.1), E.color, 1.2F, 0.05F, 200, FxEntity.SPIN | FxEntity.FLICKER);\n        {F}RING, p.position().add(0, 1.0, 0), new Vec3(1, 0.2, 0.3), 0xFFFFFF, 1.0F, 0.04F, 200, FxEntity.SPIN | FxEntity.FLICKER);'),
# METAL
('MetalAbilities.java','metalBlast','AbilityUtil.circle(level, g, E, 3.4F, 130); // campo de espinhos', f'// campo de espinhos de metal ao redor do impacto (sem circulo)\n            Shapes.spikes(level, g, E.color, 10, 3.0, 0.3F, 2.0F, 130);'),
('MetalAbilities.java','bombardment','AbilityUtil.circle(level, c, E, 5.4F, 60);', f'// METAL BOMBARDMENT: chuva de projeteis de metal do ceu (barragem), sem circulo\n        Shapes.skyRain(level, {G%"c"}, 0xE8EEF5, 12, 4.5, 0.3F, 16.0F, 12, false);'),
# TEMPO
('TimeAbilities.java','revert','AbilityUtil.circle(level, p.position(), E, 3.0F, 30);', f'// REVERT (em si): anel que gira ao contrario (volta no tempo), sem circulo\n            {F}RING, p.position().add(0, 1.0, 0), {UP}, E.color, 1.4F, 0.08F, 30, FxEntity.SPIN | FxEntity.FLICKER);'),
('TimeAbilities.java','revert','AbilityUtil.circle(level, c, E, 5.4F, 30);', f'// REVERT (explosao atrasada): esfera de tempo crescendo antes de estourar, sem circulo\n            {F}SPHERE, c.add(0, 1.0, 0), null, E.color, 1.2F, 0F, 30, FxEntity.PULSE | FxEntity.FLICKER);'),
('TimeAbilities.java','temporalShift','AbilityUtil.circle(p.serverLevel(), p.position(), E, 2.6F, 100);', f'// TEMPORAL SHIFT: anel de tempo em volta do corpo, sem circulo\n        Fx.make(p.serverLevel(), FxEntity.RING, p.position().add(0, 1.0, 0), {UP}, E.color, 1.2F, 0.06F, 100, FxEntity.SPIN | FxEntity.FLICKER);'),
# AGUA
('WaterAbilities.java','waterBlast','AbilityUtil.circle(level, pos, E, 2.4F, 30);', f'// WATER BLAST: poca/lump de agua no impacto (wiki: "lump of water"), sem circulo\n            Shapes.pool(level, {G%"pos"}, E.color, 2.0F, 40);'),
('WaterAbilities.java','waterBomb','AbilityUtil.circle(level, pos, E, 3.4F, 40);', f'// WATER BOMB: explode em PILAR de agua (wiki), sem circulo\n            Shapes.pillar(level, {G%"pos"}, E.color, 1.2F, 8.0F, 20);'),
# SANGUE
('BloodAbilities.java','sentinels','AbilityUtil.circle(level, c, E, 2.8F, 200);', f'// BLOOD SENTINELS: sentinelas de sangue: estacas ao redor que ficam por 10s, sem circulo\n        Shapes.spikes(level, {G%"c"}, E.color, 6, 2.2, 0.3F, 2.4F, 200);'),
]
falhas=[]; ok=0
for arq,g,ant,novo in T:
    novo=novo.replace('FxEntity.SHRINK_PLACEHOLDER','FxEntity.PULSE | FxEntity.FLICKER')
    try: troca_no_golpe(arq,g,ant,novo); ok+=1
    except AssertionError as e: falhas.append(str(e))
print(f"{ok}/{len(T)} aplicadas")
for f in falhas: print("FALHA:",f)
