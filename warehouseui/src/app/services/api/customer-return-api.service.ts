import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { CreateCustomerReturnRequestDto, CustomerReturnResponseDto, PageQueryDto, PageResponseDto } from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

@Injectable({ providedIn: 'root' })
export class CustomerReturnApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/returns`;

  getAll(query?: PageQueryDto): Observable<PageResponseDto<CustomerReturnResponseDto>> {
    return this.http.get<PageResponseDto<CustomerReturnResponseDto>>(this.endpoint, { params: buildHttpParams(query) });
  }

  getById(id: number): Observable<CustomerReturnResponseDto> {
    return this.http.get<CustomerReturnResponseDto>(`${this.endpoint}/${id}`);
  }

  create(request: CreateCustomerReturnRequestDto): Observable<CustomerReturnResponseDto> {
    return this.http.post<CustomerReturnResponseDto>(this.endpoint, request);
  }
}