import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { BranchListComponent } from './branch-list.component';

describe('BranchListComponent', () => {
  let fixture: ComponentFixture<BranchListComponent>;
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [BranchListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(BranchListComponent);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('renders branch cards on success', () => {
    fixture.detectChanges();

    httpMock.expectOne(`${environment.apiBaseUrl}/branches`).flush([
      {
        id: 'b1',
        name: 'Downtown Branch',
        addressLine: '100 Market Street',
        city: 'Metropolis',
        postalCode: '10001',
        phone: '+1 212 555 0100',
        openingTime: '09:00',
        closingTime: '17:00',
        slotDurationMinutes: 30,
        status: 'ACTIVE',
      },
    ]);
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Downtown Branch');
    expect(fixture.componentInstance.loading()).toBeFalse();
  });

  it('shows an error message on failure', () => {
    fixture.detectChanges();

    httpMock
      .expectOne(`${environment.apiBaseUrl}/branches`)
      .flush({ title: 'Internal Server Error' }, { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    expect(fixture.componentInstance.error()).toBeTruthy();
    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Try again');
  });
});
