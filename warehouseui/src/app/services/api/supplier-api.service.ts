import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { CreateSupplierRequestDto, PageQueryDto, PageResponseDto, StockEntryResponseDto, SupplierResponseDto } from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

@Injectable({ providedIn: 'root' })
export class SupplierApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/suppliers`;

  getAll(query?: PageQueryDto): Observable<PageResponseDto<SupplierResponseDto>> {
    return this.http.get<PageResponseDto<SupplierResponseDto>>(this.endpoint, { params: buildHttpParams(query) });
  }

  create(request: CreateSupplierRequestDto): Observable<SupplierResponseDto> {
    return this.http.post<SupplierResponseDto>(this.endpoint, request);
  }

  getDeliveries(id: number, query?: PageQueryDto): Observable<PageResponseDto<StockEntryResponseDto>> {
    return this.http.get<PageResponseDto<StockEntryResponseDto>>(`${this.endpoint}/${id}/deliveries`, { params: buildHttpParams(query) });
  }
}