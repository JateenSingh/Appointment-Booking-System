import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { Branch } from '../models/booking.models';
import { BranchService } from './branch.service';

describe('BranchService', () => {
  let service: BranchService;
  let httpMock: HttpTestingController;
  const baseUrl = `${environment.apiBaseUrl}/branches`;

  const branch: Branch = {
    id: '11111111-1111-1111-1111-111111111111',
    name: 'Downtown Branch',
    addressLine: '100 Market Street',
    city: 'Metropolis',
    postalCode: '10001',
    phone: '+1 212 555 0100',
    openingTime: '09:00',
    closingTime: '17:00',
    slotDurationMinutes: 30,
    status: 'ACTIVE',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [BranchService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(BranchService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('parses a plain array response', () => {
    let result: Branch[] = [];
    service.listBranches().subscribe((branches) => (result = branches));

    const req = httpMock.expectOne(baseUrl);
    expect(req.request.method).toBe('GET');
    req.flush([branch]);

    expect(result.length).toBe(1);
    expect(result[0].name).toBe('Downtown Branch');
  });

  it('parses a HAL _embedded response regardless of collection key', () => {
    let result: Branch[] = [];
    service.listBranches().subscribe((branches) => (result = branches));

    httpMock.expectOne(baseUrl).flush({
      _embedded: { branchResponseList: [branch] },
      _links: { self: { href: baseUrl } },
    });

    expect(result.length).toBe(1);
    expect(result[0].id).toBe(branch.id);
  });

  it('requests availability with the date query parameter', () => {
    service.getAvailability(branch.id, '2030-01-01').subscribe();

    const req = httpMock.expectOne(
      (r) => r.url === `${baseUrl}/${branch.id}/availability`,
    );
    expect(req.request.params.get('date')).toBe('2030-01-01');
    req.flush({ branchId: branch.id, date: '2030-01-01', slotDurationMinutes: 30, slots: [] });
  });
});
