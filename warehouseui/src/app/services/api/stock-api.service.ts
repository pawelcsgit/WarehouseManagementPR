import { HttpClient, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  BatchStatus,
  DisposeStockEntryRequestDto,
  IssueStockByBarcodeRequestDto,
  IssueStockByBatchRequestDto,
  IssueStockRequestDto,
  IssueStockResponseDto,
  MoveStockEntryLocationRequestDto,
  MovementType,
  PageQueryDto,
  PageResponseDto,
  ReceiveStockByBarcodeRequestDto,
  ReceiveStockExcelImportResultResponseDto,
  ReceiveStockRequestDto,
  StockEntryResponseDto,
  StockEntryTimelineEventResponseDto,
  StockMovementResponseDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';
import { buildHttpParams } from './http-params.util';
import { idempotencyHeaders } from './idempotency-key.util';

export interface StockEntriesQueryDto extends PageQueryDto {
  productId?: number;
  supplierId?: number;
  locationId?: number;
  status?: BatchStatus;
}

export interface StockMovementsQueryDto extends PageQueryDto {
  productId?: number;
  stockEntryId?: number;
  movementType?: MovementType;
  movedFrom?: string;
  movedTo?: string;
  reason?: string;
}

@Injectable({ providedIn: 'root' })
export class StockApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/stock`;

  receive(request: ReceiveStockRequestDto): Observable<StockEntryResponseDto> {
    return this.http.post<StockEntryResponseDto>(`${this.endpoint}/receive`, request);
  }

  receiveByBarcode(request: ReceiveStockByBarcodeRequestDto): Observable<StockEntryResponseDto> {
    return this.http.post<StockEntryResponseDto>(`${this.endpoint}/receive/by-barcode`, request);
  }

  receiveExcel(file: File, idempotencyKey?: string): Observable<ReceiveStockExcelImportResultResponseDto> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<ReceiveStockExcelImportResultResponseDto>(
      `${this.endpoint}/receive/excel`,
      formData,
      idempotencyHeaders(idempotencyKey)
    );
  }

  getReceiveTemplate(): Observable<Blob> {
    return this.http.get(`${this.endpoint}/receive/template`, { responseType: 'blob' });
  }

  getEntries(query?: StockEntriesQueryDto): Observable<PageResponseDto<StockEntryResponseDto>> {
    return this.http.get<PageResponseDto<StockEntryResponseDto>>(`${this.endpoint}/entries`, {
      params: buildHttpParams(query)
    });
  }

  getEntryTimeline(entryId: number): Observable<StockEntryTimelineEventResponseDto[]> {
    return this.http.get<StockEntryTimelineEventResponseDto[]>(`${this.endpoint}/entries/${entryId}/timeline`);
  }

  deleteEntry(entryId: number): Observable<void> {
    return this.http.delete<void>(`${this.endpoint}/entries/${entryId}`);
  }

  disposeEntry(entryId: number, request: DisposeStockEntryRequestDto): Observable<StockMovementResponseDto> {
    return this.http.post<StockMovementResponseDto>(`${this.endpoint}/entries/${entryId}/dispose`, request);
  }

  moveEntry(entryId: number, request: MoveStockEntryLocationRequestDto): Observable<StockEntryResponseDto> {
    return this.http.post<StockEntryResponseDto>(`${this.endpoint}/entries/${entryId}/move`, request);
  }

  issue(request: IssueStockRequestDto, idempotencyKey: string): Observable<IssueStockResponseDto> {
    const headers = new HttpHeaders({ 'Idempotency-Key': idempotencyKey });
    return this.http.post<IssueStockResponseDto>(`${this.endpoint}/issue`, request, { headers });
  }


  issueByBatch(request: IssueStockByBatchRequestDto, idempotencyKey: string): Observable<IssueStockResponseDto> {
    const headers = new HttpHeaders({ 'Idempotency-Key': idempotencyKey });
    return this.http.post<IssueStockResponseDto>(`${this.endpoint}/issue/by-batch`, request, { headers });
  }
  issueByBarcode(request: IssueStockByBarcodeRequestDto, idempotencyKey: string): Observable<IssueStockResponseDto> {
    const headers = new HttpHeaders({ 'Idempotency-Key': idempotencyKey });
    return this.http.post<IssueStockResponseDto>(`${this.endpoint}/issue/by-barcode`, request, { headers });
  }

  getMovements(query?: StockMovementsQueryDto): Observable<PageResponseDto<StockMovementResponseDto>> {
    return this.http.get<PageResponseDto<StockMovementResponseDto>>(`${this.endpoint}/movements`, {
      params: buildHttpParams(query)
    });
  }
}
