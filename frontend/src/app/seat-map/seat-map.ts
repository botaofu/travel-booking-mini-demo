import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { BookingApi } from '../booking-api.service';
import { ApiProblem, FlightDetail } from '../models';

@Component({
  selector: 'app-seat-map',
  imports: [DatePipe, CurrencyPipe, FormsModule],
  templateUrl: './seat-map.html',
  styleUrl: './seat-map.css'
})
export class SeatMap {
  private readonly api = inject(BookingApi);

  readonly flightId = input.required<number>();
  /** Emitted after any booking attempt so the flight list can refresh its counters. */
  readonly booked = output<void>();

  readonly flight = signal<FlightDetail | null>(null);
  readonly selectedSeat = signal<string | null>(null);
  readonly saving = signal(false);
  readonly message = signal<{ kind: 'success' | 'error'; text: string } | null>(null);

  /** Number of grid columns, derived from the distinct seat letters (A, B, C, ...). */
  readonly seatCols = computed(() => {
    const flight = this.flight();
    return flight ? new Set(flight.seats.map((s) => s.seatNo.slice(-1))).size : 4;
  });
  readonly bookedSeats = computed(() => this.flight()?.seats.filter((seat) => seat.booked).length ?? 0);

  passengerName = '';

  constructor() {
    // Reload the seat map whenever a different flight is selected.
    effect(() => {
      const id = this.flightId();
      this.selectedSeat.set(null);
      this.message.set(null);
      this.load(id);
    });
  }

  refresh(): void {
    this.load(this.flightId());
  }

  selectSeat(seatNo: string): void {
    this.message.set(null);
    this.selectedSeat.set(this.selectedSeat() === seatNo ? null : seatNo);
  }

  book(): void {
    const seatNo = this.selectedSeat();
    const passengerName = this.passengerName.trim();
    if (!seatNo || !passengerName || this.saving()) {
      return;
    }

    this.saving.set(true);
    this.api.createBooking({ flightId: this.flightId(), seatNo, passengerName }).subscribe({
      next: (booking) => {
        this.saving.set(false);
        this.selectedSeat.set(null);
        this.message.set({
          kind: 'success',
          text: `Seat ${booking.seatNo} booked for ${booking.passengerName}.`
        });
        this.load(this.flightId());
        this.booked.emit();
      },
      error: (err: HttpErrorResponse) => {
        this.saving.set(false);
        this.selectedSeat.set(null);
        const problem = err.error as ApiProblem | null;
        const text =
          err.status === 409
            ? `${problem?.detail ?? 'Seat is already booked'} — someone else was faster. Seat map refreshed.`
            : (problem?.detail ?? 'Booking failed. Is the backend running?');
        this.message.set({ kind: 'error', text });
        // Refresh so a seat lost to a concurrent booking immediately shows as taken.
        this.load(this.flightId());
        this.booked.emit();
      }
    });
  }

  private load(id: number): void {
    this.api.getFlight(id).subscribe((flight) => this.flight.set(flight));
  }
}
