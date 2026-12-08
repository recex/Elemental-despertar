import json,re,collections
g=json.load(open('dados/golpes.json'))
# descarta o que nao e golpe (ruido medido na amostragem)
RUIDO=('Update Notes','Variants','NPC(s)','Technology','Magics','Music')
JOGOS_OK={'elemental-awakening','elemental-grind-game','elemental-battlegrounds','elemental-magic-arena','sorcerer-fighting-simulator'}
golpes=[x for x in g if x['jogo'] in JOGOS_OK and x['elemento'] not in RUIDO
        and not re.search(r'(exp on use|Stonebank|^Range$|^Attack Speed$)',x['golpe']+x['descricao'][:40]) or (x['jogo'] in JOGOS_OK and x['jogo']!='sorcerer-fighting-simulator' and x['elemento'] not in RUIDO)]
# regras: (forma, regex) na ordem de prioridade; a primeira que casar vence
REGRAS=[
 ('buraco_negro_zona_gravidade', r'singularity|black hole|gravity|pull(s|ing)? (all |enemies|everything|towards)|brings enemies|vortex|suck'),
 ('tornado_redemoinho',          r'tornado|cyclone|whirlwind|twister|spin(s|ning)? (around|rapidly)|hurricane'),
 ('pilar_coluna',                r'pillar|column|beam of light (from|down)|erupt(s|ion)?|geyser|fountain|from the (ground|sky)'),
 ('espinho_estaca_lanca',        r'spike|spear|stalag|impal|thorn|lance|javelin'),
 ('parede_barreira',             r'wall|barrier|dome|shield|barricade|fortress|bunker'),
 ('raio_laser_feixe',            r'laser|beam|ray\b|lightning bolt|continuous (stream|beam)|stream of'),
 ('chuva_barragem_multiplos',    r'rain|barrage|volley|shower|meteor|bombard|swarm|several|multiple|\d+ (projectiles|knives|bullets|orbs|spears|balls)|numerous'),
 ('nuvem_zona_dano_continuo',    r'cloud|mist|fog|steam|zone|puddle|pool|field|aura|area (that|of)|lingering|over time|damage over'),
 ('dash_teleporte_movimento',    r'dash|teleport|blink|rush|leap|fly|flight|phase|speed|sprint|slide|step|surf|warp|propel'),
 ('buff_cura_transformacao',     r'heal|regenerat|buff|empower|transform|cloak|armor|increas(e|es|ing) (your|the user|damage|speed)|enhanc|restore|life ?steal|invisib'),
 ('corte_lamina_espada',         r'sword|blade|slash|cut|scythe|axe|knife|dagger|claw'),
 ('explosao_em_area',            r'explo|burst|blast|shockwave|nova|pulse|detonat|slam|smash|crater|knock(s|ing)? (back|away)'),
 ('projetil_unico',              r'projectile|fireball|bolt|orb|sphere|bomb|shot|throw|hurl|launch|fire(s)? a'),
]
def sem_custo(t):
    t=re.sub(r'(costs?|consumes?|cost)\s+[\d,]+\s*(shards?|mana|diamonds?|exp|robux|gems?)[^.|]*','',t,flags=re.I)
    t=re.sub(r'\(?(gains?|gives?) \d+ exp[^)]*\)?','',t,flags=re.I)
    t=re.sub(r'\b\d+\s*(shards?|mana)\b','',t,flags=re.I)
    return t
def forma(x):
    if x.get('tipo_wiki'):
        base={'Projectile':'projetil_unico','Multi Projectile':'chuva_barragem_multiplos','AoE':'explosao_em_area','Transportation':'dash_teleporte_movimento',
              'Shielding':'parede_barreira','Healing':'buff_cura_transformacao','Body Transformation':'buff_cura_transformacao'}.get(x['tipo_wiki'])
        # refina com a descricao quando for mais especifico (pilar, tornado, buraco negro...)
        t=sem_custo(x['golpe']+' '+x['descricao']).lower()
        for nome,rx in REGRAS[:5]:
            if re.search(rx,t): return nome
        if base: return base
    t=sem_custo(x['golpe']+' '+x['descricao']).lower()
    for nome,rx in REGRAS:
        if re.search(rx,t): return nome
    return 'outro'
for x in golpes: x['forma']=forma(x)
json.dump(golpes,open('dados/golpes_classificados.json','w'),ensure_ascii=False,indent=1)
print("golpes validos:",len(golpes))
tot=collections.Counter(x['forma'] for x in golpes)
print("\nforma -> quantos golpes (total, 5 jogos):")
for f,n in tot.most_common(): print(f"  {n:4d}  {f}")
print("\npor jogo:", dict(collections.Counter(x['jogo'] for x in golpes)))
