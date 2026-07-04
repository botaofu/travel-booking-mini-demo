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

    /** Canonical seat number, e.g. row 2 + column 0 -> "2A". */
    public static String seatNo(int row, int col) {
        return row + String.valueOf((char) ('A' + col));
    }

    public boolean hasSeat(int row, int col) {
        return row >= 1 && row <= seatRows && col >= 0 && col < seatCols;
    }
}
