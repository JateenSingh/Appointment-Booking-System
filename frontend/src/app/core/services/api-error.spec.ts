import { HttpErrorResponse } from '@angular/common/http';
import { toErrorMessage } from './api-error';

describe('toErrorMessage', () => {
  it('reports a connectivity problem for status 0', () => {
    const error = new HttpErrorResponse({ status: 0 });
    expect(toErrorMessage(error)).toContain('Unable to reach the server');
  });

  it('joins field validation errors', () => {
    const error = new HttpErrorResponse({
      status: 400,
      error: { errors: [{ field: 'customerEmail', message: 'must be valid' }] },
    });
    expect(toErrorMessage(error)).toBe('customerEmail: must be valid');
  });

  it('falls back to the problem detail', () => {
    const error = new HttpErrorResponse({
      status: 409,
      error: { title: 'Slot Unavailable', detail: 'That slot has just been taken.' },
    });
    expect(toErrorMessage(error)).toBe('That slot has just been taken.');
  });

  it('handles non-HTTP errors', () => {
    expect(toErrorMessage(new Error('boom'))).toBe('An unexpected error occurred.');
  });
});
