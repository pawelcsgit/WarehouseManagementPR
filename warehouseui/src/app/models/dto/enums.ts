export type UnitType = 'KG' | 'SZT' | 'L';

export type AlertType = 'EXPIRING_SOON' | 'EXPIRED' | 'LOW_STOCK';

export type MovementType = 'IN' | 'OUT' | 'DISPOSAL' | 'ADJUSTMENT' | 'RETURN' | 'TRANSFER';

export type BatchStatus = 'ACTIVE' | 'RESERVED' | 'EXPIRED' | 'DISPOSED' | 'BLOCKED' | 'QUARANTINE';

export type PurchaseOrderStatus = 'DRAFT' | 'ORDERED' | 'PARTIALLY_RECEIVED' | 'RECEIVED' | 'CANCELLED';

export type InventoryCountStatus = 'OPEN' | 'COUNTED' | 'APPROVED' | 'CANCELLED';

export type CustomerReturnQuality = 'OK' | 'DAMAGED' | 'EXPIRED' | 'QUARANTINE';

export type InvoiceStatus = 'IMPORTED' | 'MATCHED' | 'APPROVED' | 'PARTIALLY_PAID' | 'PAID' | 'REJECTED';

export type PaymentMethod = 'BANK_TRANSFER' | 'CASH' | 'CARD' | 'OTHER';

export type QualityInspectionStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'DISPOSED';

export type WarehouseDocumentType = 'PZ' | 'WZ' | 'MM' | 'RW' | 'PW';

export type WarehouseDocumentStatus = 'DRAFT' | 'COMPLETED' | 'CANCELLED';

export type WarehouseLocationType = 'RECEIVING' | 'PICKING' | 'BULK' | 'PACKING' | 'SHIPPING' | 'QUARANTINE' | 'DAMAGED' | 'RETURNS' | 'DISPOSAL';

export type PutawayTaskStatus = 'OPEN' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';

export type PickTaskStatus = 'OPEN' | 'IN_PROGRESS' | 'PICKED' | 'SHORT_PICKED' | 'CANCELLED';

export type DisposalStatus = 'PENDING' | 'EXECUTED' | 'CANCELLED';

export type DisposalReason = 'EXPIRED' | 'DAMAGED' | 'QUALITY_REJECTED' | 'INVENTORY_LOSS' | 'OTHER';
