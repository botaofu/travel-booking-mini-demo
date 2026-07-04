package com.demo.travelbooking.booking;

import java.sql.PreparedStatement;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class BookingRepository {

    private static final RowMapper<Booking> BOOKING_MAPPER = (rs, rowNum) -> new Booking(
            rs.getLong("id"),
            rs.getLong("flight_id"),
            rs.getString("seat_no"),
            rs.getString("passenger_name"),
            rs.getTimestamp("created_at").toLocalDateTime());

    private final JdbcTemplate jdbc;

    public BookingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Booking insert(long flightId, String seatNo, String passengerName) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO booking (flight_id, seat_no, passenger_name) VALUES (?, ?, ?)",
                    new String[] {"id"});
            ps.setLong(1, flightId);
            ps.setString(2, seatNo);
            ps.setString(3, passengerName);
            return ps;
        }, keyHolder);

        long id = Objects.requireNonNull(keyHolder.getKey(), "no generated key returned").longValue();
        return findById(id).orElseThrow(() -> new BookingNotFoundException(id));
    }

    public Set<String> findBookedSeatNos(long flightId) {
        return new HashSet<>(jdbc.queryForList(
                "SELECT seat_no FROM booking WHERE flight_id = ?", String.class, flightId));
    }

    public List<Booking> findAll() {
        return jdbc.query("SELECT * FROM booking ORDER BY created_at, id", BOOKING_MAPPER);
    }

    public Optional<Booking> findById(long id) {
        try {
            return Optional.ofNullable(jdbc.queryForObject("SELECT * FROM booking WHERE id = ?", BOOKING_MAPPER, id));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public Optional<Booking> updatePassengerName(long id, String passengerName) {
        int updated = jdbc.update("UPDATE booking SET passenger_name = ? WHERE id = ?", passengerName, id);
        if (updated == 0) {
            return Optional.empty();
        }
        return findById(id);
    }

    public boolean deleteById(long id) {
        return jdbc.update("DELETE FROM booking WHERE id = ?", id) > 0;
    }
}
