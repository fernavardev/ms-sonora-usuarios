package com.example.mssonorausuarios;

import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.ClearEnvironmentVariable;
import org.junitpioneer.jupiter.SetEnvironmentVariable;
import org.mockito.MockedStatic;

import software.amazon.awssdk.regions.Region;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OracleWalletBootstrapEnvironmentTest {

    @Test
    @ClearEnvironmentVariable(key = "ORACLE_WALLET_S3_BUCKET")
    @ClearEnvironmentVariable(key = "ORACLE_WALLET_S3_KEY")
    void debeOmitirDescargaSinConfiguracionS3() {
        try (MockedStatic<OracleWalletBootstrap> wallet =
                     mockStatic(OracleWalletBootstrap.class)) {

            wallet.when(OracleWalletBootstrap::loadFromEnvironment)
                    .thenCallRealMethod();

            OracleWalletBootstrap.loadFromEnvironment();

            wallet.verify(OracleWalletBootstrap::loadFromEnvironment);
            wallet.verifyNoMoreInteractions();
        }
    }

    @Test
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_BUCKET", value = " ")
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_KEY", value = " ")
    void debeOmitirDescargaConConfiguracionVacia() {
        assertDoesNotThrow(OracleWalletBootstrap::loadFromEnvironment);
    }

    @Test
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_BUCKET", value = "bucket-test")
    @ClearEnvironmentVariable(key = "ORACLE_WALLET_S3_KEY")
    void debeRechazarBucketSinKey() {
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                OracleWalletBootstrap::loadFromEnvironment);

        assertTrue(error.getMessage().contains("must both be configured"));
    }

    @Test
    @ClearEnvironmentVariable(key = "ORACLE_WALLET_S3_BUCKET")
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_KEY", value = "wallet.zip")
    void debeRechazarKeySinBucket() {
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                OracleWalletBootstrap::loadFromEnvironment);

        assertTrue(error.getMessage().contains("must both be configured"));
    }

    @Test
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_BUCKET", value = "bucket-test")
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_KEY", value = "wallet.zip")
    @ClearEnvironmentVariable(key = "AWS_REGION")
    @ClearEnvironmentVariable(key = "AWS_DEFAULT_REGION")
    void debeRechazarConfiguracionSinRegion() {
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                OracleWalletBootstrap::loadFromEnvironment);

        assertTrue(error.getMessage().contains("AWS_REGION"));
    }

    @Test
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_BUCKET", value = "bucket-test")
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_KEY", value = "wallet.zip")
    @SetEnvironmentVariable(key = "AWS_REGION", value = " ")
    @SetEnvironmentVariable(key = "AWS_DEFAULT_REGION", value = " ")
    void debeRechazarRegionesVacias() {
        assertThrows(IllegalStateException.class,
                OracleWalletBootstrap::loadFromEnvironment);
    }

    @Test
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_BUCKET", value = "bucket-test")
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_KEY", value = "wallet.zip")
    @SetEnvironmentVariable(key = "AWS_REGION", value = "us-east-1")
    @SetEnvironmentVariable(key = "TNS_ADMIN", value = "/wallet-test")
    void debeUtilizarRegionYWalletConfiguradas() {
        try (MockedStatic<OracleWalletBootstrap> wallet =
                     mockStatic(OracleWalletBootstrap.class)) {

            wallet.when(OracleWalletBootstrap::loadFromEnvironment)
                    .thenCallRealMethod();

            OracleWalletBootstrap.loadFromEnvironment();

            wallet.verify(() -> OracleWalletBootstrap.loadFromS3(
                    "bucket-test", "wallet.zip",
                    Region.US_EAST_1, Path.of("/wallet-test")));
        }
    }

    @Test
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_BUCKET", value = "bucket-test")
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_KEY", value = "wallet.zip")
    @ClearEnvironmentVariable(key = "AWS_REGION")
    @SetEnvironmentVariable(key = "AWS_DEFAULT_REGION", value = "us-east-2")
    @ClearEnvironmentVariable(key = "TNS_ADMIN")
    void debeUtilizarRegionAlternativaYWalletPredeterminada() {
        try (MockedStatic<OracleWalletBootstrap> wallet =
                     mockStatic(OracleWalletBootstrap.class)) {

            wallet.when(OracleWalletBootstrap::loadFromEnvironment)
                    .thenCallRealMethod();

            OracleWalletBootstrap.loadFromEnvironment();

            wallet.verify(() -> OracleWalletBootstrap.loadFromS3(
                    "bucket-test", "wallet.zip",
                    Region.US_EAST_2, Path.of("/app/wallet")));
        }
    }

    @Test
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_BUCKET", value = "bucket-test")
    @SetEnvironmentVariable(key = "ORACLE_WALLET_S3_KEY", value = "wallet.zip")
    @SetEnvironmentVariable(key = "AWS_REGION", value = " ")
    @SetEnvironmentVariable(key = "AWS_DEFAULT_REGION", value = "us-east-2")
    @SetEnvironmentVariable(key = "TNS_ADMIN", value = " ")
    void debeUtilizarValoresAlternativosCuandoEstanVacios() {
        try (MockedStatic<OracleWalletBootstrap> wallet =
                     mockStatic(OracleWalletBootstrap.class)) {

            wallet.when(OracleWalletBootstrap::loadFromEnvironment)
                    .thenCallRealMethod();

            OracleWalletBootstrap.loadFromEnvironment();

            wallet.verify(() -> OracleWalletBootstrap.loadFromS3(
                    "bucket-test", "wallet.zip",
                    Region.US_EAST_2, Path.of("/app/wallet")));
        }
    }
}
