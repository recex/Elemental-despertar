package com.elementalawakening.ability;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A regra de PvP so vale se TODA busca de alvo passar por AbilityUtil.canTarget. Este teste varre o codigo
 * das habilidades e falha se alguem voltar a escrever um filtro proprio (o que furaria o PvP desligado).
 */
class PvpEstruturaTest {

    private static List<Path> fontes() throws Exception {
        try (Stream<Path> s = Files.walk(Path.of("src/main/java/com/elementalawakening/ability"))) {
            return s.filter(p -> p.toString().endsWith(".java")).toList();
        }
    }

    @Test
    void nenhumArquivoFazFiltroProprioDeAlvo() throws Exception {
        List<String> furos = new ArrayList<>();
        for (Path p : fontes()) {
            if (p.getFileName().toString().equals("AbilityUtil.java")) continue; // a definicao da regra
            String src = Files.readString(p);
            // busca de entidades vivas: tem que usar canTarget no mesmo trecho
            int i = 0;
            while ((i = src.indexOf("getEntitiesOfClass(LivingEntity.class", i)) >= 0) {
                int fim = Math.min(src.length(), i + 260);
                if (!src.substring(i, fim).contains("canTarget")) {
                    furos.add(p.getFileName() + " perto do caractere " + i);
                }
                i += 10;
            }
        }
        assertTrue(furos.isEmpty(), "buscas de alvo sem canTarget (furam o PvP desligado): " + furos);
    }

    @Test
    void ofiltroAntigoNaoVoltou() throws Exception {
        for (Path p : fontes()) {
            String src = Files.readString(p);
            assertFalse(src.contains("x != p && x.isAlive() && !x.isSpectator()"), p.getFileName() + " voltou ao filtro antigo");
            assertFalse(src.contains("t != p && t.isAlive() && !t.isSpectator()"), p.getFileName() + " voltou ao filtro antigo");
        }
    }

    @Test
    void contraAtaqueDoTemporalShiftRespeitaOPvp() throws Exception {
        String src = Files.readString(Path.of("src/main/java/com/elementalawakening/ability/CombatEvents.java"));
        int i = src.indexOf("temporal_shift");
        assertTrue(i >= 0);
        assertTrue(src.substring(i, Math.min(src.length(), i + 260)).contains("canTarget"),
                "o contra-ataque do Temporal Shift devolve dano a jogadores sem checar o PvP");
    }
}
