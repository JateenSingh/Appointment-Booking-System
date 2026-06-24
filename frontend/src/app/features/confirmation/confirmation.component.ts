import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Appointment } from '../../core/models/booking.models';
import { toErrorMessage } from '../../core/services/api-error';
import { AppointmentService } from '../../core/services/appointment.service';

@Component({
  selector: 'abs-confirmation',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './confirmation.component.html',
  styleUrl: './confirmation.component.scss',
})
export class ConfirmationComponent implements OnInit {
  private readonly appointmentService = inject(AppointmentService);

  /** Bound from the route parameter via component input binding. */
  @Input() reference!: string;

  readonly appointment = signal<Appointment | null>(null);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.appointmentService.getByReference(this.reference).subscribe({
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
}
