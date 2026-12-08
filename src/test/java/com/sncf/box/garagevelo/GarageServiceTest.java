package com.sncf.box.garagevelo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GarageServiceTest {
    private GarageService garageService;

    @BeforeEach
    void setUp() {
        garageService = new GarageService();
    }

    @Test
    void reportsCapacityAndReservesForToday() {
        GarageAvailability before = garageService.getAvailability("gare-de-lyon", LocalDate.now().toString());

        GarageReservation reservation = garageService.reserve("gare-de-lyon", LocalDate.now().toString());
        GarageAvailability after = garageService.getAvailability("gare-de-lyon", LocalDate.now().toString());

        assertEquals(8, before.capacity());
        assertEquals(8, before.available());
        assertEquals(1, reservation.placeNumber());
        assertEquals(1, after.reserved());
        assertEquals(7, after.available());
    }

    @Test
    void reservesFutureDatesIndependently() {
        LocalDate futureDate = LocalDate.now().plusDays(10);

        GarageReservation reservation = garageService.reserve("montparnasse", futureDate.toString());

        assertEquals(futureDate, reservation.date());
        assertEquals(1, garageService.getAvailability("montparnasse", futureDate.toString()).reserved());
        assertEquals(0, garageService.getAvailability("montparnasse", LocalDate.now().toString()).reserved());
    }

    @Test
    void releasingReservationMakesItsPlaceAvailableAgain() {
        LocalDate date = LocalDate.now();
        GarageReservation reservation = garageService.reserve("lille-flandres", date.toString());

        garageService.release(reservation.id());

        assertEquals(0, garageService.getAvailability("lille-flandres", date.toString()).reserved());
        assertEquals(5, garageService.getAvailability("lille-flandres", date.toString()).available());
        assertThrows(ResponseStatusException.class, () -> garageService.release(reservation.id()));
    }

    @Test
    void refusesReservationWhenGarageIsFull() {
        LocalDate date = LocalDate.now();
        for (int i = 0; i < 8; i++) {
            garageService.reserve("gare-de-lyon", date.toString());
        }

        assertEquals(0, garageService.getAvailability("gare-de-lyon", date.toString()).available());
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> garageService.reserve("gare-de-lyon", date.toString())
        );
        assertEquals(409, exception.getStatusCode().value());
    }

    @Test
    void concurrentRequestsCannotAllocateTheLastPlaceTwice() throws Exception {
        LocalDate date = LocalDate.now();
        for (int i = 0; i < 7; i++) {
            garageService.reserve("gare-de-lyon", date.toString());
        }

        int requests = 12;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(requests);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (int i = 0; i < requests; i++) {
                results.add(executor.submit(() -> {
                    start.await();
                    try {
                        garageService.reserve("gare-de-lyon", date.toString());
                        return true;
                    } catch (ResponseStatusException exception) {
                        return false;
                    }
                }));
            }
            start.countDown();

            long successfulReservations = 0;
            for (Future<Boolean> result : results) {
                if (result.get()) successfulReservations++;
            }

            assertEquals(1, successfulReservations);
            assertEquals(8, garageService.getAvailability("gare-de-lyon", date.toString()).reserved());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void rejectsUnknownStationAndPastDate() {
        assertThrows(ResponseStatusException.class,
                () -> garageService.getAvailability("unknown-station", LocalDate.now().toString()));
        assertThrows(ResponseStatusException.class,
                () -> garageService.getAvailability("gare-de-lyon", LocalDate.now().minusDays(1).toString()));
    }
}
