import { AlertType } from './enums';

export interface AlertResponseDto {
  id: number;
  productId: number | null;
  stockEntryId: number | null;
  batchNo: string | null;
  alertType: AlertType;
  acknowledged: boolean;
  acknowledgedBy: string | null;
  acknowledgedAt: string | null;
  createdAt: string;
}
