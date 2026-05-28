import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreatePaymentRequestDto,
  InvoiceImportResultResponseDto,
  InvoiceResponseDto,
  InvoiceStatus,
  PageQueryDto,
  PageResponseDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

export type InvoiceQueryDto = PageQueryDto & {
  supplierId?: number;
  status?: InvoiceStatus;
};

@Injectable({ providedIn: 'root' })
export class InvoiceApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/invoices`;

  getAll(query?: InvoiceQueryDto): Observable<PageResponseDto<InvoiceResponseDto>> {
    return this.http.get<PageResponseDto<InvoiceResponseDto>>(this.endpoint, {
      params: buildHttpParams(query)
    });
  }

  getById(id: number): Observable<InvoiceResponseDto> {
    return this.http.get<InvoiceResponseDto>(`${this.endpoint}/${id}`);
  }

  importInvoices(file: File): Observable<InvoiceImportResultResponseDto> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<InvoiceImportResultResponseDto>(`${this.endpoint}/import`, formData);
  }

  matchOrder(id: number, orderId: number): Observable<InvoiceResponseDto> {
    return this.http.post<InvoiceResponseDto>(`${this.endpoint}/${id}/match-order/${orderId}`, {});
  }

  approve(id: number): Observable<InvoiceResponseDto> {
    return this.http.post<InvoiceResponseDto>(`${this.endpoint}/${id}/approve`, {});
  }

  reject(id: number): Observable<InvoiceResponseDto> {
    return this.http.post<InvoiceResponseDto>(`${this.endpoint}/${id}/reject`, {});
  }

  addPayment(id: number, request: CreatePaymentRequestDto): Observable<InvoiceResponseDto> {
    return this.http.post<InvoiceResponseDto>(`${this.endpoint}/${id}/payments`, request);
  }

  getPdf(id: number): Observable<Blob> {
    return this.http.get(`${this.endpoint}/${id}/pdf`, { responseType: 'blob' });
  }
}