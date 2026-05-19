package com.example.freddownloader;

import java.util.List;

public record ObservationResult(FredSeries series, ObservationRequest request, List<FredObservation> observations) {
}
