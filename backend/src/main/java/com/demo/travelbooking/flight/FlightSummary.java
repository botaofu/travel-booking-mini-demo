package com.demo.travelbooking.flight;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FlightSummary(
        long id,
        String flightNumber,
        String origin,
        String destination,
        LocalDateTime departureTime,
        BigDecimal price,
        int seatsTotal,
        int seatsBooked) {
}
