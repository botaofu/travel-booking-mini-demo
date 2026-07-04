package com.demo.travelbooking.flight;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class FlightRepository {

    private static final RowMapper<Flight> FLIGHT_MAPPER = (rs, rowNum) -> new Flight(
            rs.getLong("id"),
            rs.getString("flight_number"),
            rs.getString("origin"),
            rs.getString("destination"),
            rs.getTimestamp("departure_time").toLocalDateTime(),
            rs.getBigDecimal("price"),
            rs.getInt("seat_rows"),
            rs.getInt("seat_cols"));

    private static final RowMapper<FlightSummary> SUMMARY_MAPPER = (rs, rowNum) -> new FlightSummary(
            rs.getLong("id"),
            rs.getString("flight_number"),
            rs.getString("origin"),
            rs.getString("destination"),
            rs.getTimestamp("departure_time").toLocalDateTime(),
            rs.getBigDecimal("price"),
            rs.getInt("seats_total"),
            rs.getInt("seats_booked"));

    private final JdbcTemplate jdbc;

    public FlightRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<FlightSummary> findAllSummaries() {
        return jdbc.query("""
                SELECT f.id, f.flight_number, f.origin, f.destination, f.departure_time, f.price,
                       f.seat_rows * f.seat_cols AS seats_total,
                       COUNT(b.id)               AS seats_booked
                FROM flight f
                         LEFT JOIN booking b ON b.flight_id = f.id
                GROUP BY f.id, f.flight_number, f.origin, f.destination, f.departure_time, f.price,
                         f.seat_rows, f.seat_cols
                ORDER BY f.departure_time
                """, SUMMARY_MAPPER);
    }

    public Optional<Flight> findById(long id) {
        return jdbc.query("SELECT * FROM flight WHERE id = ?", FLIGHT_MAPPER, id)
                .stream()
                .findFirst();
    }
}
