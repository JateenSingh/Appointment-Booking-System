import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Appointment, CreateAppointmentRequest } from '../models/booking.models';

/**
 * Client for the appointment endpoints (booking, lookup, cancellation).
 */
@Injectable({ providedIn: 'root' })
export class AppointmentService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/appointments`;

  book(request: CreateAppointmentRequest): Observable<Appointment> {
    return this.http.post<Appointment>(this.baseUrl, request);
  }

  getByReference(reference: string): Observable<Appointment> {
    return this.http.get<Appointment>(`${this.baseUrl}/reference/${reference}`);
  }

  cancel(id: string, expectedVersion: number): Observable<Appointment> {
    return this.http.post<Appointment>(`${this.baseUrl}/${id}/cancellation`, {
      expectedVersion,
    });
  }
}
