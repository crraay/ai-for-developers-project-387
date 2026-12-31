import { expect, test } from '@playwright/test';

test('deleting a booking type closes the confirmation dialog and removes the row', async ({
  page,
}) => {
  const title = `E2E type ${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;

  await page.goto('/host/booking-types');
  await expect(page.getByRole('heading', { name: 'Booking types' })).toBeVisible();

  // Create a type with a unique title through the host UI.
  await page.getByRole('button', { name: 'New booking type' }).click();
  await page.getByLabel('Title').fill(title);
  await page.getByRole('button', { name: 'Create' }).click();

  const row = page.getByRole('row', { name: new RegExp(title) });
  await expect(row).toBeVisible();

  // Delete it through the confirmation dialog.
  await row.getByRole('button', { name: 'Delete' }).click();
  const dialog = page.locator('dialog[open]');
  await expect(dialog).toContainText('Delete this booking type?');
  await dialog.getByRole('button', { name: 'Delete' }).click();

  await expect(page.getByRole('row', { name: new RegExp(title) })).toHaveCount(0);
  await expect(dialog).toBeHidden();
});
