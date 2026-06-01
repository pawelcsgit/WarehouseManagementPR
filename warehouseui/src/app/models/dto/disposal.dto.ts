import { DisposalReason, DisposalStatus } from './enums';

export interface CreateDisposalRequestDto {
  stockEntryId: number;
  reason?: DisposalReason | null;
  notes?: string | null;
}

export interface DisposalDecisionRequestDto {
  notes?: string | null;
  decidedBy?: string | null;
}

export interface DisposalResponseDto {
  id: number;
  disposalNo: string;
  status: DisposalStatus;
  reason: DisposalReason;
  stockEntryId: number;
  batchNo: string | null;
  productId: number;
  productName: string;
  quantity: number;
  expiryDate: string;
  source: string | null;
  notes: string | null;
  executedAt: string | null;
  executedBy: string | null;
  cancelledAt: string | null;
  cancelledBy: string | null;
  createdAt: string | null;
}