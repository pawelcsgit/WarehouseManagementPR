import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { ConfirmPickTaskRequestDto, PageQueryDto, PageResponseDto, PickTaskResponseDto, PickTaskStatus } from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

export interface PickTaskQueryDto extends PageQueryDto {
  status?: PickTaskStatus | null;
  orderId?: number | null;
}

@Injectable({ providedIn: 'root' })
export class PickTaskApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/pick-tasks`;

  getTasks(query?: PickTaskQueryDto): Observable<PageResponseDto<PickTaskResponseDto>> {
    return this.http.get<PageResponseDto<PickTaskResponseDto>>(this.endpoint, { params: buildHttpParams(query) });
  }

  start(id: number): Observable<PickTaskResponseDto> {
    return this.http.post<PickTaskResponseDto>(`${this.endpoint}/${id}/start`, {});
  }

  confirm(id: number, request: ConfirmPickTaskRequestDto): Observable<PickTaskResponseDto> {
    return this.http.post<PickTaskResponseDto>(`${this.endpoint}/${id}/confirm`, request);
  }
}