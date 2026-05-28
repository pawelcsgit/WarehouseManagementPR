import { PickTaskStatus } from './enums';

export interface ConfirmPickTaskRequestDto {
  pickedQuantity?: number | null;
  pickedBy?: string | null;
  sourceLocationCode?: string | null;
  barcode?: string | null;
  batchNo?: string | null;
  shortageReason?: string | null;
}

export interface PickTaskResponseDto {
  id: number;
  taskNo: string;
  status: PickTaskStatus;
  orderId: number;
  orderNo: string;
  orderItemId: number;
  productId: number;
  productName: string;
  barcode: string;
  stockEntryId: number;
  batchNo: string | null;
  sourceLocationId: number | null;
  sourceLocationCode: string | null;
  quantityRequested: number;
  quantityPicked: number;
  assignedTo: string | null;
  pickedAt: string | null;
  pickedBy: string | null;
  shortageReason: string | null;
  createdAt: string | null;
}