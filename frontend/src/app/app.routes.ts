import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./features/branch-list/branch-list.component').then(
        (m) => m.BranchListComponent,
      ),
    title: 'Branches - Appointment Booking',
  },
  {
    path: 'branches/:branchId/book',
    loadComponent: () =>
      import('./features/booking/booking.component').then((m) => m.BookingComponent),
    title: 'Book an Appointment',
  },
  {
    path: 'confirmation/:reference',
    loadComponent: () =>
      import('./features/confirmation/confirmation.component').then(
        (m) => m.ConfirmationComponent,
      ),
    title: 'Appointment Confirmation',
  },
  {
    path: 'manage',
    loadComponent: () =>
      import('./features/manage/manage.component').then((m) => m.ManageComponent),
    title: 'Manage an Appointment',
  },
  { path: '**', redirectTo: '' },
];
