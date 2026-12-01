package edu.institution.ims.attendance;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class GeotagOcrExtractor {
    private static final Pattern COORDINATES = Pattern.compile(
            "(?is)(?:lat(?:itude)?\\s*[:=]?\\s*)?([+-]?\\d{1,2}[.,:;]\\d{4,8})"
                    + "[^0-9+\\-]{1,60}(?:lon(?:g|gitude)?\\s*[:=]?\\s*)?([+-]?\\d{1,3}[.,:;]\\d{4,8})");
    private static final Pattern DATE = Pattern.compile(
            "(?<!\\d)(\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}|\\d{1,2}[-/.]\\d{1,2}[-/.]\\d{4})(?!\\d)");
    private static final Pattern TEXT_DATE = Pattern.compile(
            "(?i)(?:Mon|Tue|Wed|Thu|Fri|Sat|Sun)?[a-z]*,?\\s*"
                    + "(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)"
                    + "\\s+(\\d{1,2}),?\\s+(\\d{4})");
    private static final Pattern TIME = Pattern.compile("(?<!\\d)([01]?\\d|2[0-3])[:.]([0-5]\\d)(?:[:.]([0-5]\\d))?(?!\\d)");
    private static final int MAX_TEXT_LENGTH = 4000;

    private final String command;
    private final long timeoutSeconds;

    public GeotagOcrExtractor(
            @Value("${app.attendance.ocr.command:tesseract}") String command,
            @Value("${app.attendance.ocr.timeout-seconds:15}") long timeoutSeconds) {
        this.command = command;
        this.timeoutSeconds = Math.max(1, timeoutSeconds);
    }

    public GeotagOcrResult extract(MultipartFile photo) {
        List<Path> temporaryFiles = new ArrayList<>();
        try {
            Path input = temporary(temporaryFiles, "ims-geotag-", suffix(photo));
            photo.transferTo(input);

            List<OcrAttempt> attempts = new ArrayList<>();
            // Sparse-text mode is much better for a small geotag overlay on a photograph.
            attempts.add(new OcrAttempt(input, "11"));
            Path enlargedBottom = createEnlargedBottomRegion(input, temporaryFiles);
            if (enlargedBottom != null) {
                attempts.add(new OcrAttempt(enlargedBottom, "11"));
                attempts.add(new OcrAttempt(enlargedBottom, "6"));
            }

            List<GeotagOcrResult> matches = new ArrayList<>();
            for (OcrAttempt attempt : attempts) {
                String tsv = runTesseract(attempt, temporaryFiles);
                try {
                    matches.add(parseTsv(tsv));
                } catch (AttendanceException noCoordinates) {
                    if (!"VISIBLE_GEOTAG_NOT_FOUND".equals(noCoordinates.getCode())) throw noCoordinates;
                }
            }
            return matches.stream()
                    .max(Comparator.comparing(GeotagOcrResult::confidence,
                            Comparator.nullsFirst(Comparator.naturalOrder())))
                    .orElseThrow(() -> error("VISIBLE_GEOTAG_NOT_FOUND",
                            "No readable latitude and longitude were found on the image."));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw error("GEOTAG_OCR_INTERRUPTED", "Visible geotag reading was interrupted. Try again.");
        } catch (IOException failure) {
            throw error("GEOTAG_OCR_UNAVAILABLE", "Visible geotag OCR is unavailable on the server.");
        } finally {
            temporaryFiles.forEach(path -> { try { Files.deleteIfExists(path); } catch (IOException ignored) {} });
        }
    }

    private String runTesseract(OcrAttempt attempt, List<Path> temporaryFiles)
            throws IOException, InterruptedException {
        Path output = temporary(temporaryFiles, "ims-geotag-ocr-", ".tsv");
        Process process = new ProcessBuilder(command, attempt.image().toString(), "stdout", "-l", "eng",
                "--psm", attempt.pageSegmentationMode(), "tsv")
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .redirectOutput(output.toFile())
                .start();
        boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw error("GEOTAG_OCR_TIMEOUT", "Visible geotag reading timed out. Try a clearer image.");
        }
        if (process.exitValue() != 0)
            throw error("GEOTAG_OCR_UNAVAILABLE", "Visible geotag text could not be read from this image.");
        return Files.readString(output, StandardCharsets.UTF_8);
    }

    private static Path createEnlargedBottomRegion(Path input, List<Path> temporaryFiles) throws IOException {
        Path output = temporary(temporaryFiles, "ims-geotag-bottom-", ".png");
        if (runNative(List.of("magick", input.toString(), "-gravity", "south", "-crop", "100%x58%+0+0",
                "+repage", "-resize", "300%", "-colorspace", "Gray", output.toString()), 20)) return output;
        // Debian's ImageMagick 6 package exposes `convert`; ImageMagick 7 exposes
        // `magick`. Supporting both keeps the Docker and local paths identical.
        if (runNative(List.of("convert", input.toString(), "-gravity", "south", "-crop", "100%x58%+0+0",
                "+repage", "-resize", "300%", "-colorspace", "Gray", output.toString()), 20)) return output;
        if (!Files.isExecutable(Path.of("/usr/bin/sips"))) return null;

        int[] dimensions = sipsDimensions(input);
        if (dimensions == null || dimensions[0] < 40 || dimensions[1] < 40) return null;
        int width = dimensions[0];
        int height = dimensions[1];
        int cropHeight = Math.max(1, (int) Math.round(height * 0.58));
        int top = height - cropHeight;
        Path cropped = temporary(temporaryFiles, "ims-geotag-crop-", ".png");
        if (!runNative(List.of("/usr/bin/sips", "--cropToHeightWidth", String.valueOf(cropHeight),
                String.valueOf(width), "--cropOffset", String.valueOf(top), "0", input.toString(),
                "--out", cropped.toString()), 15)) return null;
        int targetWidth = Math.min(5000, width * 3);
        int targetHeight = Math.max(1, (int) Math.round(cropHeight * (targetWidth / (double) width)));
        if (!runNative(List.of("/usr/bin/sips", "--resampleHeightWidth", String.valueOf(targetHeight),
                String.valueOf(targetWidth), cropped.toString(), "--out", output.toString()), 15)) return null;
        return output;
    }

    private static int[] sipsDimensions(Path input) {
        try {
            Process process = new ProcessBuilder("/usr/bin/sips", "--oneLine", "--getProperty", "pixelWidth",
                    "--getProperty", "pixelHeight", input.toString()).redirectErrorStream(true).start();
            if (!process.waitFor(10, TimeUnit.SECONDS) || process.exitValue() != 0) return null;
            String result = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            Matcher width = Pattern.compile("pixelWidth:\\s*(\\d+)").matcher(result);
            Matcher height = Pattern.compile("pixelHeight:\\s*(\\d+)").matcher(result);
            return width.find() && height.find()
                    ? new int[]{Integer.parseInt(width.group(1)), Integer.parseInt(height.group(1))} : null;
        } catch (Exception unavailable) {
            return null;
        }
    }

    private static boolean runNative(List<String> command, long timeoutSeconds) {
        try {
            Process process = new ProcessBuilder(command)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            boolean completed = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!completed) process.destroyForcibly();
            return completed && process.exitValue() == 0;
        } catch (Exception unavailable) {
            return false;
        }
    }

    private static Path temporary(List<Path> files, String prefix, String suffix) throws IOException {
        Path path = Files.createTempFile(prefix, suffix);
        files.add(path);
        return path;
    }

    GeotagOcrResult parseTsv(String tsv) {
        List<String> words = new ArrayList<>();
        BigDecimal confidenceTotal = BigDecimal.ZERO;
        int confidenceCount = 0;
        String[] lines = tsv == null ? new String[0] : tsv.split("\\R");
        for (int i = 1; i < lines.length; i++) {
            String[] columns = lines[i].split("\\t", 12);
            if (columns.length < 12 || columns[11].isBlank()) continue;
            words.add(columns[11].trim());
            try {
                BigDecimal confidence = new BigDecimal(columns[10]);
                if (confidence.signum() >= 0) {
                    confidenceTotal = confidenceTotal.add(confidence);
                    confidenceCount++;
                }
            } catch (NumberFormatException ignored) {}
        }
        String fullText = normalizeCoordinateGlyphs(normalizeDigits(String.join(" ", words)))
                .replaceAll("\\s+", " ").trim();
        Matcher coordinates = COORDINATES.matcher(fullText);
        if (!coordinates.find()) {
            throw error("VISIBLE_GEOTAG_NOT_FOUND", "No readable latitude and longitude were found on the image.");
        }
        BigDecimal latitude = coordinate(coordinates.group(1), -90, 90);
        BigDecimal longitude = coordinate(coordinates.group(2), -180, 180);
        LocalDate date = parseDate(fullText);
        LocalTime time = parseTime(fullText);
        String text = fullText.length() > MAX_TEXT_LENGTH ? fullText.substring(0, MAX_TEXT_LENGTH) : fullText;
        BigDecimal confidence = confidenceCount == 0 ? null
                : confidenceTotal.divide(BigDecimal.valueOf(confidenceCount), 2, java.math.RoundingMode.HALF_UP);
        return new GeotagOcrResult(latitude, longitude, date, time, text, confidence);
    }

    private static BigDecimal coordinate(String value, int minimum, int maximum) {
        BigDecimal coordinate;
        // On a small Google camera stamp Tesseract commonly reads the decimal
        // point as ':' or ';' (for example 21:1124°). A comma is also a common
        // locale/OCR decimal separator. They are unambiguous inside a coordinate.
        String normalizedValue = value.replace(',', '.').replace(':', '.').replace(';', '.');
        try { coordinate = new BigDecimal(normalizedValue); }
        catch (NumberFormatException invalid) { throw error("VISIBLE_GEOTAG_INVALID", "The visible geotag coordinates are invalid."); }
        if (coordinate.compareTo(BigDecimal.valueOf(minimum)) < 0 || coordinate.compareTo(BigDecimal.valueOf(maximum)) > 0)
            throw error("VISIBLE_GEOTAG_INVALID", "The visible geotag coordinates are outside valid latitude/longitude ranges.");
        return coordinate;
    }

    private static LocalDate parseDate(String text) {
        Matcher matcher = DATE.matcher(text);
        if (matcher.find()) {
            String value = matcher.group(1).replace('.', '/').replace('-', '/');
            for (DateTimeFormatter formatter : List.of(
                    DateTimeFormatter.ofPattern("uuuu/M/d").withLocale(Locale.ROOT),
                    DateTimeFormatter.ofPattern("d/M/uuuu").withLocale(Locale.ROOT))) {
                try { return LocalDate.parse(value, formatter); }
                catch (DateTimeParseException ignored) {}
            }
        }
        Matcher textual = TEXT_DATE.matcher(text);
        if (textual.find()) try {
            String month = textual.group(1).substring(0, 3);
            return LocalDate.parse(month + " " + textual.group(2) + " " + textual.group(3),
                    DateTimeFormatter.ofPattern("MMM d uuuu", Locale.ENGLISH));
        } catch (DateTimeParseException ignored) {}
        return null;
    }

    private static LocalTime parseTime(String text) {
        Matcher matcher = TIME.matcher(text);
        if (!matcher.find()) return null;
        return LocalTime.of(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)),
                matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3)));
    }

    static String normalizeDigits(String value) {
        if (value == null) return "";
        StringBuilder normalized = new StringBuilder(value.length());
        value.codePoints().forEach(codePoint -> {
            int digit = Character.digit(codePoint, 10);
            if (digit >= 0) normalized.append((char) ('0' + digit));
            else normalized.appendCodePoint(codePoint);
        });
        return normalized.toString();
    }

    static String normalizeCoordinateGlyphs(String value) {
        if (value == null) return "";
        return value.replaceAll("(?i)(?<=\\d)[o](?=\\d)", "0")
                .replaceAll("(?i)(?<=\\.)[o](?=\\d)", "0");
    }

    private static String suffix(MultipartFile file) {
        String name = file == null || file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? ".img" : name.substring(dot).toLowerCase(Locale.ROOT);
        return extension.matches("\\.[a-z0-9]{1,8}") ? extension : ".img";
    }

    private static AttendanceException error(String code, String message) {
        return new AttendanceException(HttpStatus.UNPROCESSABLE_ENTITY, code, message);
    }

    private record OcrAttempt(Path image, String pageSegmentationMode) {}
}
