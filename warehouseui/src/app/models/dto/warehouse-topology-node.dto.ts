import { WarehouseLocationResponseDto } from './warehouse-location.dto';

export interface WarehouseTopologyNodeResponseDto {
  nodeType: 'ZONE' | 'AISLE' | 'RACK' | 'SHELF' | 'LOCATION';
  key: string;
  label: string;
  capacityQuantity: number | null;
  usedQuantity: number;
  reservedQuantity: number;
  availableQuantity: number | null;
  occupancyPercent: number | null;
  location: WarehouseLocationResponseDto | null;
  children: WarehouseTopologyNodeResponseDto[];
}