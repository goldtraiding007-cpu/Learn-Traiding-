import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  CommercialOfferRequest,
  CommercialOfferResponse,
  OfferFormationOption,
} from '../models/commercial-offer.model';

@Injectable({
  providedIn: 'root',
})
export class CommercialOfferService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/admin/offers';

  getOffers(): Observable<CommercialOfferResponse[]> {
    return this.http.get<CommercialOfferResponse[]>(this.baseUrl);
  }

  getById(id: string): Observable<CommercialOfferResponse> {
    return this.http.get<CommercialOfferResponse>(
      `${this.baseUrl}/${encodeURIComponent(id)}`,
    );
  }

  getFormationOptions(): Observable<OfferFormationOption[]> {
    return this.http.get<OfferFormationOption[]>(
      `${this.baseUrl}/formation-options`,
    );
  }

  create(
    request: CommercialOfferRequest,
  ): Observable<CommercialOfferResponse> {
    return this.http.post<CommercialOfferResponse>(
      this.baseUrl,
      request,
    );
  }

  update(
    id: string,
    request: CommercialOfferRequest,
  ): Observable<CommercialOfferResponse> {
    return this.http.put<CommercialOfferResponse>(
      `${this.baseUrl}/${encodeURIComponent(id)}`,
      request,
    );
  }
}