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
  readonly booked = output<void>();

  readonly flight = signal<FlightDetail | null>(null);
  readonly loading = signal(false);
  readonly loadError = signal<string | null>(null);
  readonly selectedSeat = signal<string | null>(null);
  readonly saving = signal(false);
  readonly message = signal<{ kind: 'success' | 'error'; text: string } | null>(null);

  readonly seatCols = computed(() => this.flight()?.seatCols ?? 4);
  readonly bookedSeats = computed(() => this.flight()?.seats.filter((seat) => seat.booked).length ?? 0);

  passengerName = '';

  constructor() {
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
        this.settle({
          kind: 'success',
          text: `Seat ${booking.seatNo} booked for ${booking.passengerName}.`
        });
      },
      error: (err: HttpErrorResponse) => {
        const problem = err.error as ApiProblem | null;
        const text =
          err.status === 409
            ? `${problem?.detail ?? 'Seat is already booked'} — someone else was faster. Seat map refreshed.`
            : (problem?.detail ?? 'Booking failed. Is the backend running?');
        this.settle({ kind: 'error', text });
      }
    });
  }

  private settle(message: { kind: 'success' | 'error'; text: string }): void {
    this.saving.set(false);
    this.selectedSeat.set(null);
    this.message.set(message);
    this.load(this.flightId());
    this.booked.emit();
  }

  private load(id: number): void {
    this.loading.set(true);
    this.api.getFlight(id).subscribe({
      next: (flight) => {
        this.flight.set(flight);
        this.loading.set(false);
        this.loadError.set(null);
      },
      error: () => {
        this.loading.set(false);
        this.loadError.set('Could not load the seat map. Check that the backend is running, then retry.');
      }
    });
  }
}
