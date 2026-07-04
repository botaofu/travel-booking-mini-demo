import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { BookingApi } from '../booking-api.service';
import { Booking, FlightSummary } from '../models';

@Component({
  selector: 'app-recent-bookings',
  imports: [DatePipe],
  templateUrl: './recent-bookings.html',
  styleUrl: './recent-bookings.css'
})
export class RecentBookings {
  private static readonly MAX_ENTRIES = 8;

  private readonly api = inject(BookingApi);

  readonly flights = input<FlightSummary[]>([]);

  readonly bookings = signal<Booking[]>([]);
  readonly error = signal<string | null>(null);

  private readonly flightNumbers = computed(
    () => new Map(this.flights().map((flight) => [flight.id, flight.flightNumber]))
  );

  constructor() {
    this.reload();
  }

  reload(): void {
    this.api.getBookings().subscribe({
      next: (bookings) => {
        this.bookings.set(bookings.slice(-RecentBookings.MAX_ENTRIES).reverse());
        this.error.set(null);
      },
      error: () => this.error.set('Could not load bookings. Check that the backend is running, then refresh.')
    });
  }

  flightNumber(flightId: number): string {
    return this.flightNumbers().get(flightId) ?? `#${flightId}`;
  }
}
