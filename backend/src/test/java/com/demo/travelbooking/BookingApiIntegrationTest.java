package com.demo.travelbooking;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookingApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void listFlights_returnsSeededFlightsWithSeatCounts() throws Exception {
        mvc.perform(get("/api/flights"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].flightNumber").value("LH1234"))
                .andExpect(jsonPath("$[0].origin").value("MUC"))
                .andExpect(jsonPath("$[0].destination").value("BER"))
                .andExpect(jsonPath("$[0].seatsTotal").value(20))
                .andExpect(jsonPath("$[0].seatsBooked").value(2));
    }

    @Test
    void flightDetail_containsFullSeatMapWithBookedFlags() throws Exception {
        mvc.perform(get("/api/flights/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flightNumber").value("LH1234"))
                .andExpect(jsonPath("$.seatCols").value(4))
                .andExpect(jsonPath("$.seats", hasSize(20)))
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

    @Test
    void createBooking_lowercaseSeat_isStoredInCanonicalForm() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId": 3, "seatNo": "3c", "passengerName": "Lower Case"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seatNo").value("3C"));
    }

    @Test
    void createBooking_zeroPaddedSeat_cannotBypassUniqueConstraint() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId": 3, "seatNo": "4A", "passengerName": "First User"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seatNo").value("4A"));
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId": 3, "seatNo": "04A", "passengerName": "Second User"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void createBooking_passengerNameIsTrimmed() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId": 3, "seatNo": "5A", "passengerName": "  Trimmed Name  "}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.passengerName").value("Trimmed Name"));
    }

    @Test
    void updateBookingPassengerName_returnsUpdatedBooking() throws Exception {
        mvc.perform(patch("/api/bookings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"passengerName": "  Alice Updated  "}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.flightId").value(1))
                .andExpect(jsonPath("$.seatNo").value("1A"))
                .andExpect(jsonPath("$.passengerName").value("Alice Updated"));
    }

    @Test
    void updateBooking_unknownBooking_returns404() throws Exception {
        mvc.perform(patch("/api/bookings/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"passengerName": "Nobody"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Booking not found"));
    }

    @Test
    void updateBooking_invalidPayload_returns400() throws Exception {
        mvc.perform(patch("/api/bookings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"passengerName": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.detail").value(containsString("passengerName")));
    }

    @Test
    void cancelBooking_existingBooking_returns204AndFreesSeat() throws Exception {
        mvc.perform(delete("/api/bookings/1"))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId": 1, "seatNo": "1A", "passengerName": "New Passenger"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seatNo").value("1A"));
    }

    @Test
    void cancelBooking_unknownBooking_returns404() throws Exception {
        mvc.perform(delete("/api/bookings/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Booking not found"));
    }

    @Test
    void cors_allowsLocalhostPatchPreflight() throws Exception {
        mvc.perform(options("/api/bookings/1")
                        .header("Origin", "http://127.0.0.1:4201")
                        .header("Access-Control-Request-Method", "PATCH")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:4201"))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("PATCH")));
    }

    @Test
    void cors_allowsLocalhostDeletePreflight() throws Exception {
        mvc.perform(options("/api/bookings/1")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "DELETE")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("DELETE")));
    }
}
