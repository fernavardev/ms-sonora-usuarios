package com.example.mssonorausuarios;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OracleWalletBootstrapTest {

    @TempDir
    Path tempDir;

    private byte[] crearZip(Map<String, String> archivos)
            throws IOException {

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (var archivo : archivos.entrySet()) {
                zip.putNextEntry(new ZipEntry(archivo.getKey()));

                if (!archivo.getKey().endsWith("/")) {
                    zip.write(archivo.getValue()
                            .getBytes(StandardCharsets.UTF_8));
                }

                zip.closeEntry();
            }
        }

        return bytes.toByteArray();
    }

    @Test
    void debeExtraerWalletValida() throws IOException {
        byte[] zip = crearZip(Map.of(
                "tnsnames.ora", "SONORA_HIGH",
                "sqlnet.ora", "CONFIGURACION",
                "certificados/", "",
                "certificados/cert.pem", "CERTIFICADO"));

        OracleWalletBootstrap.extractWallet(
                new ByteArrayInputStream(zip), tempDir);

        assertEquals("SONORA_HIGH",
                Files.readString(tempDir.resolve("tnsnames.ora")));

        assertEquals("CONFIGURACION",
                Files.readString(tempDir.resolve("sqlnet.ora")));

        assertEquals("CERTIFICADO",
                Files.readString(
                        tempDir.resolve("certificados/cert.pem")));
    }

    @Test
    void debeRechazarWalletSinTnsnames() throws IOException {
        byte[] zip = crearZip(Map.of(
                "sqlnet.ora", "CONFIGURACION"));

        IOException error = assertThrows(IOException.class,
                () -> OracleWalletBootstrap.extractWallet(
                        new ByteArrayInputStream(zip), tempDir));

        assertTrue(error.getMessage().contains("tnsnames.ora"));
    }

    @Test
    void debeRechazarRutaRelativaInsegura() throws IOException {
        byte[] zip = crearZip(Map.of(
                "../archivo.txt", "contenido"));

        assertThrows(IOException.class,
                () -> OracleWalletBootstrap.extractWallet(
                        new ByteArrayInputStream(zip), tempDir));
    }

    @Test
    void debeRechazarRutaAbsoluta() throws IOException {
        byte[] zip = crearZip(Map.of(
                "/archivo.txt", "contenido"));

        assertThrows(IOException.class,
                () -> OracleWalletBootstrap.extractWallet(
                        new ByteArrayInputStream(zip), tempDir));
    }

    @Test
    void debeRechazarSeparadoresInseguros() throws IOException {
        byte[] zip = crearZip(Map.of(
                "carpeta\\archivo.txt", "contenido"));

        assertThrows(IOException.class,
                () -> OracleWalletBootstrap.extractWallet(
                        new ByteArrayInputStream(zip), tempDir));
    }

    @Test
    void debeRechazarNombreEnBlanco() throws IOException {
        byte[] zip = crearZip(Map.of(" ", "contenido"));

        assertThrows(IOException.class,
                () -> OracleWalletBootstrap.extractWallet(
                        new ByteArrayInputStream(zip), tempDir));
    }

    @Test
    void debeRechazarRutasDuplicadas() throws IOException {
        byte[] zip = crearZip(Map.of(
                "tnsnames.ora", "CONFIGURACION",
                "./tnsnames.ora", "DUPLICADO"));

        assertThrows(IOException.class,
                () -> OracleWalletBootstrap.extractWallet(
                        new ByteArrayInputStream(zip), tempDir));
    }

    @Test
    void debeDescargarYCopiarWalletDesdeS3Simulado()
            throws IOException {

        byte[] zip = crearZip(Map.of(
                "tnsnames.ora", "SONORA_HIGH",
                "certificados/", "",
                "certificados/cert.pem", "CERTIFICADO"));

        S3Client s3 = mock(S3Client.class);
        S3ClientBuilder builder = mock(S3ClientBuilder.class);

        when(builder.region(Region.US_EAST_1)).thenReturn(builder);
        when(builder.build()).thenReturn(s3);

        when(s3.getObject(any(GetObjectRequest.class)))
                .thenReturn(new ResponseInputStream<>(
                        GetObjectResponse.builder().build(),
                        new ByteArrayInputStream(zip)));

        Path destino = tempDir.resolve("wallet");

        try (MockedStatic<S3Client> factory =
                     mockStatic(S3Client.class)) {

            factory.when(S3Client::builder).thenReturn(builder);

            OracleWalletBootstrap.loadFromS3(
                    "bucket-pruebas",
                    "wallet.zip",
                    Region.US_EAST_1,
                    destino);

            assertEquals("SONORA_HIGH",
                    Files.readString(destino.resolve("tnsnames.ora")));

            assertEquals("CERTIFICADO",
                    Files.readString(
                            destino.resolve("certificados/cert.pem")));

            verify(s3).getObject(argThat(
                    (GetObjectRequest request) ->
                            request.bucket().equals("bucket-pruebas")
                            && request.key().equals("wallet.zip")));

            verify(s3).close();
        }
    }

    @Test
    void debeGestionarErrorDeS3() {
        S3Client s3 = mock(S3Client.class);
        S3ClientBuilder builder = mock(S3ClientBuilder.class);

        when(builder.region(Region.US_EAST_1)).thenReturn(builder);
        when(builder.build()).thenReturn(s3);

        when(s3.getObject(any(GetObjectRequest.class)))
                .thenThrow(S3Exception.builder()
                        .message("Error simulado")
                        .build());

        try (MockedStatic<S3Client> factory =
                     mockStatic(S3Client.class)) {

            factory.when(S3Client::builder).thenReturn(builder);

            IllegalStateException error = assertThrows(
                    IllegalStateException.class,
                    () -> OracleWalletBootstrap.loadFromS3(
                            "bucket-pruebas",
                            "wallet.zip",
                            Region.US_EAST_1,
                            tempDir.resolve("wallet")));

            assertInstanceOf(S3Exception.class, error.getCause());
            verify(s3).close();
        }
    }

    @Test
    void debeRechazarTnsnamesComoDirectorio() throws IOException {
        byte[] zip = crearZip(Map.of(
                "tnsnames.ora/", "",
                "sqlnet.ora", "CONFIGURACION"));

        IOException error = assertThrows(IOException.class,
                () -> OracleWalletBootstrap.extractWallet(
                        new ByteArrayInputStream(zip), tempDir));

        assertTrue(error.getMessage().contains("tnsnames.ora"));
    }

    @Test
    void debeGestionarFalloAlCrearDirectorioTemporal() {
        try (MockedStatic<Files> archivos =
                     mockStatic(Files.class, CALLS_REAL_METHODS)) {

            archivos.when(() ->
                    Files.createTempDirectory("oracle-wallet-"))
                    .thenThrow(new IOException("Fallo temporal simulado"));

            IllegalStateException error = assertThrows(
                    IllegalStateException.class,
                    () -> OracleWalletBootstrap.loadFromS3(
                            "bucket-test", "wallet.zip",
                            Region.US_EAST_1, tempDir));

            assertInstanceOf(IOException.class, error.getCause());
            assertEquals("Unable to load the Oracle wallet from S3.",
                    error.getMessage());
        }
    }

    @Test
    void debeGestionarFalloDuranteLimpiezaTemporal()
            throws IOException {

        Path staging = Files.createDirectory(
                tempDir.resolve("staging"));

        byte[] zip = crearZip(Map.of(
                "tnsnames.ora", "SONORA_HIGH"));

        S3Client s3 = mock(S3Client.class);
        S3ClientBuilder builder = mock(S3ClientBuilder.class);

        when(builder.region(Region.US_EAST_1)).thenReturn(builder);
        when(builder.build()).thenReturn(s3);

        when(s3.getObject(any(GetObjectRequest.class)))
                .thenReturn(new ResponseInputStream<>(
                        GetObjectResponse.builder().build(),
                        new ByteArrayInputStream(zip)));

        try (MockedStatic<S3Client> factory =
                     mockStatic(S3Client.class);
             MockedStatic<Files> archivos =
                     mockStatic(Files.class, CALLS_REAL_METHODS)) {

            factory.when(S3Client::builder).thenReturn(builder);

            archivos.when(() ->
                    Files.createTempDirectory("oracle-wallet-"))
                    .thenReturn(staging);

            archivos.when(() ->
                    Files.deleteIfExists(staging.resolve("tnsnames.ora")))
                    .thenThrow(new IOException("Fallo de limpieza simulado"));

            IllegalStateException error = assertThrows(
                    IllegalStateException.class,
                    () -> OracleWalletBootstrap.loadFromS3(
                            "bucket-test", "wallet.zip",
                            Region.US_EAST_1,
                            tempDir.resolve("wallet")));

            assertEquals(
                    "Unable to clean up temporary Oracle wallet files.",
                    error.getMessage());

            assertInstanceOf(IOException.class, error.getCause());
            verify(s3).close();
        }
    }
}
