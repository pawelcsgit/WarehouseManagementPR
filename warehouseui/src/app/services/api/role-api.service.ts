import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { CreateRoleRequestDto, PageQueryDto, PageResponseDto, RoleResponseDto } from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

@Injectable({ providedIn: 'root' })
export class RoleApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/admin/roles`;

  getAll(query?: PageQueryDto): Observable<PageResponseDto<RoleResponseDto>> {
    return this.http.get<PageResponseDto<RoleResponseDto>>(this.endpoint, {
      params: buildHttpParams(query)
    });
  }

  getById(id: number): Observable<RoleResponseDto> {
    return this.http.get<RoleResponseDto>(`${this.endpoint}/${id}`);
  }

  create(request: CreateRoleRequestDto): Observable<RoleResponseDto> {
    return this.http.post<RoleResponseDto>(this.endpoint, request);
  }
}
