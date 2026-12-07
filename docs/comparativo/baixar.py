import json, sys, os, time, urllib.request, urllib.parse
from concurrent.futures import ThreadPoolExecutor
UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/154 Safari/537.36"
WIKIS = {
 "elemental-awakening": "elemental-awakening",
 "elemental-battlegrounds": "roblox-elemental-battlegrounds",
 "elemental-grind-game": "roblox-elemental-grind-game-wiki",
 "elemental-magic-arena": "elemental-magic-arena",
 "elemental-powers-tycoon": "elemental-powers-tycoon",
 "elemental-powers": "elemental-powers",
 "elemental-dungeons": "elemental-dungeons-roblox",
 "sorcerer-fighting-simulator": "sorcerer-fighting-simulator",
}
def get(url):
    for t in range(3):
        try:
            return json.load(urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=25))
        except Exception as e:
            time.sleep(1.5)
    return None
def listar(sub, limite=500):
    paginas, cont = [], None
    while len(paginas) < limite:
        u = f"https://{sub}.fandom.com/api.php?action=query&list=allpages&aplimit=500&apfilterredir=nonredirects&format=json"
        if cont: u += "&apcontinue=" + urllib.parse.quote(cont)
        d = get(u)
        if not d: break
        paginas += [p["title"] for p in d["query"]["allpages"]]
        cont = d.get("continue", {}).get("apcontinue")
        if not cont: break
    return paginas[:limite]
def baixar(args):
    sub, titulo, pasta = args
    arq = os.path.join(pasta, urllib.parse.quote(titulo, safe="") + ".json")
    if os.path.exists(arq) and os.path.getsize(arq) > 50: return 1
    d = get(f"https://{sub}.fandom.com/api.php?action=parse&page={urllib.parse.quote(titulo)}&prop=wikitext&format=json&redirects=1")
    if d and "parse" in d:
        json.dump({"title": titulo, "wikitext": d["parse"]["wikitext"]["*"]}, open(arq, "w"), ensure_ascii=False)
        return 1
    return 0
resumo = {}
for jogo, sub in WIKIS.items():
    pasta = os.path.join("dados", jogo); os.makedirs(pasta, exist_ok=True)
    ts = listar(sub)
    with ThreadPoolExecutor(8) as ex:
        ok = sum(ex.map(baixar, [(sub, t, pasta) for t in ts]))
    resumo[jogo] = {"paginas_listadas": len(ts), "baixadas": ok}
    print(f"{jogo:26} listadas={len(ts):4} baixadas={ok:4}", flush=True)
json.dump(resumo, open("dados/resumo.json", "w"), indent=2)
