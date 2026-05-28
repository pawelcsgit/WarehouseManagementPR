import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreateProductRequestDto,
  PageQueryDto,
  PageResponseDto,
  ProductResponseDto,
  StockEntryResponseDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

@Injectable({ providedIn: 'root' })
export class ProductApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/products`;

  getAll(query?: PageQueryDto): Observable<PageResponseDto<ProductResponseDto>> {
    return this.http.get<PageResponseDto<ProductResponseDto>>(this.endpoint, {
      params: buildHttpParams(query)
    });
  }

  getById(id: number): Observable<ProductResponseDto> {
    return this.http.get<ProductResponseDto>(`${this.endpoint}/${id}`);
  }

  getByBarcode(barcode: string): Observable<ProductResponseDto> {
    return this.http.get<ProductResponseDto>(`${this.endpoint}/barcode/${barcode}`);
  }

  create(request: CreateProductRequestDto): Observable<ProductResponseDto> {
    return this.http.post<ProductResponseDto>(this.endpoint, request);
  }

  getStockByProduct(
    productId: number,
    query?: PageQueryDto
  ): Observable<PageResponseDto<StockEntryResponseDto>> {
    return this.http.get<PageResponseDto<StockEntryResponseDto>>(
      `${this.endpoint}/${productId}/stock`,
      { params: buildHttpParams(query) }
    );
  }
}
