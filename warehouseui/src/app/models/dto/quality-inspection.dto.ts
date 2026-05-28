import { CustomerReturnQuality, QualityInspectionStatus } from './enums';

export interface QualityInspectionDecisionRequestDto {
  notes?: string | null;
  decisionBy?: string | null;
}

export interface QualityInspectionResponseDto {
  id: number;
  status: QualityInspectionStatus;
  customerReturnId: number;
  returnNo: string;
  stockEntryId: number;
  batchNo: string | null;
  productId: number;
  productName: string;
  quantity: number;
  returnQuality: CustomerReturnQuality;
  notes: string | null;
  decisionAt: string | null;
  decisionBy: string | null;
  createdAt: string | null;
}