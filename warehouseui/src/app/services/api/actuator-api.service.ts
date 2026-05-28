import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_BASE_URL } from '../../core/config/api-base-url.token';

export interface ActuatorHealthResponseDto {
  status: string;
  components?: Record<string, unknown>;
}

export interface ActuatorInfoResponseDto {
  app?: {
    name?: string;
    description?: string;
    version?: string;
  };
}

export interface ActuatorMetricResponseDto {
  name: string;
  measurements: Array<{
    statistic: string;
    value: number;
  }>;
}

@Injectable({ providedIn: 'root' })
export class ActuatorApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/actuator`;

  health(): Observable<ActuatorHealthResponseDto> {
    return this.http.get<ActuatorHealthResponseDto>(`${this.endpoint}/health`);
  }

  info(): Observable<ActuatorInfoResponseDto> {
    return this.http.get<ActuatorInfoResponseDto>(`${this.endpoint}/info`);
  }

  metric(name: string): Observable<ActuatorMetricResponseDto> {
    return this.http.get<ActuatorMetricResponseDto>(`${this.endpoint}/metrics/${name}`);
  }
}
