import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Booking,
  BookingRequest,
  BookingUpdateRequest,
  FlightDetail,
  FlightSummary,
} from './models';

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

  updateBooking(id: number, request: BookingUpdateRequest): Observable<Booking> {
    return this.http.patch<Booking>(`/api/bookings/${id}`, request);
  }

  deleteBooking(id: number): Observable<void> {
    return this.http.delete<void>(`/api/bookings/${id}`);
  }
}
