import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { CreateWarehouseLocationRequestDto, GenerateWarehouseLayoutRequestDto, GenerateWarehouseLayoutResponseDto, PageQueryDto, PageResponseDto, WarehouseLocationResponseDto, WarehouseTopologyNodeResponseDto } from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

@Injectable({ providedIn: 'root' })
export class WarehouseLocationApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/locations`;

  getAll(query?: PageQueryDto): Observable<PageResponseDto<WarehouseLocationResponseDto>> {
    return this.http.get<PageResponseDto<WarehouseLocationResponseDto>>(this.endpoint, { params: buildHttpParams(query) });
  }

  getTopology(): Observable<WarehouseTopologyNodeResponseDto[]> {
    return this.http.get<WarehouseTopologyNodeResponseDto[]>(`${this.endpoint}/topology`);
  }

  create(request: CreateWarehouseLocationRequestDto): Observable<WarehouseLocationResponseDto> {
    return this.http.post<WarehouseLocationResponseDto>(this.endpoint, request);
  }

  generateLayout(request: GenerateWarehouseLayoutRequestDto): Observable<GenerateWarehouseLayoutResponseDto> {
    return this.http.post<GenerateWarehouseLayoutResponseDto>(`${this.endpoint}/generate`, request);
  }
}