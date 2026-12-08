import re,glob,os,json,collections,sys
S='src/main/java/com/elementalawakening/ability'
def formula(c):
    f=[]
    if re.search(r'AbilityUtil\.circle\(',c): f.append('circulo')
    if re.search(r'AbilityUtil\.blast\(',c): f.append('explosao')
    if re.search(r'Shots\.shoot\(',c): f.append('projetil')
    if re.search(r'Shots\.beam',c): f.append('raio')
    m=re.findall(r'Shapes\.(\w+)\(',c)+['fx_'+x.lower() for x in re.findall(r'FxEntity\.(SPHERE|PILLAR|SPIKE|BEAM|RING|DOME|FUNNEL|DISC|BOX|ROCK)\b',c)]
    if re.search(r'Fx\.make\(|FxEntity\.',c) or m: f.append('forma3D'+(':'+'/'.join(sorted(set(m))) if m else ''))
    if re.search(r'Fx\.signature\(|Fx\.impact\(|Fx\.shockwave\(',c): f.append('fx_pronto')
    if re.search(r'Scheduler\.(run|repeat)',c): f.append('agendado')
    return tuple(f) or ('so_buff_ou_efeito',)
res=[]
for arq in sorted(glob.glob(S+'/*Abilities.java')):
    el=os.path.basename(arq)[:-14]; s=open(arq,encoding='utf-8').read()
    for nome,corpo in re.findall(r'private static boolean (\w+)\(ServerPlayer \w+\) \{(.*?)\n    \}\n',s,re.S):
        res.append({'elemento':el,'golpe':nome,'formula':'+'.join(formula(corpo)),'linhas':corpo.count('\n')})
por=collections.defaultdict(set)
for r in res: por[r['formula']].add(r['elemento'])
rep=sum(1 for r in res if len(por[r['formula']])>1)
formas3d=sum(1 for r in res if 'forma3D' in r['formula'])
sem_circ=sum(1 for r in res if 'circulo' not in r['formula'])
saida={'total_golpes':len(res),'golpes_cuja_formula_existe_em_2+_elementos':rep,'percentual_repetido':round(100*rep/len(res),1),
       'golpes_com_forma3D':formas3d,'golpes_sem_circulo':sem_circ,'formulas_distintas':len(por),
       'ranking_formulas':[{'formula':f,'golpes':sum(1 for r in res if r['formula']==f),'elementos':len(e)} for f,e in sorted(por.items(),key=lambda kv:-sum(1 for r in res if r['formula']==kv[0]))],
       'golpes':res}
json.dump(saida,open(sys.argv[1],'w'),ensure_ascii=False,indent=1)
print(f"total de golpes: {len(res)} em {len({r['elemento'] for r in res})} elementos")
print(f"golpes cuja formula visual se repete em outro elemento: {rep} ({saida['percentual_repetido']}%)")
print(f"golpes com forma 3D propria: {formas3d} | golpes SEM circulo: {sem_circ} | formulas distintas: {len(por)}")
for r in saida['ranking_formulas'][:6]: print(f"   {r['golpes']:3d} golpes em {r['elementos']:2d} elementos  {r['formula']}")
