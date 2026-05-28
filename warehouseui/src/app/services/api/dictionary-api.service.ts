import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { DictionaryItemResponseDto } from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';

@Injectable({ providedIn: 'root' })
export class DictionaryApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/dictionaries`;

  getUnits(): Observable<DictionaryItemResponseDto[]> {
    return this.http.get<DictionaryItemResponseDto[]>(`${this.endpoint}/units`);
  }

  getAlertTypes(): Observable<DictionaryItemResponseDto[]> {
    return this.http.get<DictionaryItemResponseDto[]>(`${this.endpoint}/alert-types`);
  }

  getMovementTypes(): Observable<DictionaryItemResponseDto[]> {
    return this.http.get<DictionaryItemResponseDto[]>(`${this.endpoint}/movement-types`);
  }

  getQualityInspectionStatuses(): Observable<DictionaryItemResponseDto[]> {
    return this.http.get<DictionaryItemResponseDto[]>(`${this.endpoint}/quality-inspection-statuses`);
  }

  getWarehouseDocumentTypes(): Observable<DictionaryItemResponseDto[]> {
    return this.http.get<DictionaryItemResponseDto[]>(`${this.endpoint}/warehouse-document-types`);
  }

  getWarehouseDocumentStatuses(): Observable<DictionaryItemResponseDto[]> {
    return this.http.get<DictionaryItemResponseDto[]>(`${this.endpoint}/warehouse-document-statuses`);
  }

  getWarehouseLocationTypes(): Observable<DictionaryItemResponseDto[]> {
    return this.http.get<DictionaryItemResponseDto[]>(`${this.endpoint}/warehouse-location-types`);
  }

  getPutawayTaskStatuses(): Observable<DictionaryItemResponseDto[]> {
    return this.http.get<DictionaryItemResponseDto[]>(`${this.endpoint}/putaway-task-statuses`);
  }

  getPickTaskStatuses(): Observable<DictionaryItemResponseDto[]> {
    return this.http.get<DictionaryItemResponseDto[]>(`${this.endpoint}/pick-task-statuses`);
  }
}