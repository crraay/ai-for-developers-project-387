import { expect, test } from '@playwright/test';

test('deleting a booking type closes the confirmation dialog', async ({ page }) => {
  test.setTimeout(90_000);

  const title = 'E2E delete ' + Date.now();

  await page.goto('/host/booking-types');
  await expect(page.getByRole('heading', { name: 'Booking types' })).toBeVisible();

  await page.getByRole('button', { name: 'New booking type' }).click();
  await page.getByLabel('Title').fill(title);
  await page.getByRole('button', { name: 'Create' }).click();

  const row = page.locator('tbody tr').filter({ hasText: title });
  await expect(row).toBeVisible();

  await row.getByRole('button', { name: 'Delete' }).click();
  const dialog = page.locator('dialog[open]');
  await expect(dialog).toContainText('Delete this booking type?');
  await dialog.getByRole('button', { name: 'Delete' }).click();

  await expect(row).toHaveCount(0);
  await expect(dialog).toBeHidden();
  await expect(page.getByRole('heading', { name: 'Booking types' })).toBeVisible();
});
