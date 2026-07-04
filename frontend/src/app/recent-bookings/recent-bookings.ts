import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { BookingApi } from '../booking-api.service';
import { ApiProblem, Booking, FlightSummary } from '../models';

@Component({
  selector: 'app-recent-bookings',
  imports: [DatePipe, FormsModule],
  templateUrl: './recent-bookings.html',
  styleUrl: './recent-bookings.css',
})
export class RecentBookings {
  private static readonly MAX_ENTRIES = 8;

  private readonly api = inject(BookingApi);

  readonly flights = input<FlightSummary[]>([]);
  readonly changed = output<void>();

  readonly bookings = signal<Booking[]>([]);
  readonly error = signal<string | null>(null);
  readonly message = signal<{ kind: 'success' | 'error'; text: string } | null>(null);
  readonly editingId = signal<number | null>(null);
  readonly editPassengerName = signal('');
  readonly busyId = signal<number | null>(null);

  private readonly flightNumbers = computed(
    () => new Map(this.flights().map((flight) => [flight.id, flight.flightNumber])),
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
      error: () =>
        this.error.set('Could not load bookings. Check that the backend is running, then refresh.'),
    });
  }

  flightNumber(flightId: number): string {
    return this.flightNumbers().get(flightId) ?? `#${flightId}`;
  }

  startEdit(booking: Booking): void {
    this.editingId.set(booking.id);
    this.editPassengerName.set(booking.passengerName);
    this.message.set(null);
  }

  closeEdit(): void {
    this.editingId.set(null);
    this.editPassengerName.set('');
  }

  saveEdit(booking: Booking): void {
    const passengerName = this.editPassengerName().trim();
    if (!passengerName || this.busyId() === booking.id) {
      return;
    }

    this.busyId.set(booking.id);
    this.api.updateBooking(booking.id, { passengerName }).subscribe({
      next: () => this.finishChange('Passenger updated.'),
      error: (err: unknown) =>
        this.failChange(this.actionError('Could not update the passenger name', err)),
    });
  }

  cancelBooking(booking: Booking): void {
    if (this.busyId() === booking.id) {
      return;
    }

    this.busyId.set(booking.id);
    this.api.deleteBooking(booking.id).subscribe({
      next: () => this.finishChange(`Booking for seat ${booking.seatNo} cancelled.`),
      error: (err: unknown) =>
        this.failChange(this.actionError('Could not cancel the booking', err)),
    });
  }

  private finishChange(text: string): void {
    this.busyId.set(null);
    this.closeEdit();
    this.message.set({ kind: 'success', text });
    this.reload();
    this.changed.emit();
  }

  private failChange(text: string): void {
    this.busyId.set(null);
    this.message.set({ kind: 'error', text });
  }

  private actionError(action: string, err: unknown): string {
    if (!(err instanceof HttpErrorResponse)) {
      return `${action}.`;
    }

    const status = err.status > 0 ? ` (${err.status})` : '';
    const detail = this.responseDetail(err.error);
    return detail ? `${action}${status}: ${detail}.` : `${action}${status}.`;
  }

  private responseDetail(error: unknown): string {
    if (typeof error === 'string') {
      return error.trim();
    }

    if (error && typeof error === 'object') {
      const problem = error as Partial<ApiProblem>;
      return [problem.title, problem.detail].filter(Boolean).join(': ');
    }

    return '';
  }
}
