import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CategoryResponseDto,
  CreateCategoryRequestDto,
  PageQueryDto,
  PageResponseDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

@Injectable({ providedIn: 'root' })
export class CategoryApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/categories`;

  getAll(query?: PageQueryDto): Observable<PageResponseDto<CategoryResponseDto>> {
    return this.http.get<PageResponseDto<CategoryResponseDto>>(this.endpoint, {
      params: buildHttpParams(query)
    });
  }

  getById(id: number): Observable<CategoryResponseDto> {
    return this.http.get<CategoryResponseDto>(`${this.endpoint}/${id}`);
  }

  create(request: CreateCategoryRequestDto): Observable<CategoryResponseDto> {
    return this.http.post<CategoryResponseDto>(this.endpoint, request);
  }
}
