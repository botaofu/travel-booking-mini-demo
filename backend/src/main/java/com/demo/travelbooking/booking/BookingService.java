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

    /**
     * Books a seat. Double-booking is prevented by the UNIQUE (flight_id, seat_no)
     * constraint: we insert directly instead of check-then-insert (which would leave
     * a race window between the check and the insert), and translate the constraint
     * violation into a domain exception that the API maps to 409 Conflict.
     */
    @Transactional
    public Booking book(BookingRequest request) {
        Flight flight = flightRepository.findById(request.flightId())
                .orElseThrow(() -> new FlightNotFoundException(request.flightId()));

        String seatNo = request.seatNo().toUpperCase();
        if (!seatExistsOnFlight(flight, seatNo)) {
            throw new IllegalArgumentException(
                    "Seat " + seatNo + " does not exist on flight " + flight.flightNumber());
        }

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

    private boolean seatExistsOnFlight(Flight flight, String seatNo) {
        int row = Integer.parseInt(seatNo.substring(0, seatNo.length() - 1));
        int col = seatNo.charAt(seatNo.length() - 1) - 'A';
        return row >= 1 && row <= flight.seatRows() && col >= 0 && col < flight.seatCols();
    }
}
