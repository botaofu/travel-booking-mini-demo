package com.demo.travelbooking.booking;

import java.time.LocalDateTime;

public record Booking(
        long id,
        long flightId,
        String seatNo,
        String passengerName,
        LocalDateTime createdAt) {
}
