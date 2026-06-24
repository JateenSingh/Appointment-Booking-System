import { HttpErrorResponse } from '@angular/common/http';
import { ApiProblem } from '../models/booking.models';

/**
 * Extracts a human-friendly message from an HTTP error, understanding the
 * RFC 7807 problem+json contract returned by the backend.
 */
export function toErrorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return 'Unable to reach the server. Please check your connection and try again.';
    }
    const problem = error.error as ApiProblem | undefined;
    if (problem?.errors?.length) {
      return problem.errors.map((e) => `${e.field}: ${e.message}`).join(', ');
    }
    if (problem?.detail) {
      return problem.detail;
    }
    if (problem?.title) {
      return problem.title;
    }
    return `Request failed (${error.status}).`;
  }
  return 'An unexpected error occurred.';
}
