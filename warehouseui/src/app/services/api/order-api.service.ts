import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreateCustomerOrderRequestDto,
  CustomerOrderResponseDto,
  PageQueryDto,
  PageResponseDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';
import { idempotencyHeaders } from './idempotency-key.util';

@Injectable({ providedIn: 'root' })
export class OrderApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/orders`;

  getAll(query?: PageQueryDto): Observable<PageResponseDto<CustomerOrderResponseDto>> {
    return this.http.get<PageResponseDto<CustomerOrderResponseDto>>(this.endpoint, {
      params: buildHttpParams(query)
    });
  }

  getById(id: number): Observable<CustomerOrderResponseDto> {
    return this.http.get<CustomerOrderResponseDto>(`${this.endpoint}/${id}`);
  }

  create(request: CreateCustomerOrderRequestDto, idempotencyKey?: string): Observable<CustomerOrderResponseDto> {
    return this.http.post<CustomerOrderResponseDto>(this.endpoint, request, idempotencyHeaders(idempotencyKey));
  }

  reserve(id: number): Observable<CustomerOrderResponseDto> {
    return this.http.post<CustomerOrderResponseDto>(`${this.endpoint}/${id}/reserve`, {});
  }

  pickup(id: number): Observable<CustomerOrderResponseDto> {
    return this.http.post<CustomerOrderResponseDto>(`${this.endpoint}/${id}/pickup`, {});
  }

  cancel(id: number): Observable<CustomerOrderResponseDto> {
    return this.http.patch<CustomerOrderResponseDto>(`${this.endpoint}/${id}/cancel`, {});
  }
}
