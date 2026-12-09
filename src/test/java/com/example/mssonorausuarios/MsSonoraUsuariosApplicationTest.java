package com.example.mssonorausuarios;

import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.ClearEnvironmentVariable;
import org.junitpioneer.jupiter.SetEnvironmentVariable;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MsSonoraUsuariosApplicationTest {

    @Test
    @ClearEnvironmentVariable(key = "DB_URL")
    void debeArrancarSinUrlConfigurada() {
        String[] args = {};

        try (MockedStatic<OracleWalletBootstrap> wallet =
                     mockStatic(OracleWalletBootstrap.class);
             MockedStatic<SpringApplication> spring =
                     mockStatic(SpringApplication.class)) {

            MsSonoraUsuariosApplication.main(args);

            wallet.verify(OracleWalletBootstrap::loadFromEnvironment);

            spring.verify(() -> SpringApplication.run(
                    MsSonoraUsuariosApplication.class, args));
        }
    }

    @Test
    @SetEnvironmentVariable(key = "DB_URL", value = " ")
    void debeArrancarConUrlVacia() {
        String[] args = {};

        try (MockedStatic<OracleWalletBootstrap> wallet =
                     mockStatic(OracleWalletBootstrap.class);
             MockedStatic<SpringApplication> spring =
                     mockStatic(SpringApplication.class)) {

            MsSonoraUsuariosApplication.main(args);

            wallet.verify(OracleWalletBootstrap::loadFromEnvironment);

            spring.verify(() -> SpringApplication.run(
                    MsSonoraUsuariosApplication.class, args));
        }
    }

    @Test
    @SetEnvironmentVariable(key = "DB_URL", value = "sonora_high")
    @SetEnvironmentVariable(key = "TNS_ADMIN", value = "/wallet-test")
    void debeNormalizarUrlAntesDeArrancar() {
        String[] args = {};
        String anterior = System.getProperty("DB_URL");

        try (MockedStatic<OracleWalletBootstrap> wallet =
                     mockStatic(OracleWalletBootstrap.class);
             MockedStatic<SpringApplication> spring =
                     mockStatic(SpringApplication.class)) {

            MsSonoraUsuariosApplication.main(args);

            assertEquals(
                    "jdbc:oracle:thin:@sonora_high?TNS_ADMIN=/wallet-test",
                    System.getProperty("DB_URL"));

            wallet.verify(OracleWalletBootstrap::loadFromEnvironment);

            spring.verify(() -> SpringApplication.run(
                    MsSonoraUsuariosApplication.class, args));
        }
        finally {
            if (anterior == null) {
                System.clearProperty("DB_URL");
            }
            else {
                System.setProperty("DB_URL", anterior);
            }
        }
    }
}
