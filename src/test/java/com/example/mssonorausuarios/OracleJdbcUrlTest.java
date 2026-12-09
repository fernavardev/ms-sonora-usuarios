package com.example.mssonorausuarios;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OracleJdbcUrlTest {

    @Test
    void conservaUrlJdbcCompleta() {
        String url = "jdbc:oracle:thin:@localhost:1521/FREE";
        assertEquals(url, OracleJdbcUrl.normalize(url, null));
    }

    @Test
    void eliminaEspaciosDeUrlJdbc() {
        assertEquals(
                "jdbc:oracle:thin:@localhost:1521/FREE",
                OracleJdbcUrl.normalize(
                        " jdbc:oracle:thin:@localhost:1521/FREE ", null));
    }

    @Test
    void normalizaAliasConWalletPersonalizada() {
        assertEquals(
                "jdbc:oracle:thin:@sonora_high?TNS_ADMIN=/custom/wallet",
                OracleJdbcUrl.normalize("sonora_high", "/custom/wallet"));
    }

    @Test
    void utilizaWalletPredeterminadaCuandoEsNula() {
        assertEquals(
                "jdbc:oracle:thin:@sonora_high?TNS_ADMIN=/app/wallet",
                OracleJdbcUrl.normalize("sonora_high", null));
    }

    @Test
    void utilizaWalletPredeterminadaCuandoEstaVacia() {
        assertEquals(
                "jdbc:oracle:thin:@sonora_high?TNS_ADMIN=/app/wallet",
                OracleJdbcUrl.normalize("sonora_high", " "));
    }

    @Test
    void eliminaEspaciosDelAliasYWallet() {
        assertEquals(
                "jdbc:oracle:thin:@sonora_high?TNS_ADMIN=/wallet",
                OracleJdbcUrl.normalize(" sonora_high ", " /wallet "));
    }

    @Test
    void rechazaUrlNula() {
        assertThrows(IllegalArgumentException.class,
                () -> OracleJdbcUrl.normalize(null, null));
    }

    @Test
    void rechazaUrlVacia() {
        assertThrows(IllegalArgumentException.class,
                () -> OracleJdbcUrl.normalize(" ", null));
    }

    @Test
    void rechazaAliasInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> OracleJdbcUrl.normalize("alias invalido", null));
    }
}
