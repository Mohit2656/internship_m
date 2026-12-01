package edu.institution.ims.attendance;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class GeotagOcrProcessIntegrationTest {

    @Test
    void readsGoogleStyleCoordinateTextWithTheRealOcrProcess() throws Exception {
        Assumptions.assumeTrue(commandAvailable("tesseract", "--version"), "Tesseract is not installed");
        Assumptions.assumeTrue(commandAvailable("text2image", "--version"), "Tesseract text2image is not installed");

        Path directory = Files.createTempDirectory("geotag-ocr-fixture-");
        try {
            Path source = directory.resolve("stamp.txt");
            Path outputBase = directory.resolve("stamp");
            Files.writeString(source,
                    "Michan Society, Nagpur, Maharashtra 440015, India\n"
                            + "21.1124°, 79.0720°\n"
                            + "Tue, Dec 1, 2026, 02:45, GMT +5:30\n",
                    StandardCharsets.UTF_8);
            Process renderer = new ProcessBuilder("text2image",
                    "--text=" + source,
                    "--outputbase=" + outputBase,
                    "--font=Arial",
                    "--ptsize=14",
                    "--xsize=1600",
                    "--ysize=1200",
                    "--margin=100",
                    "--degrade_image=false",
                    "--rotate_image=false").directory(directory.toFile()).redirectErrorStream(true).start();
            String rendererOutput = new String(renderer.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(renderer.waitFor(15, TimeUnit.SECONDS)).as(rendererOutput).isTrue();
            assertThat(renderer.exitValue()).as(rendererOutput).isZero();

            Path image = outputBase.resolveSibling(outputBase.getFileName() + ".tif");
            MockMultipartFile photo = new MockMultipartFile(
                    "photo", "google-geotag.tif", "image/tiff", Files.readAllBytes(image));

            GeotagOcrResult result = new GeotagOcrExtractor("tesseract", 15).extract(photo);

            assertThat(result.latitude()).isEqualByComparingTo(new BigDecimal("21.1124"));
            assertThat(result.longitude()).isEqualByComparingTo(new BigDecimal("79.0720"));
            assertThat(result.captureDate()).hasToString("2026-12-01");
            assertThat(result.captureTime()).hasToString("02:45");
        } finally {
            try (var files = Files.walk(directory)) {
                files.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (Exception ignored) {}
                });
            }
        }
    }

    private static boolean commandAvailable(String... command) {
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            process.getInputStream().readAllBytes();
            return process.waitFor(3, TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch (Exception unavailable) {
            return false;
        }
    }
}
