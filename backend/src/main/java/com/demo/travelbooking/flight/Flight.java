package com.demo.travelbooking.flight;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Flight(
        long id,
        String flightNumber,
        String origin,
        String destination,
        LocalDateTime departureTime,
        BigDecimal price,
        int seatRows,
        int seatCols) {
}
