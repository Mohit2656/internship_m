package edu.institution.ims.attendance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record GeotagOcrResult(
        BigDecimal latitude,
        BigDecimal longitude,
        LocalDate captureDate,
        LocalTime captureTime,
        String extractedText,
        BigDecimal confidence
) {}
