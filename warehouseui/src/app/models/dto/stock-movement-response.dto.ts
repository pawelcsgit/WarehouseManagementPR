import { MovementType } from './enums';

export interface StockMovementResponseDto {
  id: number;
  productId: number;
  stockEntryId: number;
  movementType: MovementType;
  quantity: number;
  movedAt: string;
  reason: string | null;
  operationId: string;
}
