/** Mirrors the backend DTOs (see backend flight/ and booking/ packages). */

export interface FlightSummary {
  id: number;
  flightNumber: string;
  origin: string;
  destination: string;
  departureTime: string;
  price: number;
  seatsTotal: number;
  seatsBooked: number;
}

export interface SeatView {
  seatNo: string;
  booked: boolean;
}

export interface FlightDetail {
  id: number;
  flightNumber: string;
  origin: string;
  destination: string;
  departureTime: string;
  price: number;
  seats: SeatView[];
}

export interface Booking {
  id: number;
  flightId: number;
  seatNo: string;
  passengerName: string;
  createdAt: string;
}

export interface BookingRequest {
  flightId: number;
  seatNo: string;
  passengerName: string;
}

/** RFC 7807 problem detail returned by the backend for errors (e.g. 409). */
export interface ApiProblem {
  title: string;
  detail: string;
  status: number;
}
