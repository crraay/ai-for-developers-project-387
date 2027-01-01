import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { HttpResponse, http } from 'msw';
import { describe, expect, it, vi } from 'vitest';

import { renderWithProviders } from '../../test/render';
import { server } from '../../test/server';
import HostBookingTypesPage from './HostBookingTypesPage';

const API = 'http://localhost:8080';

interface ServeOptions {
  deleteOutcome?: 'remove' | 'hide';
  deleteError?: { status: number; detail: string };
}

function stubDialog(container: HTMLElement) {
  const dialog = container.querySelector('dialog');
  if (dialog === null) {
    throw new Error('Expected a <dialog> element');
  }
  const showModal = vi.fn();
  const close = vi.fn();
  dialog.showModal = showModal;
  dialog.close = close;
  return { dialog, showModal, close };
}

interface Type {
  id: number;
  title: string;
  description: string;
  durationMinutes: number;
  sortOrder: number;
  active: boolean;
}

function asType(overrides: Partial<Type> = {}): Type {
  return {
    id: 1,
    title: 'Quick chat',
    description: 'A short sync-up.',
    durationMinutes: 30,
    sortOrder: 10,
    active: true,
    ...overrides,
  };
}

interface RecordedRequest {
  method: string;
  url: string;
  body: unknown;
}

/**
 * A stateful stand-in for the host booking-types API: writes change the list the
 * next GET returns, so the page's post-save refetch is exercised for real.
 */
function serve(initial: Type[] | { status: number; detail: string }, options: ServeOptions = {}) {
  let list = Array.isArray(initial) ? [...initial] : [];
  const requests: RecordedRequest[] = [];
  const { deleteOutcome = 'remove', deleteError } = options;

  server.use(
    http.get(`${API}/api/host/booking-types`, () => {
      if (Array.isArray(initial)) {
        return HttpResponse.json(list);
      }
      return HttpResponse.json(
        {
          type: 'about:blank',
          title: 'Server error',
          status: initial.status,
          detail: initial.detail,
        },
        { status: initial.status },
      );
    }),
    http.post(`${API}/api/host/booking-types`, async ({ request }) => {
      const body = (await request.json()) as Omit<Type, 'id' | 'sortOrder' | 'active'>;
      requests.push({ method: 'POST', url: request.url, body });
      const created = { ...body, id: 99, sortOrder: 100, active: true };
      list = [...list, created];
      return HttpResponse.json(created, { status: 201 });
    }),
    http.put(`${API}/api/host/booking-types/:id`, async ({ request, params }) => {
      const body = (await request.json()) as Omit<Type, 'id'>;
      requests.push({ method: 'PUT', url: request.url, body });
      const updated = { id: Number(params.id), ...body };
      list = list.map((type) => (type.id === updated.id ? updated : type));
      return HttpResponse.json(updated);
    }),
    http.delete(`${API}/api/host/booking-types/:id`, ({ request, params }) => {
      requests.push({ method: 'DELETE', url: request.url, body: null });
      if (deleteError !== undefined) {
        return HttpResponse.json(
          {
            type: 'about:blank',
            title: 'Server error',
            status: deleteError.status,
            detail: deleteError.detail,
          },
          { status: deleteError.status },
        );
      }
      const id = Number(params.id);
      if (deleteOutcome === 'hide') {
        list = list.map((type) => (type.id === id ? { ...type, active: false } : type));
      } else {
        list = list.filter((type) => type.id !== id);
      }
      return new HttpResponse(null, { status: 204 });
    }),
  );

  return { requests };
}

