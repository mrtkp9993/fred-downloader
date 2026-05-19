package com.example.freddownloader;

public record ObservationRequest(
        String seriesId,
        String units,
        String frequency,
        String aggregationMethod,
        String sortOrder
) {
}
