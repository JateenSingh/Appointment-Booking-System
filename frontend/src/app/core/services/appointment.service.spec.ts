import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { AppointmentService } from './appointment.service';

describe('AppointmentService', () => {
  let service: AppointmentService;
  let httpMock: HttpTestingController;
  const baseUrl = `${environment.apiBaseUrl}/appointments`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [AppointmentService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AppointmentService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('POSTs a booking request', () => {
    service
      .book({
        branchId: 'b1',
        customerName: 'Ada',
        customerEmail: 'ada@example.com',
        customerPhone: '+1 212 555 0100',
        date: '2030-01-01',
        startTime: '10:00',
      })
      .subscribe();

    const req = httpMock.expectOne(baseUrl);
    expect(req.request.method).toBe('POST');
    expect(req.request.body.startTime).toBe('10:00');
    req.flush({});
  });

  it('looks up by reference', () => {
    service.getByReference('ABS-ABC123').subscribe();

    const req = httpMock.expectOne(`${baseUrl}/reference/ABS-ABC123`);
    expect(req.request.method).toBe('GET');
    req.flush({});
  });

  it('cancels with the expected version for optimistic locking', () => {
    service.cancel('a1', 3).subscribe();

    const req = httpMock.expectOne(`${baseUrl}/a1/cancellation`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body.expectedVersion).toBe(3);
    req.flush({});
  });
});
