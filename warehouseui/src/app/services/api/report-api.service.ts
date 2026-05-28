import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  ExpirySummaryResponseDto,
  IntSummaryStatisticsDto,
  StockValueResponseDto,
  WasteRiskResponseDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

@Injectable({ providedIn: 'root' })
export class ReportApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/reports`;

  getStockValue(): Observable<StockValueResponseDto[]> {
    return this.http.get<StockValueResponseDto[]>(`${this.endpoint}/stock-value`);
  }

  getExpirySummary(days = 7): Observable<ExpirySummaryResponseDto[]> {
    return this.http.get<ExpirySummaryResponseDto[]>(`${this.endpoint}/expiry-summary`, {
      params: buildHttpParams({ days })
    });
  }

  getWasteRisk(days = 7): Observable<WasteRiskResponseDto[]> {
    return this.http.get<WasteRiskResponseDto[]>(`${this.endpoint}/waste-risk`, {
      params: buildHttpParams({ days })
    });
  }

  getExpiryStats(days = 7): Observable<Record<string, IntSummaryStatisticsDto>> {
    return this.http.get<Record<string, IntSummaryStatisticsDto>>(`${this.endpoint}/expiry-stats`, {
      params: buildHttpParams({ days })
    });
  }

  getRotation(): Observable<Record<string, number>> {
    return this.http.get<Record<string, number>>(`${this.endpoint}/rotation`);
  }
}
