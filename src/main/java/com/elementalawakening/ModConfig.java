package com.elementalawakening;

import net.minecraftforge.common.ForgeConfigSpec;

/** Configuracao do mod (config/elementalawakening-common.toml). */
public final class ModConfig {
    private ModConfig() {}

    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue ALLOW_PVP;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("combat");
        ALLOW_PVP = b.comment("Se true, as habilidades tambem machucam outros jogadores (PvP).",
                        "Padrao false: as habilidades so atingem mobs e outras criaturas.")
                .define("allowPvp", false);
        b.pop();
        SPEC = b.build();
    }

    /** Le a opcao; se a config ainda nao carregou (ou nos testes), cai no padrao seguro: sem PvP. */
    public static boolean allowPvp() {
        try {
            return ALLOW_PVP.get();
        } catch (IllegalStateException e) {
            return false;
        }
    }
}
