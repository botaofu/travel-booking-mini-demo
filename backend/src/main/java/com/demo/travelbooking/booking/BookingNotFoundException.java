package com.demo.travelbooking.booking;

public class BookingNotFoundException extends RuntimeException {

    public BookingNotFoundException(long bookingId) {
        super("Booking " + bookingId + " was not found");
    }
}
