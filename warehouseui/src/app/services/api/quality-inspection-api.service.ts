import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  PageQueryDto,
  PageResponseDto,
  QualityInspectionDecisionRequestDto,
  QualityInspectionResponseDto,
  QualityInspectionStatus
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

export type QualityInspectionQueryDto = PageQueryDto & {
  status?: QualityInspectionStatus;
};

@Injectable({ providedIn: 'root' })
export class QualityInspectionApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/quality-inspections`;

  getAll(query?: QualityInspectionQueryDto): Observable<PageResponseDto<QualityInspectionResponseDto>> {
    return this.http.get<PageResponseDto<QualityInspectionResponseDto>>(this.endpoint, { params: buildHttpParams(query) });
  }

  getById(id: number): Observable<QualityInspectionResponseDto> {
    return this.http.get<QualityInspectionResponseDto>(`${this.endpoint}/${id}`);
  }

  createForReturn(returnId: number): Observable<QualityInspectionResponseDto> {
    return this.http.post<QualityInspectionResponseDto>(`${this.endpoint}/returns/${returnId}`, {});
  }

  approve(id: number, request: QualityInspectionDecisionRequestDto): Observable<QualityInspectionResponseDto> {
    return this.http.post<QualityInspectionResponseDto>(`${this.endpoint}/${id}/approve`, request);
  }

  reject(id: number, request: QualityInspectionDecisionRequestDto): Observable<QualityInspectionResponseDto> {
    return this.http.post<QualityInspectionResponseDto>(`${this.endpoint}/${id}/reject`, request);
  }

  dispose(id: number, request: QualityInspectionDecisionRequestDto): Observable<QualityInspectionResponseDto> {
    return this.http.post<QualityInspectionResponseDto>(`${this.endpoint}/${id}/dispose`, request);
  }
}