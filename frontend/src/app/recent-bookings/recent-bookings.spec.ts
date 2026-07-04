import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { BookingApi } from '../booking-api.service';
import { Booking, FlightSummary } from '../models';
import { RecentBookings } from './recent-bookings';

describe('RecentBookings', () => {
  let fixture: ComponentFixture<RecentBookings>;
  let api: {
    getBookings: ReturnType<typeof vi.fn>;
    updateBooking: ReturnType<typeof vi.fn>;
    deleteBooking: ReturnType<typeof vi.fn>;
  };

  const booking: Booking = {
    id: 1,
    flightId: 1,
    seatNo: '1A',
    passengerName: 'Alice Example',
    createdAt: '2026-07-04T10:00:00',
  };

  const flights: FlightSummary[] = [
    {
      id: 1,
      flightNumber: 'LH1234',
      origin: 'MUC',
      destination: 'BER',
      departureTime: '2026-08-01T09:15:00',
      price: 89.99,
      seatsTotal: 20,
      seatsBooked: 2,
    },
  ];

  beforeEach(async () => {
    api = {
      getBookings: vi.fn(() => of([booking])),
      updateBooking: vi.fn(() => of({ ...booking, passengerName: 'Alice Updated' })),
      deleteBooking: vi.fn(() => of(undefined)),
    };

    await TestBed.configureTestingModule({
      imports: [RecentBookings],
      providers: [{ provide: BookingApi, useValue: api }],
    }).compileComponents();

    fixture = TestBed.createComponent(RecentBookings);
    fixture.componentRef.setInput('flights', flights);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  });

  it('cancels a booking and reloads the list', async () => {
    clickButton('Cancel');

    await fixture.whenStable();
    fixture.detectChanges();

    expect(api.deleteBooking).toHaveBeenCalledWith(1);
    expect(api.getBookings).toHaveBeenCalledTimes(2);
  });

  it('updates the passenger name from the table row', async () => {
    clickButton('Edit');
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector(
      'input[name="passengerName-1"]',
    ) as HTMLInputElement;
    input.value = 'Alice Updated';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    clickButton('Save');
    await fixture.whenStable();

    expect(api.updateBooking).toHaveBeenCalledWith(1, { passengerName: 'Alice Updated' });
    expect(api.getBookings).toHaveBeenCalledTimes(2);
  });

  it('shows response details when updating a booking fails', async () => {
    api.updateBooking.mockReturnValueOnce(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 404,
            error: {
              title: 'Booking not found',
              detail: 'Booking 1 was not found',
              status: 404,
            },
          }),
      ),
    );

    clickButton('Edit');
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector(
      'input[name="passengerName-1"]',
    ) as HTMLInputElement;
    input.value = 'Alice Updated';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    clickButton('Save');
    await fixture.whenStable();
    fixture.detectChanges();

    const message = fixture.nativeElement.querySelector('.message.error') as HTMLElement;
    expect(message.textContent).toContain(
      'Could not update the passenger name (404): Booking not found: Booking 1 was not found.',
    );
  });

  function clickButton(text: string): void {
    const buttons = Array.from(
      fixture.nativeElement.querySelectorAll('button'),
    ) as HTMLButtonElement[];
    const button = buttons.find((item) => item.textContent?.trim() === text);
    expect(button).toBeTruthy();
    button?.click();
  }
});
