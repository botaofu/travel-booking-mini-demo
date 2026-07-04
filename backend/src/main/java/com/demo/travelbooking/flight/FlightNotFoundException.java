package com.demo.travelbooking.flight;

public class FlightNotFoundException extends RuntimeException {

    public FlightNotFoundException(long flightId) {
        super("Flight " + flightId + " does not exist");
    }
}
