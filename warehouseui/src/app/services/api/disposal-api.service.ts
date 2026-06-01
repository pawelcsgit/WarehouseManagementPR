import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreateDisposalRequestDto,
  DisposalDecisionRequestDto,
  DisposalResponseDto,
  DisposalStatus,
  PageQueryDto,
  PageResponseDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

export type DisposalQueryDto = PageQueryDto & {
  status?: DisposalStatus;
};

@Injectable({ providedIn: 'root' })
export class DisposalApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/disposals`;

  getAll(query?: DisposalQueryDto): Observable<PageResponseDto<DisposalResponseDto>> {
    return this.http.get<PageResponseDto<DisposalResponseDto>>(this.endpoint, { params: buildHttpParams(query) });
  }

  getById(id: number): Observable<DisposalResponseDto> {
    return this.http.get<DisposalResponseDto>(`${this.endpoint}/${id}`);
  }

  create(request: CreateDisposalRequestDto): Observable<DisposalResponseDto> {
    return this.http.post<DisposalResponseDto>(this.endpoint, request);
  }

  execute(id: number, request: DisposalDecisionRequestDto): Observable<DisposalResponseDto> {
    return this.http.post<DisposalResponseDto>(`${this.endpoint}/${id}/execute`, request);
  }

  cancel(id: number, request: DisposalDecisionRequestDto): Observable<DisposalResponseDto> {
    return this.http.post<DisposalResponseDto>(`${this.endpoint}/${id}/cancel`, request);
  }
}