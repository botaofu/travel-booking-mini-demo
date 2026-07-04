package com.demo.travelbooking.flight;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record FlightDetail(
        long id,
        String flightNumber,
        String origin,
        String destination,
        LocalDateTime departureTime,
        BigDecimal price,
        int seatCols,
        List<SeatView> seats) {
}
