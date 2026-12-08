package com.sncf.box.garagevelo;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class GarageController {
    private final GarageService garageService;

    public GarageController(GarageService garageService) {
        this.garageService = garageService;
    }

    @GetMapping("/stations")
    public List<GarageStation> getStations() {
        return garageService.getStations();
    }

    @GetMapping("/availability")
    public GarageAvailability getAvailability(
            @RequestParam String stationId,
            @RequestParam String date
    ) {
        return garageService.getAvailability(stationId, date);
    }

    @GetMapping("/reservations")
    public List<GarageReservation> getActiveReservations() {
        return garageService.getActiveReservations();
    }

    @PostMapping("/reservations")
    public GarageReservation reserve(@RequestBody ReservationRequest request) {
        return garageService.reserve(request.stationId(), request.date());
    }

    @DeleteMapping("/reservations/{id}")
    public GarageReservation release(@PathVariable UUID id) {
        return garageService.release(id);
    }

    public record ReservationRequest(String stationId, String date) {
    }
}
