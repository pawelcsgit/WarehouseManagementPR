import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { TimeOverrideRequestDto, TimeStatusResponseDto } from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';

@Injectable({ providedIn: 'root' })
export class AdminTimeApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/admin/time`;

  getStatus(): Observable<TimeStatusResponseDto> {
    return this.http.get<TimeStatusResponseDto>(this.endpoint);
  }

  overrideTime(request: TimeOverrideRequestDto): Observable<TimeStatusResponseDto> {
    return this.http.post<TimeStatusResponseDto>(`${this.endpoint}/override`, request);
  }

  clearOverride(): Observable<TimeStatusResponseDto> {
    return this.http.delete<TimeStatusResponseDto>(`${this.endpoint}/override`);
  }
}
