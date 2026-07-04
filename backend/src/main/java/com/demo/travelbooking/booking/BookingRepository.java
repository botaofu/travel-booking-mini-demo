package com.demo.travelbooking.booking;

import java.sql.PreparedStatement;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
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

    /**
     * Inserts a booking row. Throws {@link org.springframework.dao.DuplicateKeyException}
     * if the (flight_id, seat_no) UNIQUE constraint is violated, i.e. the seat is taken.
     */
    public Booking insert(long flightId, String seatNo, String passengerName) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            // name the key column explicitly: with RETURN_GENERATED_KEYS, H2 would
            // also return created_at (any column with a default) and getKey() fails
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO booking (flight_id, seat_no, passenger_name) VALUES (?, ?, ?)",
                    new String[] {"id"});
            ps.setLong(1, flightId);
            ps.setString(2, seatNo);
            ps.setString(3, passengerName);
            return ps;
        }, keyHolder);

        long id = Objects.requireNonNull(keyHolder.getKey(), "no generated key returned").longValue();
        return findById(id);
    }

    public Set<String> findBookedSeatNos(long flightId) {
        return new HashSet<>(jdbc.queryForList(
                "SELECT seat_no FROM booking WHERE flight_id = ?", String.class, flightId));
    }

    public List<Booking> findAll() {
        return jdbc.query("SELECT * FROM booking ORDER BY created_at, id", BOOKING_MAPPER);
    }

    private Booking findById(long id) {
        return jdbc.queryForObject("SELECT * FROM booking WHERE id = ?", BOOKING_MAPPER, id);
    }
}
