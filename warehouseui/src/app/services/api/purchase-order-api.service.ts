import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { CreatePurchaseOrderRequestDto, PageQueryDto, PageResponseDto, PurchaseOrderResponseDto, ReceivePurchaseOrderItemRequestDto, PurchaseOrderStatus } from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

export type PurchaseOrderQueryDto = PageQueryDto & {
  supplierId?: number;
  status?: PurchaseOrderStatus;
};

@Injectable({ providedIn: 'root' })
export class PurchaseOrderApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/purchase-orders`;

  getAll(query?: PurchaseOrderQueryDto): Observable<PageResponseDto<PurchaseOrderResponseDto>> {
    return this.http.get<PageResponseDto<PurchaseOrderResponseDto>>(this.endpoint, { params: buildHttpParams(query) });
  }

  getById(id: number): Observable<PurchaseOrderResponseDto> {
    return this.http.get<PurchaseOrderResponseDto>(`${this.endpoint}/${id}`);
  }

  create(request: CreatePurchaseOrderRequestDto): Observable<PurchaseOrderResponseDto> {
    return this.http.post<PurchaseOrderResponseDto>(this.endpoint, request);
  }

  order(id: number): Observable<PurchaseOrderResponseDto> {
    return this.http.post<PurchaseOrderResponseDto>(`${this.endpoint}/${id}/order`, {});
  }

  receiveItem(id: number, itemId: number, request: ReceivePurchaseOrderItemRequestDto): Observable<PurchaseOrderResponseDto> {
    return this.http.post<PurchaseOrderResponseDto>(`${this.endpoint}/${id}/items/${itemId}/receive`, request);
  }

  cancel(id: number): Observable<PurchaseOrderResponseDto> {
    return this.http.patch<PurchaseOrderResponseDto>(`${this.endpoint}/${id}/cancel`, {});
  }
}