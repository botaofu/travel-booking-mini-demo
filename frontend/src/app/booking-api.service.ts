import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Booking, BookingRequest, FlightDetail, FlightSummary } from './models';

/**
 * Thin HTTP client for the Spring Boot backend. In development the requests
 * go through the Angular dev-server proxy (proxy.conf.json) to localhost:8080.
 */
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
}
