package com.example.freddownloader;

import java.time.LocalDate;
import java.util.OptionalDouble;

public record FredObservation(LocalDate date, String rawValue, OptionalDouble numericValue) {
}
