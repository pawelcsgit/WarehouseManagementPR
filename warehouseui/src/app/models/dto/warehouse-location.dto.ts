import { WarehouseLocationType } from './enums';

export interface CreateWarehouseLocationRequestDto {
  code: string;
  name: string;
  zone?: string | null;
  active?: boolean | null;
  type?: WarehouseLocationType | null;
  aisle?: string | null;
  rack?: string | null;
  shelf?: string | null;
  bin?: string | null;
  capacityQuantity?: number | null;
  widthCm?: number | null;
  lengthCm?: number | null;
  blocked?: boolean | null;
  blockedReason?: string | null;
}

export interface WarehouseLocationResponseDto {
  id: number;
  code: string;
  name: string;
  zone: string | null;
  active: boolean;
  type: WarehouseLocationType;
  aisle: string | null;
  rack: string | null;
  shelf: string | null;
  bin: string | null;
  widthCm: number | null;
  lengthCm: number | null;
  capacityAreaCm2: number | null;
  capacityQuantity: number | null;
  usedQuantity: number;
  reservedQuantity: number;
  availableQuantity: number | null;
  usedAreaCm2: number;
  reservedAreaCm2: number;
  availableAreaCm2: number | null;
  occupancyPercent: number | null;
  blocked: boolean;
  blockedReason: string | null;
  createdAt: string | null;
}
export interface GenerateWarehouseLayoutRequestDto {
  codePrefix: string;
  zone?: string | null;
  namePrefix?: string | null;
  type?: WarehouseLocationType | null;
  aisleCount: number;
  racksPerAisle: number;
  shelvesPerRack: number;
  binsPerShelf: number;
  capacityQuantity?: number | null;
  widthCm?: number | null;
  lengthCm?: number | null;
  active?: boolean | null;
}

export interface GenerateWarehouseLayoutResponseDto {
  codePrefix: string;
  zone: string | null;
  requestedLocations: number;
  createdLocations: number;
  skippedExisting: number;
}
