package com.sncf.box.garagevelo;

import java.time.LocalDate;

public record GarageAvailability(
        String stationId,
        String stationName,
        LocalDate date,
        int capacity,
        int reserved,
        int available
) {
}
