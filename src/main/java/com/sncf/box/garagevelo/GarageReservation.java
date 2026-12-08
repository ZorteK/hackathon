package com.sncf.box.garagevelo;

import java.time.LocalDate;
import java.util.UUID;

public record GarageReservation(
        UUID id,
        String stationId,
        String stationName,
        LocalDate date,
        int placeNumber
) {
}
