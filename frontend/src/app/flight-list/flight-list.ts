import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, signal, viewChild } from '@angular/core';
import { BookingApi } from '../booking-api.service';
import { FlightSummary } from '../models';
import { RecentBookings } from '../recent-bookings/recent-bookings';
import { SeatMap } from '../seat-map/seat-map';

@Component({
  selector: 'app-flight-list',
  imports: [DatePipe, CurrencyPipe, SeatMap, RecentBookings],
  templateUrl: './flight-list.html',
  styleUrl: './flight-list.css',
})
export class FlightList {
  private readonly api = inject(BookingApi);

  private readonly recentBookings = viewChild.required(RecentBookings);
  private readonly seatMap = viewChild(SeatMap);

  readonly flights = signal<FlightSummary[]>([]);
  readonly selectedFlightId = signal<number | null>(null);
  readonly error = signal<string | null>(null);

  constructor() {
    this.loadFlights();
  }

  loadFlights(): void {
    this.api.getFlights().subscribe({
      next: (flights) => {
        this.flights.set(flights);
        this.error.set(null);
      },
      error: () => this.error.set('Could not load flights. Is the backend running on port 8080?'),
    });
  }

  select(flight: FlightSummary): void {
    this.selectedFlightId.set(this.selectedFlightId() === flight.id ? null : flight.id);
  }

  onBooked(): void {
    this.loadFlights();
    this.recentBookings().reload();
  }

  onBookingsChanged(): void {
    this.loadFlights();
    this.seatMap()?.refresh();
  }
}
