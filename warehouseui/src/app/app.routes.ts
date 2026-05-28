import { Routes } from '@angular/router';

import { LoginComponent } from './auth/login.component';
import { authGuard } from './core/auth/auth.guard';
import { WarehouseShellComponent } from './warehouse/warehouse-shell.component';
import { AlertsViewComponent } from './warehouse/views/alerts-view.component';
import { BatchesViewComponent } from './warehouse/views/batches-view.component';
import { DashboardViewComponent } from './warehouse/views/dashboard-view.component';
import { DataExchangeViewComponent } from './warehouse/views/data-exchange-view.component';
import { InvoiceViewComponent } from './warehouse/views/invoice-view.component';
import { InvoicesViewComponent } from './warehouse/views/invoices-view.component';
import { IssueViewComponent } from './warehouse/views/issue-view.component';
import { MonitoringViewComponent } from './warehouse/views/monitoring-view.component';
import { OrdersViewComponent } from './warehouse/views/orders-view.component';
import { ProductsViewComponent } from './warehouse/views/products-view.component';
import { MovementsViewComponent } from './warehouse/views/movements-view.component';
import { ReceiveViewComponent } from './warehouse/views/receive-view.component';
import { ReportsViewComponent } from './warehouse/views/reports-view.component';
import { StockViewComponent } from './warehouse/views/stock-view.component';
import { ReturnsViewComponent } from './warehouse/views/returns-view.component';
import { InventoryCountsViewComponent } from './warehouse/views/inventory-counts-view.component';
import { PurchaseOrdersViewComponent } from './warehouse/views/purchase-orders-view.component';
import { LocationsViewComponent } from './warehouse/views/locations-view.component';
import { SuppliersViewComponent } from './warehouse/views/suppliers-view.component';
import { QualityInspectionsViewComponent } from './warehouse/views/quality-inspections-view.component';
import { WarehouseDocumentsViewComponent } from './warehouse/views/warehouse-documents-view.component';
import { BarcodeScannerViewComponent } from './warehouse/views/barcode-scanner-view.component';
import { PutawayTasksViewComponent } from './warehouse/views/putaway-tasks-view.component';
import { PickTasksViewComponent } from './warehouse/views/pick-tasks-view.component';
import { OperatorPanelViewComponent } from './warehouse/views/operator-panel-view.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  {
    path: '',
    component: WarehouseShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', component: DashboardViewComponent },
      { path: 'operator', component: OperatorPanelViewComponent },
      { path: 'alerts', component: AlertsViewComponent },
      { path: 'products', component: ProductsViewComponent },
      { path: 'suppliers', component: SuppliersViewComponent },
      { path: 'locations', component: LocationsViewComponent },
      { path: 'stock', component: StockViewComponent },
      { path: 'batches', component: BatchesViewComponent },
      { path: 'receive', component: ReceiveViewComponent },
      { path: 'issue', component: IssueViewComponent },
      { path: 'orders', component: OrdersViewComponent },
      { path: 'putaway-tasks', component: PutawayTasksViewComponent },
      { path: 'pick-tasks', component: PickTasksViewComponent },
      { path: 'purchase-orders', component: PurchaseOrdersViewComponent },
      { path: 'inventory-counts', component: InventoryCountsViewComponent },
      { path: 'returns', component: ReturnsViewComponent },
      { path: 'quality-inspections', component: QualityInspectionsViewComponent },
      { path: 'invoice', component: InvoiceViewComponent },
      { path: 'invoices', component: InvoicesViewComponent },
      { path: 'movements', component: MovementsViewComponent },
      { path: 'warehouse-documents', component: WarehouseDocumentsViewComponent },
      { path: 'scanner', component: BarcodeScannerViewComponent },
      { path: 'reports', component: ReportsViewComponent },
      { path: 'data-exchange', component: DataExchangeViewComponent },
      { path: 'monitoring', component: MonitoringViewComponent }
    ]
  },
  { path: '**', redirectTo: '' }
];