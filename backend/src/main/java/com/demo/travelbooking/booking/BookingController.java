package com.demo.travelbooking.booking;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings", description = "Manage seat bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @Operation(summary = "Book a seat", description = "Returns 409 Conflict if the seat is already booked")
    public ResponseEntity<Booking> createBooking(@Valid @RequestBody BookingRequest request) {
        Booking booking = bookingService.book(request);
        return ResponseEntity
                .created(URI.create("/api/bookings/" + booking.id()))
                .body(booking);
    }

    @GetMapping
    @Operation(summary = "List all bookings")
    public List<Booking> getBookings() {
        return bookingService.getBookings();
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update a booking passenger")
    public Booking updateBooking(@PathVariable long id, @Valid @RequestBody BookingUpdateRequest request) {
        return bookingService.updatePassengerName(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel a booking")
    public ResponseEntity<Void> cancelBooking(@PathVariable long id) {
        bookingService.cancel(id);
        return ResponseEntity.noContent().build();
    }
}
