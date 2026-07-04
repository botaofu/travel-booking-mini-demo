package com.demo.travelbooking.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BookingRequest(
        @NotNull(message = "flightId is required")
        Long flightId,

        @NotBlank(message = "seatNo is required")
        @Pattern(regexp = "\\d{1,2}[A-Za-z]", message = "seatNo must be a row number followed by a seat letter, e.g. 3C")
        String seatNo,

        @NotBlank(message = "passengerName is required")
        @Size(max = 100, message = "passengerName must not exceed 100 characters")
        String passengerName) {
}
