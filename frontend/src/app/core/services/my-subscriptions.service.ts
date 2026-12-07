import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  MySubscriptionsResponse,
} from '../models/my-subscriptions.model';

@Injectable({
  providedIn: 'root',
})
export class MySubscriptionsService {
  private readonly http = inject(HttpClient);

  getMySubscriptions(): Observable<MySubscriptionsResponse> {
    return this.http.get<MySubscriptionsResponse>(
      '/api/client/subscriptions',
    );
  }
}