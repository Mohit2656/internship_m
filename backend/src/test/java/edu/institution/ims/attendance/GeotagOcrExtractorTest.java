package edu.institution.ims.attendance;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeotagOcrExtractorTest {
    private final GeotagOcrExtractor extractor = new GeotagOcrExtractor("tesseract", 5);

    @Test
    void readsVisibleCoordinatesDateAndTimeIncludingNonLatinDigits() {
        String tsv = "level\tpage_num\tblock_num\tpar_num\tline_num\tword_num\tleft\ttop\twidth\theight\tconf\ttext\n"
                + word("Latitude:") + word("١٨.٥٢٠٤٠٠") + word("Longitude:") + word("٧٣.٨٥٦٧٠٠")
                + word("١٨/٠٩/٢٠٢٦") + word("١٠:٣٠");

        GeotagOcrResult result = extractor.parseTsv(tsv);

        assertThat(result.latitude()).isEqualByComparingTo(new BigDecimal("18.520400"));
        assertThat(result.longitude()).isEqualByComparingTo(new BigDecimal("73.856700"));
        assertThat(result.captureDate()).isEqualTo(LocalDate.of(2026, 9, 18));
        assertThat(result.captureTime()).isEqualTo(LocalTime.of(10, 30));
        assertThat(result.confidence()).isEqualByComparingTo(new BigDecimal("95.00"));
    }

    @Test
    void rejectsTextWithoutAVisibleCoordinatePair() {
        assertThatThrownBy(() -> extractor.parseTsv(
                "level\tpage_num\tblock_num\tpar_num\tline_num\tword_num\tleft\ttop\twidth\theight\tconf\ttext\n" + word("No-location")))
                .isInstanceOf(AttendanceException.class)
                .hasMessageContaining("No readable latitude and longitude");
    }

    @Test
    void readsGoogleCameraStampCoordinateAndEnglishDateFormat() {
        String tsv = "level\tpage_num\tblock_num\tpar_num\tline_num\tword_num\tleft\ttop\twidth\theight\tconf\ttext\n"
                + word("Michan") + word("Society,") + word("Nagpur")
                + word("21.1124°,") + word("79.0720°")
                + word("Tue,") + word("Dec") + word("1,") + word("2026,") + word("02:45,")
                + word("GMT") + word("+5:30");

        GeotagOcrResult result = extractor.parseTsv(tsv);

        assertThat(result.latitude()).isEqualByComparingTo("21.1124");
        assertThat(result.longitude()).isEqualByComparingTo("79.0720");
        assertThat(result.captureDate()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(result.captureTime()).isEqualTo(LocalTime.of(2, 45));
    }

    @Test
    void acceptsColonMisreadAsLatitudeDecimalPointByTesseract() {
        String tsv = "level\tpage_num\tblock_num\tpar_num\tline_num\tword_num\tleft\ttop\twidth\theight\tconf\ttext\n"
                + word("21:1124°,") + word("79.0720°")
                + word("Tue,") + word("Dec") + word("1,") + word("2026,") + word("02:45");

        GeotagOcrResult result = extractor.parseTsv(tsv);

        assertThat(result.latitude()).isEqualByComparingTo("21.1124");
        assertThat(result.longitude()).isEqualByComparingTo("79.0720");
    }

    private static String word(String text) {
        return "5\t1\t1\t1\t1\t1\t0\t0\t10\t10\t95\t" + text + "\n";
    }
}
