import { expect, test } from '@playwright/test';

test('updates and cancels a recent booking', async ({ page, request }) => {
  const passengerName = 'Smoke Passenger';
  const updatedPassengerName = 'Smoke Passenger Updated';

  const bookingsResponse = await request.get('/api/bookings');
  expect(bookingsResponse.ok()).toBeTruthy();

  const bookings = (await bookingsResponse.json()) as Array<{
    id: number;
    flightId: number;
    seatNo: string;
  }>;

  for (const booking of bookings.filter((item) => item.flightId === 4 && item.seatNo === '5D')) {
    const deleteResponse = await request.delete(`/api/bookings/${booking.id}`);
    expect([204, 404]).toContain(deleteResponse.status());
  }

  const createResponse = await request.post('/api/bookings', {
    data: {
      flightId: 4,
      seatNo: '5D',
      passengerName,
    },
  });
  expect(createResponse.status()).toBe(201);

  await page.goto('/');

  const panel = page.locator('app-recent-bookings');
  const row = panel.locator('tbody tr').filter({ hasText: passengerName });
  await expect(row).toBeVisible();

  await row.getByRole('button', { name: 'Edit' }).click();
  await panel.locator('input[name^="passengerName-"]').fill(updatedPassengerName);
  await panel.getByRole('button', { name: 'Save' }).click();

  await expect(panel.getByText('Passenger updated.')).toBeVisible();
  await expect(panel.getByText(updatedPassengerName)).toBeVisible();

  const updatedRow = panel.locator('tbody tr').filter({ hasText: updatedPassengerName });
  await updatedRow.getByRole('button', { name: 'Cancel' }).click();

  await expect(panel.getByText('Booking for seat 5D cancelled.')).toBeVisible();
  await expect(panel.getByText(updatedPassengerName)).toHaveCount(0);
});
