import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreateReplenishmentPurchaseOrdersRequestDto,
  PurchaseOrderResponseDto,
  ReplenishmentSuggestionResponseDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';

@Injectable({ providedIn: 'root' })
export class ReplenishmentApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/replenishment`;

  getSuggestions(): Observable<ReplenishmentSuggestionResponseDto[]> {
    return this.http.get<ReplenishmentSuggestionResponseDto[]>(`${this.endpoint}/suggestions`);
  }

  createPurchaseOrderDrafts(request?: CreateReplenishmentPurchaseOrdersRequestDto | null): Observable<PurchaseOrderResponseDto[]> {
    return this.http.post<PurchaseOrderResponseDto[]>(`${this.endpoint}/purchase-orders`, request ?? null);
  }
}