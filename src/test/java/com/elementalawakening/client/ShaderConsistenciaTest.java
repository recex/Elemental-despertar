package com.elementalawakening.client;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Os shaders so falham no jogo (a exception sai ao carregar o recurso). Este teste pega o que da para
 * pegar sem placa de video: arquivos referenciados que nao existem, atributos que nao batem com o
 * VertexFormat, varyings desencontrados entre vertex e fragment e nomes que conflitam com builtins do GLSL.
 */
class ShaderConsistenciaTest {

    private static final Path RAIZ = Path.of("src/main/resources/assets/elementalawakening/shaders");
    // atributos que cada VertexFormat do Minecraft exige (conferido no jar 1.20.1, sem Padding)
    private static final List<String> NEW_ENTITY = List.of("Position", "Color", "UV0", "UV1", "UV2", "Normal");
    private static final List<String> POSITION_COLOR = List.of("Position", "Color");

    private static String ler(String rel) throws Exception { return Files.readString(RAIZ.resolve(rel)); }

    private static List<String> atributos(String json) {
        Matcher m = Pattern.compile("\"attributes\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(json);
        assertTrue(m.find(), "json sem attributes");
        List<String> out = new java.util.ArrayList<>();
        Matcher q = Pattern.compile("\"([^\"]+)\"").matcher(m.group(1));
        while (q.find()) out.add(q.group(1));
        return out;
    }

    @Test
    void circuloDeclaraTodosOsAtributosDoNewEntity() throws Exception {
        assertEquals(NEW_ENTITY, atributos(ler("core/magic_circle.json")),
                "o formato NEW_ENTITY tem 6 atributos; declarar menos quebra o shader no jogo");
    }

    @Test
    void energiaDeclaraOsAtributosDoPositionColor() throws Exception {
        assertEquals(POSITION_COLOR, atributos(ler("core/energy_fx.json")));
    }

    @Test
    void cadaJsonApontaParaVertexEFragmentQueExistem() throws Exception {
        for (String nome : List.of("core/magic_circle", "core/energy_fx", "program/shockwave")) {
            String json = ler(nome + ".json");
            String base = nome.substring(nome.indexOf('/') + 1);
            assertTrue(Files.exists(RAIZ.resolve(nome + ".vsh")), "falta " + nome + ".vsh");
            assertTrue(Files.exists(RAIZ.resolve(nome + ".fsh")), "falta " + nome + ".fsh");
            assertTrue(json.contains("elementalawakening:" + base), nome + ".json nao referencia elementalawakening:" + base);
        }
    }

    @Test
    void efeitoDeTelaApontaParaOProgramaCerto() throws Exception {
        String post = ler("post/shockwave.json");
        assertTrue(post.contains("elementalawakening:shockwave"), "o post effect deve chamar o programa do mod");
        assertTrue(Files.exists(RAIZ.resolve("program/shockwave.json")));
    }

    @Test
    void varyingsDoVertexCasamComOsDoFragment() throws Exception {
        for (String nome : List.of("core/magic_circle", "core/energy_fx", "program/shockwave")) {
            List<String> saidas = declaracoes(ler(nome + ".vsh"), "out");
            List<String> entradas = declaracoes(ler(nome + ".fsh"), "in");
            for (String e : entradas) {
                assertTrue(saidas.contains(e), nome + ": o fragment espera '" + e + "' mas o vertex nao o emite. saidas=" + saidas);
            }
        }
    }

    private static List<String> declaracoes(String src, String dir) {
        List<String> out = new java.util.ArrayList<>();
        Matcher m = Pattern.compile("(?m)^\\s*" + dir + "\\s+(?:flat\\s+)?(\\w+)\\s+(\\w+)\\s*;").matcher(src);
        while (m.find()) out.add(m.group(1) + " " + m.group(2));
        return out;
    }

    @Test
    void nenhumNomeConflitaComBuiltinsAntigosDoGlsl() throws Exception {
        // noise1..noise4 sao funcoes embutidas do GLSL antigo; usar o nome como funcao propria quebra a compilacao
        Pattern ruim = Pattern.compile("\\b(?:float|vec2|vec3|vec4)\\s+noise[1-4]?\\s*\\(");
        for (String nome : List.of("core/magic_circle", "core/energy_fx", "program/shockwave")) {
            assertFalse(ruim.matcher(ler(nome + ".fsh")).find(), nome + " define funcao com nome de builtin (noise)");
        }
    }

    @Test
    void todoFragmentUsaVersion150ComoOMinecraft() throws Exception {
        for (String nome : List.of("core/magic_circle", "core/energy_fx", "program/shockwave")) {
            assertTrue(ler(nome + ".fsh").startsWith("#version 150"), nome + ".fsh deve comecar com #version 150");
            assertTrue(ler(nome + ".vsh").startsWith("#version 150"), nome + ".vsh deve comecar com #version 150");
        }
    }
}
