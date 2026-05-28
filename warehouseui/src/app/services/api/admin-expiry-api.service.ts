import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { ExpiryScanResponseDto } from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';

@Injectable({ providedIn: 'root' })
export class AdminExpiryApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/admin/expiry`;

  scanNow(warnDays?: number): Observable<ExpiryScanResponseDto> {
    return this.http.post<ExpiryScanResponseDto>(
      `${this.endpoint}/scan-now`,
      null,
      { params: buildHttpParams({ warnDays }) }
    );
  }
}
