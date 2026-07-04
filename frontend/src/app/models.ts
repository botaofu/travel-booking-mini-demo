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
  seatCols: number;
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

export interface BookingUpdateRequest {
  passengerName: string;
}

export interface ApiProblem {
  title: string;
  detail: string;
  status: number;
}