describe('HostBookingTypesPage', () => {
  it('lists the loaded booking types', async () => {
    serve([
      asType({ id: 1, title: 'Quick chat', sortOrder: 10 }),
      asType({
        id: 2,
        title: 'Deep dive',
        description: 'Long-form working session.',
        durationMinutes: 60,
        sortOrder: 20,
      }),
    ]);
    renderWithProviders(<HostBookingTypesPage />);

    expect(await screen.findByText('Quick chat')).toBeInTheDocument();
    expect(screen.getByText('Deep dive')).toBeInTheDocument();
    expect(screen.getByText('30 min')).toBeInTheDocument();
    expect(screen.getByText('60 min')).toBeInTheDocument();
  });

  it('opens the editor with a blank draft when creating', async () => {
    const user = userEvent.setup();
    serve([asType({ id: 1 })]);
    renderWithProviders(<HostBookingTypesPage />);
    await screen.findByText('Quick chat');

    await user.click(screen.getByRole('button', { name: 'New booking type' }));

    expect(screen.getByRole('region', { name: 'Booking type editor' })).toBeInTheDocument();
    expect(screen.getByLabelText('Title')).toHaveValue('');
    expect(screen.getByLabelText('Description')).toHaveValue('');
  });

  it('POSTs the new booking type when Create is clicked', async () => {
    const user = userEvent.setup();
    const { requests } = serve([asType({ id: 1 })]);
    renderWithProviders(<HostBookingTypesPage />);
    await screen.findByText('Quick chat');

    await user.click(screen.getByRole('button', { name: 'New booking type' }));
    await user.type(screen.getByLabelText('Title'), 'Coffee');
    await user.click(screen.getByRole('button', { name: 'Create' }));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0]).toMatchObject({
      method: 'POST',
      body: { title: 'Coffee', description: '', durationMinutes: 30 },
    });
    expect(await screen.findByText('Coffee')).toBeInTheDocument();
  });

  it('PUTs the edited booking type when Save is clicked', async () => {
    const user = userEvent.setup();
    const { requests } = serve([asType({ id: 1, title: 'Quick chat' })]);
    renderWithProviders(<HostBookingTypesPage />);
    await screen.findByText('Quick chat');

    await user.click(screen.getByRole('button', { name: 'Edit' }));
    const title = screen.getByLabelText('Title');
    await user.clear(title);
    await user.type(title, 'Quick sync');
    await user.click(screen.getByRole('button', { name: 'Save' }));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0]).toMatchObject({
      method: 'PUT',
      body: {
        title: 'Quick sync',
        description: 'A short sync-up.',
        durationMinutes: 30,
        sortOrder: 10,
        active: true,
      },
    });
    expect(requests[0]?.url).toContain('/api/host/booking-types/1');

    await waitFor(() => expect(screen.queryByText('Quick chat')).toBeNull());
    expect(screen.getByText('Quick sync')).toBeInTheDocument();
  });

  it('removes the booking type and closes the dialog after a successful DELETE', async () => {
    const user = userEvent.setup();
    const { requests } = serve([asType({ id: 1 })]);
    const { container } = renderWithProviders(<HostBookingTypesPage />);
    const { dialog, showModal, close } = stubDialog(container);
    await screen.findByText('Quick chat');

    await user.click(screen.getByRole('button', { name: 'Delete' }));
    expect(screen.getByText('Delete this booking type?')).toBeInTheDocument();
    expect(screen.getByText(/hidden instead of removed/)).toBeInTheDocument();
    expect(showModal).toHaveBeenCalledTimes(1);

    // jsdom does not open the dialog, so its content stays outside the
    // accessibility tree and user-event's pointer checks refuse the click.
    fireEvent.click(within(dialog).getByRole('button', { name: 'Delete', hidden: true }));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0]).toMatchObject({ method: 'DELETE' });
    await waitFor(() => expect(close).toHaveBeenCalledTimes(1));
    expect(await screen.findByText(/No booking types yet/)).toBeInTheDocument();
  });

  it('closes the dialog after a successful DELETE that hides an in-use booking type', async () => {
    const user = userEvent.setup();
    const { requests } = serve([asType({ id: 1, title: 'Quick chat' })], {
      deleteOutcome: 'hide',
    });
    const { container } = renderWithProviders(<HostBookingTypesPage />);
    const { dialog, close } = stubDialog(container);
    await screen.findByText('Quick chat');
    expect(screen.getByText('Visible')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Delete' }));
    fireEvent.click(within(dialog).getByRole('button', { name: 'Delete', hidden: true }));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0]).toMatchObject({ method: 'DELETE' });
    await waitFor(() => expect(close).toHaveBeenCalledTimes(1));
    expect(await screen.findByText('Hidden')).toBeInTheDocument();
    expect(screen.getByText('Quick chat')).toBeInTheDocument();
  });

  it('keeps the dialog open and shows the error when DELETE fails', async () => {
    const user = userEvent.setup();
    const { requests } = serve([asType({ id: 1, title: 'Quick chat' })], {
      deleteError: { status: 500, detail: 'Deleting the booking type failed.' },
    });
    const { container } = renderWithProviders(<HostBookingTypesPage />);
    const { dialog, close } = stubDialog(container);
    await screen.findByText('Quick chat');

    await user.click(screen.getByRole('button', { name: 'Delete' }));
    fireEvent.click(within(dialog).getByRole('button', { name: 'Delete', hidden: true }));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(
      await within(dialog).findByText('Deleting the booking type failed.'),
    ).toBeInTheDocument();
    expect(screen.getByText('Delete this booking type?')).toBeInTheDocument();
    expect(close).not.toHaveBeenCalled();
    expect(within(dialog).getByRole('button', { name: 'Delete', hidden: true })).toBeEnabled();
    expect(within(dialog).getByRole('button', { name: 'Keep it', hidden: true })).toBeEnabled();
  });

  it('surfaces the server message when loading fails', async () => {
    serve({ status: 500, detail: 'boom' });
    renderWithProviders(<HostBookingTypesPage />);

    expect(await screen.findByText('boom')).toBeInTheDocument();
  });
});
