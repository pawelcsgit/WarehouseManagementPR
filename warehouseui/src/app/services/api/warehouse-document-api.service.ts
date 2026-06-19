import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreateWarehouseDocumentRequestDto,
  PageQueryDto,
  PageResponseDto,
  WarehouseDocumentResponseDto,
  WarehouseDocumentStatus,
  WarehouseDocumentType
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

export type WarehouseDocumentQueryDto = PageQueryDto & {
  type?: WarehouseDocumentType;
  status?: WarehouseDocumentStatus;
};

@Injectable({ providedIn: 'root' })
export class WarehouseDocumentApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/warehouse-documents`;

  getAll(query?: WarehouseDocumentQueryDto): Observable<PageResponseDto<WarehouseDocumentResponseDto>> {
    return this.http.get<PageResponseDto<WarehouseDocumentResponseDto>>(this.endpoint, { params: buildHttpParams(query) });
  }

  getById(id: number): Observable<WarehouseDocumentResponseDto> {
    return this.http.get<WarehouseDocumentResponseDto>(`${this.endpoint}/${id}`);
  }

  create(request: CreateWarehouseDocumentRequestDto): Observable<WarehouseDocumentResponseDto> {
    return this.http.post<WarehouseDocumentResponseDto>(this.endpoint, request);
  }

  complete(id: number): Observable<WarehouseDocumentResponseDto> {
    return this.http.post<WarehouseDocumentResponseDto>(`${this.endpoint}/${id}/complete`, {});
  }

  cancel(id: number): Observable<WarehouseDocumentResponseDto> {
    return this.http.patch<WarehouseDocumentResponseDto>(`${this.endpoint}/${id}/cancel`, {});
  }

  getPdf(id: number): Observable<Blob> {
    return this.http.get(`${this.endpoint}/${id}/pdf`, { responseType: 'blob' });
  }

  pdfUrl(id: number): string {
    return `${this.endpoint}/${id}/pdf`;
  }
}
