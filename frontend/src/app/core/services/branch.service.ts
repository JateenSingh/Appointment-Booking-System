import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import { Availability, Branch } from '../models/booking.models';

/**
 * Client for the branch-related endpoints. Tolerates HAL ({@code _embedded})
 * and plain-array responses for the collection endpoint.
 */
@Injectable({ providedIn: 'root' })
export class BranchService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/branches`;

  listBranches(): Observable<Branch[]> {
    return this.http
      .get<unknown>(this.baseUrl)
      .pipe(map((response) => this.extractBranches(response)));
  }

  getBranch(branchId: string): Observable<Branch> {
    return this.http.get<Branch>(`${this.baseUrl}/${branchId}`);
  }

  getAvailability(branchId: string, date: string): Observable<Availability> {
    return this.http.get<Availability>(`${this.baseUrl}/${branchId}/availability`, {
      params: { date },
    });
  }

  private extractBranches(response: unknown): Branch[] {
    if (Array.isArray(response)) {
      return response as Branch[];
    }
    const embedded = (response as { _embedded?: Record<string, unknown> })?._embedded;
    if (embedded) {
      const firstCollection = Object.values(embedded).find((value) => Array.isArray(value));
      if (firstCollection) {
        return firstCollection as Branch[];
      }
    }
    return [];
  }
}
