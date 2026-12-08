package com.elementalawakening.element;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Um elemento novo so funciona no jogo se tiver tudo registrado. O compilador nao avisa quando falta uma textura
 * (o MagicCircleRenderer monta o caminho pelo nome do enum) nem quando falta o registro dos golpes. Este teste cobre isso
 * para TODOS os elementos, entao esquecer um arquivo ao criar o proximo falha aqui e nao no jogo.
 */
class ElementosCompletosTest {

    private static final Path TEX = Path.of("src/main/resources/assets/elementalawakening/textures/entity/circle");
    private static final String[] TIPOS = {"outer", "frame", "lattice", "emblem"};

    @Test
    void todoElementoTemAsQuatroTexturasDoCirculo() {
        List<String> faltando = new ArrayList<>();
        for (Element e : Element.values()) {
            for (String tipo : TIPOS) {
                Path p = TEX.resolve(tipo + "_" + e.name().toLowerCase(Locale.ROOT) + ".png");
                if (!Files.exists(p)) faltando.add(p.getFileName().toString());
            }
        }
        assertTrue(faltando.isEmpty(), "texturas ausentes (o circulo desses elementos falha no jogo): " + faltando);
    }

    @Test
    void naoHaTexturaSobrandoSemElemento() throws Exception {
        List<String> orfas = new ArrayList<>();
        try (var s = Files.list(TEX)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                String n = p.getFileName().toString().replace(".png", "");
                String el = n.substring(n.indexOf('_') + 1).toUpperCase(Locale.ROOT);
                try { Element.valueOf(el); } catch (IllegalArgumentException ex) { orfas.add(n); }
            }
        }
        assertTrue(orfas.isEmpty(), "texturas sem elemento correspondente: " + orfas);
    }

    @Test
    void todoElementoTemGolpesRegistrados() throws Exception {
        // Abilities.SETS e privado e depende de classes do Minecraft; a checagem e feita no codigo-fonte:
        // cada elemento tem que aparecer num SETS.put(...) ou num reg(Element.X, ...) da GenAbilities.
        String abilities = Files.readString(Path.of("src/main/java/com/elementalawakening/ability/Abilities.java"));
        String gen = Files.readString(Path.of("src/main/java/com/elementalawakening/ability/GenAbilities.java"));
        List<String> sem = new ArrayList<>();
        for (Element e : Element.values()) {
            String ref = "Element." + e.name();
            boolean ok = abilities.contains("SETS.put(" + ref + ",") || gen.contains("reg(" + ref + ",");
            if (!ok) sem.add(e.name());
        }
        assertTrue(sem.isEmpty(), "elementos sem golpes registrados: " + sem);
    }

    @Test
    void elementoComArquivoProprioNaoEhSobrescritoPeloGenerico() throws Exception {
        // SETS.putAll(GenAbilities.all()) vem antes dos puts proprios; se alguem inverter, o generico apaga o proprio.
        String a = Files.readString(Path.of("src/main/java/com/elementalawakening/ability/Abilities.java"));
        int putAll = a.indexOf("SETS.putAll(GenAbilities.all())");
        assertTrue(putAll >= 0);
        int thread = a.indexOf("SETS.put(Element.THREAD");
        assertTrue(thread > putAll, "SETS.put(THREAD) tem que vir DEPOIS do putAll generico, senao e sobrescrito");
    }

    @Test
    void fioTemCenaCinematicaPropria() throws Exception {
        String cine = Files.readString(Path.of("src/main/java/com/elementalawakening/fx/Cine.java"));
        assertTrue(cine.contains("case THREAD ->"), "sem 'case THREAD' o Fio cai na cena generica (default)");
    }

    @Test
    void elementosTemCoresDistintas() {
        // cor repetida = dois elementos indistinguiveis na tela
        var vistas = new java.util.HashMap<Integer, Element>();
        List<String> iguais = new ArrayList<>();
        for (Element e : Element.values()) {
            Element antes = vistas.put(e.color, e);
            if (antes != null) iguais.add(antes + "=" + e);
        }
        assertTrue(iguais.isEmpty(), "elementos com a mesma cor: " + iguais);
    }

    @Test
    void fioNaoTemCorParecidaComSangue() {
        // 0xC2185B vs Sangue 0xE0203A: precisam ser distinguiveis (distancia euclidiana RGB)
        int a = Element.THREAD.color, b = Element.BLOOD.color;
        double d = Math.sqrt(Math.pow(((a >> 16) & 255) - ((b >> 16) & 255), 2)
                + Math.pow(((a >> 8) & 255) - ((b >> 8) & 255), 2) + Math.pow((a & 255) - (b & 255), 2));
        assertTrue(d > 40, "Fio e Sangue ficaram parecidos demais (distancia " + d + ")");
    }
}
