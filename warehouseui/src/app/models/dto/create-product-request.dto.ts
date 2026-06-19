import { UnitType } from './enums';

export interface CreateProductRequestDto {
  name: string;
  categoryId: number;
  unit: UnitType;
  barcode: string;
  minStockLevel: number;
  active: boolean;
  defaultLocationId: number | null;
  itemWidthCm: number | null;
  itemLengthCm: number | null;
}
