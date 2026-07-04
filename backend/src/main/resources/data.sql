INSERT INTO flight (flight_number, origin, destination, departure_time, price, seat_rows, seat_cols) VALUES
    ('LH1234', 'MUC', 'BER', '2026-08-01 09:15:00', 89.99, 5, 4),
    ('LH2043', 'MUC', 'CDG', '2026-08-01 14:30:00', 129.50, 5, 4),
    ('EW8821', 'BER', 'BCN', '2026-08-02 07:45:00', 74.00, 5, 4),
    ('LH1010', 'FRA', 'MUC', '2026-08-02 18:20:00', 99.00, 5, 4);

INSERT INTO booking (flight_id, seat_no, passenger_name) VALUES
    (1, '1A', 'Alice Example'),
    (1, '2C', 'Bob Example'),
    (2, '3B', 'Carol Example');
