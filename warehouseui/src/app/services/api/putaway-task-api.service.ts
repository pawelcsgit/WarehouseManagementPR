import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { ConfirmPutawayTaskRequestDto, CreatePutawayTaskRequestDto, PageQueryDto, PageResponseDto, PutawayTaskResponseDto, PutawayTaskStatus } from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

export interface PutawayTaskQueryDto extends PageQueryDto {
  status?: PutawayTaskStatus | null;
}

@Injectable({ providedIn: 'root' })
export class PutawayTaskApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/putaway-tasks`;

  getTasks(query?: PutawayTaskQueryDto): Observable<PageResponseDto<PutawayTaskResponseDto>> {
    return this.http.get<PageResponseDto<PutawayTaskResponseDto>>(this.endpoint, { params: buildHttpParams(query) });
  }

  create(request: CreatePutawayTaskRequestDto): Observable<PutawayTaskResponseDto> {
    return this.http.post<PutawayTaskResponseDto>(this.endpoint, request);
  }

  start(id: number): Observable<PutawayTaskResponseDto> {
    return this.http.post<PutawayTaskResponseDto>(`${this.endpoint}/${id}/start`, {});
  }

  confirm(id: number, request: ConfirmPutawayTaskRequestDto): Observable<PutawayTaskResponseDto> {
    return this.http.post<PutawayTaskResponseDto>(`${this.endpoint}/${id}/confirm`, request);
  }

  cancel(id: number): Observable<PutawayTaskResponseDto> {
    return this.http.patch<PutawayTaskResponseDto>(`${this.endpoint}/${id}/cancel`, {});
  }
}