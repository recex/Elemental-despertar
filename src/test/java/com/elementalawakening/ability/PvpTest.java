package com.elementalawakening.ability;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Regra de quem uma habilidade pode atingir. Sem o Minecraft: a regra so recebe booleanos. */
class PvpTest {

    @Test
    void jogadorNaoEAtingidoComPvpDesligado() {
        assertFalse(AbilityUtil.podeAtingir(true, false, true, false));
    }

    @Test
    void jogadorEAtingidoComPvpLigado() {
        assertTrue(AbilityUtil.podeAtingir(true, false, true, true));
    }

    @Test
    void mobSempreEAtingidoComOuSemPvp() {
        assertTrue(AbilityUtil.podeAtingir(true, false, false, false));
        assertTrue(AbilityUtil.podeAtingir(true, false, false, true));
    }

    @Test
    void mortoOuEspectadorNuncaSaoAtingidos() {
        for (boolean jogador : new boolean[]{false, true}) {
            for (boolean pvp : new boolean[]{false, true}) {
                assertFalse(AbilityUtil.podeAtingir(false, false, jogador, pvp), "morto");
                assertFalse(AbilityUtil.podeAtingir(true, true, jogador, pvp), "espectador");
            }
        }
    }

    @Test
    void configPadraoEPvpDesligado() {
        // sem a config carregada (como nos testes), o padrao seguro e nao ter PvP
        assertFalse(com.elementalawakening.ModConfig.allowPvp());
    }
}
