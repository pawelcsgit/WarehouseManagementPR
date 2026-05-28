export type StockEntryTimelineEventType =
  | 'RECEIVE'
  | 'TRANSFER'
  | 'RESERVATION_CREATED'
  | 'ISSUE'
  | 'RETURN'
  | 'DISPOSAL'
  | 'ADJUSTMENT';

export interface StockEntryTimelineEventResponseDto {
  eventAt: string | null;
  eventType: StockEntryTimelineEventType;
  sourceType: string;
  sourceId: number | null;
  quantity: number | null;
  description: string;
  orderNo: string | null;
  reason: string | null;
  operationId: string | null;
}