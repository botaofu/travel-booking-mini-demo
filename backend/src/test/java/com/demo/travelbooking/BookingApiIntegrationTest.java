package com.demo.travelbooking;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Full-stack API tests through the MVC layer against the seeded H2 database.
 * {@code @Transactional} rolls each test back so tests cannot affect each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookingApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    // --- GET /api/flights -------------------------------------------------

    @Test
    void listFlights_returnsSeededFlightsWithSeatCounts() throws Exception {
        mvc.perform(get("/api/flights"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                // first flight by departure time is LH1234 with 2 seeded bookings
                .andExpect(jsonPath("$[0].flightNumber").value("LH1234"))
                .andExpect(jsonPath("$[0].origin").value("MUC"))
                .andExpect(jsonPath("$[0].destination").value("BER"))
                .andExpect(jsonPath("$[0].seatsTotal").value(20))
                .andExpect(jsonPath("$[0].seatsBooked").value(2));
    }

    // --- GET /api/flights/{id} --------------------------------------------

    @Test
    void flightDetail_containsFullSeatMapWithBookedFlags() throws Exception {
        mvc.perform(get("/api/flights/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flightNumber").value("LH1234"))
                .andExpect(jsonPath("$.seats", hasSize(20)))
                // seat 1A is seeded as booked, 1B is free
                .andExpect(jsonPath("$.seats[0].seatNo").value("1A"))
                .andExpect(jsonPath("$.seats[0].booked").value(true))
                .andExpect(jsonPath("$.seats[1].seatNo").value("1B"))
                .andExpect(jsonPath("$.seats[1].booked").value(false));
    }

    @Test
    void flightDetail_unknownFlight_returns404() throws Exception {
        mvc.perform(get("/api/flights/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Flight not found"));
    }

    // --- POST /api/bookings -----------------------------------------------

    @Test
    void createBooking_freeSeat_returns201WithLocation() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId": 1, "seatNo": "3A", "passengerName": "Test User"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/bookings/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.flightId").value(1))
                .andExpect(jsonPath("$.seatNo").value("3A"))
                .andExpect(jsonPath("$.passengerName").value("Test User"));
    }

    @Test
    void createBooking_seatAlreadyBooked_returns409() throws Exception {
        // seat 1A on flight 1 is seeded as booked
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId": 1, "seatNo": "1A", "passengerName": "Late Comer"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Seat already booked"))
                .andExpect(jsonPath("$.detail").value(containsString("1A")));
    }

    @Test
    void createBooking_sameSeatTwice_secondAttemptIs409() throws Exception {
        String body = """
                {"flightId": 4, "seatNo": "2B", "passengerName": "First User"}
                """;
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void createBooking_unknownFlight_returns404() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId": 999, "seatNo": "1A", "passengerName": "Nobody"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void createBooking_seatOutsideSeatMap_returns400() throws Exception {
        // flight 1 only has rows 1-5, so row 9 does not exist
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId": 1, "seatNo": "9A", "passengerName": "Test User"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("9A")));
    }

    @Test
    void createBooking_invalidPayload_returns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId": 1, "seatNo": "not-a-seat", "passengerName": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.detail").value(containsString("seatNo")))
                .andExpect(jsonPath("$.detail").value(containsString("passengerName")));
    }
}
