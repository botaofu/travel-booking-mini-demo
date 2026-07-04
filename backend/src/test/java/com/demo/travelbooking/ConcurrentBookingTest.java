package com.demo.travelbooking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The core scenario of this demo: many clients race for the same seat over
 * real HTTP, and the database UNIQUE constraint guarantees exactly one wins.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConcurrentBookingTest {

    private static final int ATTEMPTS = 20;

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void twentyConcurrentRequestsForSameSeat_exactlyOneSucceeds() throws Exception {
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finished = new CountDownLatch(ATTEMPTS);
        ConcurrentLinkedQueue<Integer> statusCodes = new ConcurrentLinkedQueue<>();

        ExecutorService pool = Executors.newFixedThreadPool(ATTEMPTS);
        try {
            for (int i = 0; i < ATTEMPTS; i++) {
                final int passenger = i;
                pool.submit(() -> {
                    try {
                        startGun.await(); // line all threads up, then fire at once
                        statusCodes.add(postBooking(3L, "5D", "Passenger " + passenger));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        finished.countDown();
                    }
                });
            }

            startGun.countDown();
            assertTrue(finished.await(30, TimeUnit.SECONDS), "requests did not finish in time");
        } finally {
            pool.shutdownNow();
        }

        long created = statusCodes.stream().filter(status -> status == 201).count();
        long conflicts = statusCodes.stream().filter(status -> status == 409).count();

        assertEquals(ATTEMPTS, statusCodes.size(), "every request must produce a response");
        assertEquals(1, created, "exactly one booking must succeed");
        assertEquals(ATTEMPTS - 1, conflicts, "all other requests must get 409 Conflict");

        Integer rows = jdbc.queryForObject(
                "SELECT COUNT(*) FROM booking WHERE flight_id = 3 AND seat_no = '5D'", Integer.class);
        assertEquals(1, rows, "the database must contain exactly one booking for the seat");
    }

    private int postBooking(long flightId, String seatNo, String passengerName) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = """
                {"flightId": %d, "seatNo": "%s", "passengerName": "%s"}
                """.formatted(flightId, seatNo, passengerName);
        ResponseEntity<String> response =
                rest.postForEntity("/api/bookings", new HttpEntity<>(body, headers), String.class);
        return response.getStatusCode().value();
    }
}
