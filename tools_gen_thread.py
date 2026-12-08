"""Gera as 4 texturas do circulo do elemento FIO (thread): outer, frame, lattice, emblem.
Padrao dos existentes: 512x512 RGBA, alfa 255, escala de cinza claro sobre preto (a cor do elemento vem do vertice).
Roda sozinho (so Pillow). Uso: python tools_gen_thread.py <pasta_de_saida>"""
import math, random, sys
from PIL import Image, ImageDraw, ImageFilter

N = 512; C = N / 2.0
SS = 2                      # supersampling para linhas finas e sem serrilhado
def pol(r, a): return (C * SS + r * SS * math.cos(math.radians(a)), C * SS + r * SS * math.sin(math.radians(a)))
def novo(): return Image.new('L', (N * SS, N * SS), 0)
def fim(im, nome, saida):
    im = im.filter(ImageFilter.GaussianBlur(0.6 * SS)).resize((N, N), Image.LANCZOS)
    rgba = Image.merge('RGBA', (im, im, im, Image.new('L', (N, N), 255)))
    rgba.save(f'{saida}/{nome}_thread.png')
ESP = 2.1   # fator de espessura: iguala a densidade visual dos outros elementos
def linha(d, p, q, w=2.2, v=255): d.line([p, q], fill=v, width=max(1, int(w * ESP * SS)))
def aro(d, r, w=2.4, v=255): d.ellipse([C*SS - r*SS, C*SS - r*SS, C*SS + r*SS, C*SS + r*SS], outline=v, width=max(1, int(w * ESP * SS)))
def faixa(d, r0, r1, v=70):
    """Anel preenchido em tom medio entre dois raios: da corpo ao desenho, como nos outros elementos."""
    d.ellipse([C*SS - r1*SS, C*SS - r1*SS, C*SS + r1*SS, C*SS + r1*SS], fill=v)
    d.ellipse([C*SS - r0*SS, C*SS - r0*SS, C*SS + r0*SS, C*SS + r0*SS], fill=0)
def no(d, r, a, rr=5, v=255): x, y = pol(r, a); d.ellipse([x - rr*1.5*SS, y - rr*1.5*SS, x + rr*1.5*SS, y + rr*1.5*SS], fill=v)

def outer(saida):
    """Anel externo: dois aros finos e fios que se cruzam entre eles como uma costura."""
    im = novo(); d = ImageDraw.Draw(im)
    faixa(d, 214, 236, 75); faixa(d, 186, 196, 55)
    aro(d, 236, 3.0); aro(d, 214, 2.0); aro(d, 196, 1.6, 200)
    n = 36
    for i in range(n):                         # costura em zigue-zague entre o aro 214 e o 236
        a0 = 360.0 * i / n; a1 = a0 + 360.0 / n
        linha(d, pol(214, a0), pol(236, a1), 1.6); linha(d, pol(236, a0), pol(214, a1), 1.6)
    for i in range(12):                         # nos maiores
        no(d, 225, i * 30 + 15, 6.5)
    for i in range(72):                         # marcas pequenas no aro interno
        a = 5 * i; linha(d, pol(196, a), pol(188 if i % 2 else 184, a), 1.3, 220)
    fim(im, 'outer', saida)

def frame(saida):
    """Moldura entre r=100 e r=170: rede de fios retos (estrela de 12 pontas ligando vertices distantes)."""
    im = novo(); d = ImageDraw.Draw(im)
    faixa(d, 150, 170, 65); faixa(d, 100, 108, 80)
    n = 12; vs = [pol(168, -90 + 360.0 * i / n) for i in range(n)]
    for i in range(n):
        for step in (3, 5):
            linha(d, vs[i], vs[(i + step) % n], 1.7, 235 if step == 5 else 190)
    aro(d, 168, 2.4); aro(d, 104, 2.0)
    for i in range(n): no(d, 168, -90 + 360.0 * i / n, 5.5)
    fim(im, 'frame', saida)

def lattice(saida):
    """Malha interna: grade polar de fios (raios + aneis) como uma teia tensionada."""
    im = novo(); d = ImageDraw.Draw(im)
    for r0 in (30, 50, 70, 88): faixa(d, r0, r0 + 11, 70)
    for r in range(30, 100, 16): aro(d, r, 1.5, 230)
    for i in range(36):
        a = 10 * i; linha(d, pol(24, a), pol(98, a), 1.5, 225)
    rng = random.Random(7)
    for i in range(24):                         # fios chanfrados ligando aneis vizinhos (efeito de rede)
        a = 15 * i; r = 30 + 16 * (i % 4)
        linha(d, pol(r, a), pol(r + 16, a + 15), 1.3, 200)
    no(d, 0, 0, 9)
    fim(im, 'lattice', saida)

def emblem(saida):
    """Emblema central: cruz de controle de marionete (haste + travessa) com fios caindo em leque."""
    im = novo(); d = ImageDraw.Draw(im)
    faixa(d, 0, 128, 52); faixa(d, 132, 150, 60)
    top = (C * SS, (C - 120) * SS)
    linha(d, (C*SS - 80*SS, top[1]), (C*SS + 80*SS, top[1]), 5)            # travessa
    linha(d, top, (C*SS, (C - 52) * SS), 5)                                # haste
    linha(d, (C*SS - 50*SS, top[1]), (C*SS - 50*SS, (C - 98) * SS), 4)
    linha(d, (C*SS + 50*SS, top[1]), (C*SS + 50*SS, (C - 98) * SS), 4)
    base_y = (C + 118) * SS
    for k in range(-8, 9):                                                 # fios em leque (mais densos)
        x0 = C*SS + k * 9 * SS; x1 = C*SS + k * 13 * SS
        linha(d, (x0, top[1] + 4*SS), (x1, base_y), 1.8, 240)
    for k in range(-8, 9, 2):                                              # nos nas pontas
        x1 = C*SS + k * 13 * SS; d.ellipse([x1 - 6*SS, base_y - 6*SS, x1 + 6*SS, base_y + 6*SS], fill=255)
    aro(d, 150, 2.2); aro(d, 132, 1.6, 210)
    fim(im, 'emblem', saida)

if __name__ == '__main__':
    saida = sys.argv[1] if len(sys.argv) > 1 else '.'
    for f in (outer, frame, lattice, emblem): f(saida)
    print('texturas do Fio geradas em', saida)
