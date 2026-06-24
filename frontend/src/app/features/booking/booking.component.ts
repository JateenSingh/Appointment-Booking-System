import { Component, Input, OnInit, computed, inject, signal } from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Availability, Branch, Slot } from '../../core/models/booking.models';
import { toErrorMessage } from '../../core/services/api-error';
import { AppointmentService } from '../../core/services/appointment.service';
import { BranchService } from '../../core/services/branch.service';

@Component({
  selector: 'abs-booking',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './booking.component.html',
  styleUrl: './booking.component.scss',
})
export class BookingComponent implements OnInit {
  private readonly branchService = inject(BranchService);
  private readonly appointmentService = inject(AppointmentService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  /** Bound from the route parameter via component input binding. */
  @Input() branchId!: string;

  readonly branch = signal<Branch | null>(null);
  readonly availability = signal<Availability | null>(null);
  readonly selectedSlot = signal<Slot | null>(null);

  readonly loadingBranch = signal(true);
  readonly loadingSlots = signal(false);
  readonly submitting = signal(false);
  readonly error = signal<string | null>(null);

  readonly today = new Date().toISOString().slice(0, 10);
  readonly selectedDate = signal(this.today);

  readonly hasAvailableSlots = computed(
    () => (this.availability()?.slots ?? []).some((slot) => slot.available),
  );

  readonly form = this.fb.nonNullable.group({
    customerName: ['', [Validators.required, Validators.maxLength(120)]],
    customerEmail: ['', [Validators.required, Validators.email]],
    customerPhone: [
      '',
      [Validators.required, Validators.pattern(/^[+0-9 ()-]{7,20}$/)],
    ],
    notes: ['', [Validators.maxLength(1000)]],
  });

  ngOnInit(): void {
    this.loadBranch();
    this.loadAvailability();
  }

  loadBranch(): void {
    this.loadingBranch.set(true);
    this.branchService.getBranch(this.branchId).subscribe({
      next: (branch) => {
        this.branch.set(branch);
        this.loadingBranch.set(false);
      },
      error: (err) => {
        this.error.set(toErrorMessage(err));
        this.loadingBranch.set(false);
      },
    });
  }

  onDateChange(value: string): void {
    this.selectedDate.set(value);
    this.selectedSlot.set(null);
    this.loadAvailability();
  }

  loadAvailability(): void {
    this.loadingSlots.set(true);
    this.error.set(null);
    this.branchService.getAvailability(this.branchId, this.selectedDate()).subscribe({
      next: (availability) => {
        this.availability.set(availability);
        this.loadingSlots.set(false);
      },
      error: (err) => {
        this.error.set(toErrorMessage(err));
        this.availability.set(null);
        this.loadingSlots.set(false);
      },
    });
  }

  selectSlot(slot: Slot): void {
    if (slot.available) {
      this.selectedSlot.set(slot);
    }
  }

  submit(): void {
    const slot = this.selectedSlot();
    if (!slot || this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.error.set(null);
    const value = this.form.getRawValue();

    this.appointmentService
      .book({
        branchId: this.branchId,
        customerName: value.customerName,
        customerEmail: value.customerEmail,
        customerPhone: value.customerPhone,
        date: this.selectedDate(),
        startTime: slot.startTime,
        notes: value.notes || undefined,
      })
      .subscribe({
        next: (appointment) => {
          this.submitting.set(false);
          void this.router.navigate(['/confirmation', appointment.reference]);
        },
        error: (err) => {
          this.error.set(toErrorMessage(err));
          this.submitting.set(false);
          // The slot may have been taken concurrently; refresh availability.
          this.loadAvailability();
          this.selectedSlot.set(null);
        },
      });
  }
}
