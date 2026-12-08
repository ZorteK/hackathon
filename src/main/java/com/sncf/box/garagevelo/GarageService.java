package com.sncf.box.garagevelo;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class GarageService {
    private final List<GarageStation> stations = List.of(
            new GarageStation("gare-de-lyon", "Paris Gare de Lyon", "Paris", 8),
            new GarageStation("montparnasse", "Paris Montparnasse", "Paris", 6),
            new GarageStation("lille-flandres", "Lille Flandres", "Lille", 5),
            new GarageStation("strasbourg", "Strasbourg", "Strasbourg", 4)
    );
    private final Map<UUID, GarageReservation> activeReservations = new LinkedHashMap<>();
    private final Map<UUID, GarageReservation> releasedReservations = new LinkedHashMap<>();

    public List<GarageStation> getStations() {
        return stations;
    }

    public synchronized GarageAvailability getAvailability(String stationId, String dateText) {
        GarageStation station = requireStation(stationId);
        LocalDate date = parseDate(dateText);
        validateDate(date);
        int reserved = (int) activeReservations.values().stream()
                .filter(reservation -> reservation.stationId().equals(stationId)
                        && reservation.date().equals(date))
                .count();
        return new GarageAvailability(
                station.id(), station.name(), date, station.capacity(), reserved, station.capacity() - reserved
        );
    }

    public synchronized GarageReservation reserve(String stationId, String dateText) {
        GarageAvailability availability = getAvailability(stationId, dateText);
        if (availability.available() == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce garage est complet pour cette date.");
        }

        int placeNumber = 1;
        while (isPlaceOccupied(stationId, availability.date(), placeNumber)) {
            placeNumber++;
        }
        GarageReservation reservation = new GarageReservation(
                UUID.randomUUID(), stationId, availability.stationName(), availability.date(), placeNumber
        );
        activeReservations.put(reservation.id(), reservation);
        return reservation;
    }

    public synchronized GarageReservation release(UUID reservationId) {
        GarageReservation reservation = activeReservations.remove(reservationId);
        if (reservation != null) {
            releasedReservations.put(reservationId, reservation);
            return reservation;
        }
        if (releasedReservations.containsKey(reservationId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette réservation a déjà été libérée.");
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cette réservation n’existe pas.");
    }

    public synchronized List<GarageReservation> getActiveReservations() {
        return activeReservations.values().stream()
                .sorted(Comparator.comparing(GarageReservation::date)
                        .thenComparing(GarageReservation::stationName)
                        .thenComparingInt(GarageReservation::placeNumber))
                .toList();
    }

    private boolean isPlaceOccupied(String stationId, LocalDate date, int placeNumber) {
        return activeReservations.values().stream()
                .anyMatch(reservation -> reservation.stationId().equals(stationId)
                        && reservation.date().equals(date)
                        && reservation.placeNumber() == placeNumber);
    }

    private GarageStation requireStation(String stationId) {
        return stations.stream()
                .filter(station -> station.id().equals(stationId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "La gare sélectionnée n’est pas valide."
                ));
    }

    private LocalDate parseDate(String dateText) {
        try {
            return LocalDate.parse(dateText);
        } catch (DateTimeParseException | NullPointerException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date doit être une date valide (AAAA-MM-JJ).");
        }
    }

    private void validateDate(LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date ne peut pas être dans le passé.");
        }
    }
}
