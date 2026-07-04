package com.demo.travelbooking.flight;

import com.demo.travelbooking.booking.BookingRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class FlightService {

    private final FlightRepository flightRepository;
    private final BookingRepository bookingRepository;

    public FlightService(FlightRepository flightRepository, BookingRepository bookingRepository) {
        this.flightRepository = flightRepository;
        this.bookingRepository = bookingRepository;
    }

    public List<FlightSummary> getFlights() {
        return flightRepository.findAllSummaries();
    }

    public FlightDetail getFlightDetail(long flightId) {
        Flight flight = flightRepository.findById(flightId)
                .orElseThrow(() -> new FlightNotFoundException(flightId));
        Set<String> bookedSeats = bookingRepository.findBookedSeatNos(flightId);

        List<SeatView> seats = new ArrayList<>();
        for (int row = 1; row <= flight.seatRows(); row++) {
            for (int col = 0; col < flight.seatCols(); col++) {
                String seatNo = Flight.seatNo(row, col);
                seats.add(new SeatView(seatNo, bookedSeats.contains(seatNo)));
            }
        }
        return new FlightDetail(flight.id(), flight.flightNumber(), flight.origin(), flight.destination(),
                flight.departureTime(), flight.price(), flight.seatCols(), seats);
    }
}
