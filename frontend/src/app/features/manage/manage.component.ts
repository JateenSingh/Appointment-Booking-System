import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Appointment } from '../../core/models/booking.models';
import { toErrorMessage } from '../../core/services/api-error';
import { AppointmentService } from '../../core/services/appointment.service';

@Component({
  selector: 'abs-manage',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './manage.component.html',
  styleUrl: './manage.component.scss',
})
export class ManageComponent {
  private readonly appointmentService = inject(AppointmentService);
  private readonly fb = inject(FormBuilder);

  readonly appointment = signal<Appointment | null>(null);
  readonly loading = signal(false);
  readonly cancelling = signal(false);
  readonly error = signal<string | null>(null);
  readonly notice = signal<string | null>(null);

  readonly lookupForm = this.fb.nonNullable.group({
    reference: ['', [Validators.required]],
  });

  lookup(): void {
    if (this.lookupForm.invalid) {
      this.lookupForm.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    this.error.set(null);
    this.notice.set(null);
    this.appointment.set(null);

    const reference = this.lookupForm.getRawValue().reference.trim().toUpperCase();
    this.appointmentService.getByReference(reference).subscribe({
      next: (appointment) => {
        this.appointment.set(appointment);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(toErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  cancel(): void {
    const appt = this.appointment();
    if (!appt) {
      return;
    }
    this.cancelling.set(true);
    this.error.set(null);
    this.notice.set(null);

    // The current version is submitted so the server can reject the request
    // if the appointment was modified elsewhere (optimistic locking).
    this.appointmentService.cancel(appt.id, appt.version).subscribe({
      next: (updated) => {
        this.appointment.set(updated);
        this.notice.set('Your appointment has been cancelled.');
        this.cancelling.set(false);
      },
      error: (err) => {
        this.error.set(toErrorMessage(err));
        this.cancelling.set(false);
        // Refresh to pick up the latest version after a conflict.
        this.lookup();
      },
    });
  }
}
