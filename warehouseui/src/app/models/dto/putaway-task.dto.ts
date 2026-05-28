import { PutawayTaskStatus } from './enums';

export interface CreatePutawayTaskRequestDto {
  stockEntryId: number;
  targetLocationId?: number | null;
  assignedTo?: string | null;
  notes?: string | null;
}

export interface ConfirmPutawayTaskRequestDto {
  targetLocationId?: number | null;
  locationCode?: string | null;
  completedBy?: string | null;
  notes?: string | null;
}

export interface PutawayTaskResponseDto {
  id: number;
  taskNo: string;
  status: PutawayTaskStatus;
  stockEntryId: number;
  batchNo: string | null;
  productId: number;
  productName: string;
  quantity: number;
  targetLocationId: number | null;
  targetLocationCode: string | null;
  assignedTo: string | null;
  completedAt: string | null;
  completedBy: string | null;
  notes: string | null;
  createdAt: string | null;
}