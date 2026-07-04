package com.demo.travelbooking.flight;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flights")
@Tag(name = "Flights", description = "Browse flights and seat availability")
public class FlightController {

    private final FlightService flightService;

    public FlightController(FlightService flightService) {
        this.flightService = flightService;
    }

    @GetMapping
    @Operation(summary = "List all flights with seat availability counts")
    public List<FlightSummary> getFlights() {
        return flightService.getFlights();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one flight including the full seat map")
    public FlightDetail getFlight(@PathVariable long id) {
        return flightService.getFlightDetail(id);
    }
}
