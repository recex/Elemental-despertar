import json,glob,os,re,collections
def limpo(t):
    t=re.sub(r"\[\[(?:[^\]|]*\|)?([^\]]*)\]\]",r"\1",t); t=re.sub(r"'{2,}","",t)
    t=re.sub(r"<[^>]+>","",t); t=re.sub(r"\{\{[^}]*\}\}","",t); t=re.sub(r"File:[^\n]*","",t); return t
golpes=[]
def add(jogo,elem,nome,desc):
    desc=re.sub(r"\s+"," ",desc).strip(" -:*")
    nome=nome.strip(" *-:\t'\"")
    if 2<=len(nome)<=60 and len(desc)>=15 and not nome.lower().startswith(('category','file','image')):
        golpes.append({"jogo":jogo,"elemento":elem,"golpe":nome,"descricao":desc[:400]})

def tira_links(t):
    t=re.sub(r"\[\[(?:[^\]|]*\|)?([^\]]*)\]\]",r"\1",t); t=re.sub(r"'{2,}","",t); return re.sub(r"<[^>]+>","",t)
def spells_bg(jogo,elem,raw):
    for n in range(1,7):
        m=re.search(rf"\|\s*Spell {n}\s*=\s*([^|\n]+)",raw) if n<6 else re.search(r"\|\s*Ult\s*=\s*([^|\n]+)",raw)
        if not m: continue
        nome=tira_links(m.group(1)).strip()
        tp=re.search(rf"Spell {n} Type\s*=\s*([^|\n]+)",raw)
        de=re.search(rf"Spell {n} Description\s*=\s*([^|\n]+)",raw)
        inf=re.search(rf"Spell {n} Info\s*=\s*([^|]+)",raw)
        desc=" ".join(x for x in [tira_links(de.group(1)) if de else "", tira_links(inf.group(1)) if inf else ""] if x)
        g={"jogo":jogo,"elemento":elem,"golpe":nome,"descricao":re.sub(r"\s+"," ",desc).strip(' "')[:400]}
        if tp: g["tipo_wiki"]=tira_links(tp.group(1)).strip()
        if len(g["descricao"])>=15: golpes.append(g)
def abilities_tpl(jogo,elem,raw):
    for m in re.finditer(r"\{\{\s*Ability\s*\|(.*?)\n\}\}",raw,re.S):
        b=m.group(1)
        nm=re.search(r"Name\s*=\s*(.+)",b); de=re.search(r"Description\s*=\s*(.+)",b)
        if nm and de:
            g={"jogo":jogo,"elemento":elem,"golpe":tira_links(nm.group(1)).strip(),"descricao":tira_links(de.group(1)).strip()[:400]}
            for k in("Damage","Cooldown","Properties"):
                x=re.search(k+r"\s*=\s*(.+)",b)
                if x: g[k.lower()]=x.group(1).strip()
            golpes.append(g)

for jogo in sorted(os.listdir('dados')):
    if not os.path.isdir(f'dados/{jogo}'): continue
    for arq in glob.glob(f'dados/{jogo}/*.json'):
        d=json.load(open(arq)); elem=d['title']; raw=d['wikitext']; t=limpo(raw)
        if jogo in('elemental-awakening','elemental-grind-game'):
            # "* Nome: Regular Cast: descricao"  /  "*Nome - descricao"
            for m in re.finditer(r"^\*+\s*\[?\[?([A-Z][^:\n\-–]{1,50}?)\s*[:\-–]\s*(.{15,})$",t,re.M):
                add(jogo,elem,m.group(1),m.group(2))
        elif jogo=='elemental-battlegrounds':
            spells_bg(jogo,elem,raw)
            continue
        elif jogo=='elemental-magic-arena':
            abilities_tpl(jogo,elem,raw)
            continue
        elif jogo=='__nunca__':
            # secao Spells: "Nome ... descricao" em linhas ou tabelas
            for m in re.finditer(r"^\|?-?\s*'*([A-Z][A-Za-z' ]{2,35})'*\s*\n+\s*\|?\s*(The user[^\n]{15,})",t,re.M):
                add(jogo,elem,m.group(1),m.group(2))
            for m in re.finditer(r"^\*+\s*'*([A-Z][A-Za-z' ]{2,35}?)'*\s*[:\-–]\s*(.{15,})$",t,re.M):
                add(jogo,elem,m.group(1),m.group(2))
        else:
            for m in re.finditer(r"^\*+\s*'*([A-Z][A-Za-z' ]{2,40}?)'*\s*[:\-–]\s*(.{15,})$",t,re.M):
                add(jogo,elem,m.group(1),m.group(2))
json.dump(golpes,open('dados/golpes.json','w'),ensure_ascii=False,indent=1)
c=collections.Counter(g['jogo'] for g in golpes); e=collections.defaultdict(set)
for g in golpes: e[g['jogo']].add(g['elemento'])
print(f"{'jogo':28} {'golpes':>7} {'elementos':>10}")
for j in sorted(c,key=lambda x:-c[x]): print(f"{j:28} {c[j]:7d} {len(e[j]):10d}")
print("TOTAL",len(golpes))
