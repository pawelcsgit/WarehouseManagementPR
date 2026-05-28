import { Injectable } from '@angular/core';

import {
  AlertRow,
  CategoryValueBar,
  DashboardSummary,
  ExchangeRates,
  ReportSummary,
  RiskByCategoryRow,
  StockRow
} from './warehouse.models';

@Injectable({ providedIn: 'root' })
export class WarehouseMockDataService {
  getExchangeRates(): ExchangeRates {
    return { eur: 4.25, usd: 3.95 };
  }

  getDashboardSummary(): DashboardSummary {
    return {
      products: 48,
      activeBatches: 134,
      expiringSoon: 12,
      expired: 3
    };
  }

  getAlerts(): AlertRow[] {
    return [
      {
        id: 1,
        product: 'Mleko 3.2%',
        type: 'Przeterminowane',
        batch: '#1042',
        expiryDate: '2025-05-09',
        quantity: '8 szt.',
        value: '32.00 zl',
        severity: 'danger'
      },
      {
        id: 2,
        product: 'Jogurt balkanski',
        type: 'Wygasa wkrotce',
        batch: '#1039',
        expiryDate: '2025-05-13',
        quantity: '24 szt.',
        value: '96.00 zl',
        severity: 'warn'
      },
      {
        id: 3,
        product: 'Kurczak filet',
        type: 'Wygasa wkrotce',
        batch: '#1044',
        expiryDate: '2025-05-14',
        quantity: '15 kg',
        value: '210.00 zl',
        severity: 'warn'
      }
    ];
  }

  getStockRows(): StockRow[] {
    return [
      {
        product: 'Mleko 3.2%',
        category: 'Nabial',
        totalQuantity: '120 szt.',
        reservedQuantity: '0 szt.',
        availableQuantity: '120 szt.',
        batches: 5,
        oldestBatchDate: '2025-05-13',
        valuePln: '480.00 zl',
        status: 'KRYTYCZNY'
      },
      {
        product: 'Cheddar',
        category: 'Nabial',
        totalQuantity: '45 kg',
        reservedQuantity: '0 kg',
        availableQuantity: '45 kg',
        batches: 3,
        oldestBatchDate: '2025-06-01',
        valuePln: '900.00 zl',
        status: 'OK'
      },
      {
        product: 'Kurczak filet',
        category: 'Mieso',
        totalQuantity: '80 kg',
        reservedQuantity: '0 kg',
        availableQuantity: '80 kg',
        batches: 4,
        oldestBatchDate: '2025-05-14',
        valuePln: '1120.00 zl',
        status: 'UWAGA'
      }
    ];
  }

  getReportSummary(): ReportSummary {
    return {
      totalPln: 24830,
      totalEur: 5842,
      totalUsd: 6286,
      wasteRiskPln: 1240,
      avgRotationDays: 8.3
    };
  }

  getRiskByCategory(): RiskByCategoryRow[] {
    return [
      { category: 'Nabial', valuePln: '12 400 zl', valueEur: '2 918 EUR', riskyBatches: 68, riskPln: '840 zl', status: 'SREDNIE' },
      { category: 'Mieso', valuePln: '8 200 zl', valueEur: '1 929 EUR', riskyBatches: 32, riskPln: '400 zl', status: 'WYSOKIE' },
      { category: 'Warzywa', valuePln: '2 800 zl', valueEur: '659 EUR', riskyBatches: 24, riskPln: '0 zl', status: 'BRAK' }
    ];
  }

  getCategoryValueBars(): CategoryValueBar[] {
    return [
      { label: 'Nabial', value: '12 400 zl', percent: 75, tone: 'accent' },
      { label: 'Mieso', value: '8 200 zl', percent: 48, tone: 'accent' },
      { label: 'Warzywa', value: '2 800 zl', percent: 22, tone: 'ok' },
      { label: 'Inne', value: '1 430 zl', percent: 10, tone: 'ok' }
    ];
  }
}
