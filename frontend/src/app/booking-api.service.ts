import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Booking, BookingRequest, FlightDetail, FlightSummary } from './models';

@Injectable({ providedIn: 'root' })
export class BookingApi {
  private readonly http = inject(HttpClient);

  getFlights(): Observable<FlightSummary[]> {
    return this.http.get<FlightSummary[]>('/api/flights');
  }

  getFlight(id: number): Observable<FlightDetail> {
    return this.http.get<FlightDetail>(`/api/flights/${id}`);
  }

  createBooking(request: BookingRequest): Observable<Booking> {
    return this.http.post<Booking>('/api/bookings', request);
  }

  getBookings(): Observable<Booking[]> {
    return this.http.get<Booking[]>('/api/bookings');
  }
}
