import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreateDeliveryRequestDto,
  DeliveryResponseDto,
  PageQueryDto,
  PageResponseDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';
import { idempotencyHeaders } from './idempotency-key.util';

@Injectable({ providedIn: 'root' })
export class DeliveryApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/deliveries`;

  getAll(query?: PageQueryDto): Observable<PageResponseDto<DeliveryResponseDto>> {
    return this.http.get<PageResponseDto<DeliveryResponseDto>>(this.endpoint, {
      params: buildHttpParams(query)
    });
  }

  getById(id: number): Observable<DeliveryResponseDto> {
    return this.http.get<DeliveryResponseDto>(`${this.endpoint}/${id}`);
  }

  create(request: CreateDeliveryRequestDto, idempotencyKey?: string): Observable<DeliveryResponseDto> {
    return this.http.post<DeliveryResponseDto>(this.endpoint, request, idempotencyHeaders(idempotencyKey));
  }

  getInvoiceExcel(id: number): Observable<Blob> {
    return this.http.get(`${this.endpoint}/${id}/invoice-excel`, { responseType: 'blob' });
  }
}
