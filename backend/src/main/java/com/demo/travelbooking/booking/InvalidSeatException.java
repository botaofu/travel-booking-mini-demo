package com.demo.travelbooking.booking;

public class InvalidSeatException extends RuntimeException {

    public InvalidSeatException(String seatNo, String flightNumber) {
        super("Seat " + seatNo + " does not exist on flight " + flightNumber);
    }
}
