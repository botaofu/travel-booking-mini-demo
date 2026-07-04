package com.demo.travelbooking.booking;

public class SeatAlreadyBookedException extends RuntimeException {

    public SeatAlreadyBookedException(long flightId, String seatNo) {
        super("Seat " + seatNo + " on flight " + flightId + " is already booked");
    }
}
