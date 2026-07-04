import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { BookingApi } from '../booking-api.service';
import { FlightDetail } from '../models';
import { SeatMap } from './seat-map';

describe('SeatMap', () => {
  let fixture: ComponentFixture<SeatMap>;
  let api: {
    getFlight: ReturnType<typeof vi.fn>;
    createBooking: ReturnType<typeof vi.fn>;
  };

  const flight: FlightDetail = {
    id: 1,
    flightNumber: 'LH1234',
    origin: 'MUC',
    destination: 'BER',
    departureTime: '2026-08-01T09:15:00',
    price: 89.99,
    seatCols: 2,
    seats: [
      { seatNo: '1A', booked: false },
      { seatNo: '1B', booked: false },
      { seatNo: '2A', booked: true },
      { seatNo: '2B', booked: false }
    ]
  };

  beforeEach(async () => {
    api = {
      getFlight: vi.fn(() => of(flight)),
      createBooking: vi.fn(() =>
        throwError(
          () =>
            new HttpErrorResponse({
              status: 409,
              error: {
                title: 'Seat already booked',
                detail: 'Seat 1A on flight 1 is already booked',
                status: 409
              }
            })
        )
      )
    };

    await TestBed.configureTestingModule({
      imports: [SeatMap],
      providers: [
        DatePipe,
        CurrencyPipe,
        { provide: BookingApi, useValue: api }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(SeatMap);
    fixture.componentRef.setInput('flightId', 1);
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('explains and refreshes after a concurrent seat conflict', async () => {
    const component = fixture.componentInstance;
    component.selectSeat('1A');
    component.passengerName = 'Ada Lovelace';

    component.book();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(component.message()?.kind).toBe('error');
    expect(component.message()?.text).toContain('Seat 1A on flight 1 is already booked');
    expect(component.message()?.text).toContain('Seat map refreshed');
    expect(api.getFlight).toHaveBeenCalledTimes(2);
  });
});
