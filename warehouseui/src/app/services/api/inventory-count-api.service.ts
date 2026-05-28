import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { CountInventoryItemRequestDto, CreateInventoryCountRequestDto, InventoryCountResponseDto, PageQueryDto, PageResponseDto } from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

@Injectable({ providedIn: 'root' })
export class InventoryCountApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/inventory-counts`;

  getAll(query?: PageQueryDto): Observable<PageResponseDto<InventoryCountResponseDto>> {
    return this.http.get<PageResponseDto<InventoryCountResponseDto>>(this.endpoint, { params: buildHttpParams(query) });
  }

  getById(id: number): Observable<InventoryCountResponseDto> {
    return this.http.get<InventoryCountResponseDto>(`${this.endpoint}/${id}`);
  }

  create(request: CreateInventoryCountRequestDto): Observable<InventoryCountResponseDto> {
    return this.http.post<InventoryCountResponseDto>(this.endpoint, request);
  }

  countItem(id: number, itemId: number, request: CountInventoryItemRequestDto): Observable<InventoryCountResponseDto> {
    return this.http.patch<InventoryCountResponseDto>(`${this.endpoint}/${id}/items/${itemId}/count`, request);
  }

  approve(id: number): Observable<InventoryCountResponseDto> {
    return this.http.post<InventoryCountResponseDto>(`${this.endpoint}/${id}/approve`, {});
  }

  cancel(id: number): Observable<InventoryCountResponseDto> {
    return this.http.patch<InventoryCountResponseDto>(`${this.endpoint}/${id}/cancel`, {});
  }
}