import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreateUserRequestDto,
  PageQueryDto,
  PageResponseDto,
  UpdateUserRolesRequestDto,
  UserResponseDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from '../../services/api/http-params.util';

@Injectable({ providedIn: 'root' })
export class UserApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/admin/users`;

  getAll(query?: PageQueryDto): Observable<PageResponseDto<UserResponseDto>> {
    return this.http.get<PageResponseDto<UserResponseDto>>(this.endpoint, {
      params: buildHttpParams(query)
    });
  }

  getById(id: number): Observable<UserResponseDto> {
    return this.http.get<UserResponseDto>(`${this.endpoint}/${id}`);
  }

  create(request: CreateUserRequestDto): Observable<UserResponseDto> {
    return this.http.post<UserResponseDto>(this.endpoint, request);
  }

  updateRoles(userId: number, request: UpdateUserRolesRequestDto): Observable<UserResponseDto> {
    return this.http.patch<UserResponseDto>(`${this.endpoint}/${userId}/roles`, request);
  }
}
