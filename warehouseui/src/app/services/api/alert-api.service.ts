import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  AcknowledgeAlertRequestDto,
  AlertResponseDto,
  AlertType,
  PageQueryDto,
  PageResponseDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

export interface AlertsQueryDto extends PageQueryDto {
  type?: AlertType;
}

@Injectable({ providedIn: 'root' })
export class AlertApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/alerts`;

  getActiveAlerts(query?: AlertsQueryDto): Observable<PageResponseDto<AlertResponseDto>> {
    return this.http.get<PageResponseDto<AlertResponseDto>>(this.endpoint, {
      params: buildHttpParams(query)
    });
  }

  getCountByType(): Observable<Partial<Record<AlertType, number>>> {
    return this.http.get<Partial<Record<AlertType, number>>>(`${this.endpoint}/stats/count-by-type`);
  }

  acknowledge(alertId: number, request: AcknowledgeAlertRequestDto): Observable<AlertResponseDto> {
    return this.http.patch<AlertResponseDto>(`${this.endpoint}/${alertId}/acknowledge`, request);
  }
}
