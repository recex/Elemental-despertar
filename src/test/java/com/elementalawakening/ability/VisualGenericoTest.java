package com.elementalawakening.ability;

import com.elementalawakening.element.Element;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Protege o visual dos golpes genericos (36 elementos novos). Dois erros que compilam e so estouram no jogo:
 *  - o helper visual() chamar a si mesmo (StackOverflowError no primeiro golpe de qualquer elemento generico);
 *  - um construtor de golpe voltar a desenhar so o circulo grande e deixar os elementos iguais de novo.
 */
class VisualGenericoTest {

    private static final Path GEN = Path.of("src/main/java/com/elementalawakening/ability/GenAbilities.java");
    private static final Path FX = Path.of("src/main/java/com/elementalawakening/ability/Fx.java");

    @Test
    void visualNaoChamaASiMesmo() throws Exception {
        String s = Files.readString(GEN);
        int a = s.indexOf("private static void visual(");
        assertTrue(a >= 0, "helper visual() sumiu");
        int b = s.indexOf("\n    }\n", a);
        String corpo = s.substring(a, b);
        // a unica ocorrencia de "visual(" no corpo e a propria assinatura
        assertEquals(1, corpo.split("visual\\(", -1).length - 1, "visual() chama a si mesma: recursao infinita");
        assertTrue(corpo.contains("Fx.signature("), "visual() deixou de desenhar a assinatura 3D do elemento");
    }

    @Test
    void construtoresNaoDesenhamMaisOCirculoGrandeDiretamente() throws Exception {
        String s = Files.readString(GEN);
        int a = s.indexOf("private static void visual(");
        int fimHelper = s.indexOf("\n    }\n", a) + 7;
        String resto = s.substring(fimHelper);
        long diretos = resto.lines().filter(l -> l.contains("AbilityUtil.circle(")).count();
        assertEquals(0, diretos, "construtores de golpe voltaram a chamar circle() direto (todos os elementos ficam iguais)");
    }

    @Test
    void todoConstrutorDeGolpeUsaOVisualDoElemento() throws Exception {
        String s = Files.readString(GEN);
        long usos = s.lines().filter(l -> l.contains("visual(level,") && !l.contains("private static")).count();
        assertTrue(usos >= 11, "esperava >= 11 golpes usando visual(), achei " + usos);
    }

    @Test
    void todoElementoTemAssinaturaDe3D() throws Exception {
        String fx = Files.readString(FX);
        int a = fx.indexOf("public static void signature");
        String corpo = fx.substring(a);
        List<String> sem = new ArrayList<>();
        for (Element e : Element.values()) {
            boolean ok = fx.contains("sig(Element." + e.name() + ",")
                    || corpo.contains("case " + e.name() + " ->") || corpo.contains("case " + e.name() + ",");
            if (!ok) sem.add(e.name());
        }
        assertTrue(sem.isEmpty(), "elementos sem assinatura 3D propria (caem na generica): " + sem);
    }
}
