export interface ExchangeRates {
  eur: number;
  usd: number;
}

export interface DashboardSummary {
  products: number;
  activeBatches: number;
  expiringSoon: number;
  expired: number;
}

export type AlertSeverity = 'danger' | 'warn' | 'ok' | 'navy';

export interface AlertRow {
  id: number;
  product: string;
  type: string;
  batch: string;
  expiryDate: string;
  quantity: string;
  value: string;
  severity: AlertSeverity;
}

export interface StockRow {
  product: string;
  category: string;
  totalQuantity: string;
  reservedQuantity: string;
  availableQuantity: string;
  batches: number;
  oldestBatchDate: string;
  valuePln: string;
  status: 'OK' | 'UWAGA' | 'KRYTYCZNY';
}

export interface ReportSummary {
  totalPln: number;
  totalEur: number;
  totalUsd: number;
  wasteRiskPln: number;
  avgRotationDays: number;
}

export interface RiskByCategoryRow {
  category: string;
  valuePln: string;
  valueEur: string;
  riskyBatches: number;
  riskPln: string;
  status: 'BRAK' | 'SREDNIE' | 'WYSOKIE';
}

export interface CategoryValueBar {
  label: string;
  value: string;
  percent: number;
  tone: 'accent' | 'ok' | 'danger';
}
