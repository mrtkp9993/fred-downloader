package com.example.freddownloader;

public record FredSeries(
        String id,
        String title,
        String frequency,
        String units,
        String seasonalAdjustment,
        String observationStart,
        String observationEnd,
        String lastUpdated,
        int popularity,
        String notes
) {
}
