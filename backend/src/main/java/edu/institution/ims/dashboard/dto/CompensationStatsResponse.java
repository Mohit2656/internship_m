package edu.institution.ims.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record CompensationStatsResponse(
        BigDecimal totalStipend,
        BigDecimal highestStipend,
        BigDecimal lowestStipend,
        long ppoStudentsCount,
        long ppoOffersCount,
        BigDecimal totalPpoPackage,
        BigDecimal highestPpoPackage,
        BigDecimal lowestPpoPackage,
        BigDecimal averagePpoPackage,
        long stipendStudentsCount,
        long paidInternshipsCount,
        long totalStudentsInSession,
        Map<String, List<ChartSlice>> chartDistributions
) {
    public record ChartSlice(
            String id,
            String label,
            BigDecimal value,
            long count,
            double percentage,
            String color,
            String formattedValue,
            String tooltipText
    ) {}
}
