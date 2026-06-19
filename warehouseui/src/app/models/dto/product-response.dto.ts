import { UnitType } from './enums';

export interface ProductResponseDto {
  id: number;
  name: string;
  categoryId: number;
  categoryName: string;
  unit: UnitType;
  barcode: string;
  minStockLevel: number;
  quantityCurrent: number;
  quantityReserved: number;
  quantityAvailable: number;
  active: boolean;
  defaultLocationId: number | null;
  defaultLocationCode: string | null;
  itemWidthCm: number | null;
  itemLengthCm: number | null;
  itemAreaCm2: number | null;
  createdAt: string;
}
