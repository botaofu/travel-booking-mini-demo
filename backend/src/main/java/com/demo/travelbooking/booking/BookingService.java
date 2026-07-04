package com.demo.travelbooking.booking;

import com.demo.travelbooking.flight.Flight;
import com.demo.travelbooking.flight.FlightNotFoundException;
import com.demo.travelbooking.flight.FlightRepository;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final FlightRepository flightRepository;

    public BookingService(BookingRepository bookingRepository, FlightRepository flightRepository) {
        this.bookingRepository = bookingRepository;
        this.flightRepository = flightRepository;
    }

    @Transactional
    public Booking book(BookingRequest request) {
        Flight flight = flightRepository.findById(request.flightId())
                .orElseThrow(() -> new FlightNotFoundException(request.flightId()));

        String seatNo = canonicalSeatNo(flight, request.seatNo());
        try {
            return bookingRepository.insert(flight.id(), seatNo, request.passengerName().trim());
        } catch (DuplicateKeyException e) {
            throw new SeatAlreadyBookedException(flight.id(), seatNo);
        }
    }

    @Transactional(readOnly = true)
    public List<Booking> getBookings() {
        return bookingRepository.findAll();
    }

    // "02a" -> "2A": the UNIQUE constraint only holds if one physical seat
    // always maps to one string.
    private String canonicalSeatNo(Flight flight, String rawSeatNo) {
        int row = Integer.parseInt(rawSeatNo.substring(0, rawSeatNo.length() - 1));
        int col = Character.toUpperCase(rawSeatNo.charAt(rawSeatNo.length() - 1)) - 'A';
        if (!flight.hasSeat(row, col)) {
            throw new InvalidSeatException(rawSeatNo, flight.flightNumber());
        }
        return Flight.seatNo(row, col);
    }
}
