package com.demo.travelbooking.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookingUpdateRequest(
        @NotBlank(message = "passengerName is required")
        @Size(max = 100, message = "passengerName must be at most 100 characters")
        String passengerName) {
}
