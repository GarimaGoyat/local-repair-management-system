package com.localrepair.model;

import java.time.LocalTime;

public record AvailabilityWindow(LocalTime start, LocalTime end) {
}
