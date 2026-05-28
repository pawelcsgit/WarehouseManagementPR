import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { ImportResultResponseDto } from '../../models/dto';

@Injectable({ providedIn: 'root' })
export class DataExchangeApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/data`;

  importProducts(file: File): Observable<ImportResultResponseDto> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<ImportResultResponseDto>(`${this.endpoint}/import/products`, formData);
  }

  importDeliveries(file: File): Observable<ImportResultResponseDto> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<ImportResultResponseDto>(`${this.endpoint}/import/deliveries`, formData);
  }

  exportUrl(kind: 'stock' | 'stock-value' | 'alerts' | 'movements'): string {
    return `${this.endpoint}/export/${kind}`;
  }

  export(kind: 'stock' | 'stock-value' | 'alerts' | 'movements'): Observable<Blob> {
    return this.http.get(`${this.endpoint}/export/${kind}`, {
      responseType: 'blob'
    });
  }
}
