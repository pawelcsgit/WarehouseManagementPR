import { Routes } from '@angular/router';

import { LoginComponent } from './identity/auth/login.component';
import { authGuard } from './identity/auth/auth.guard';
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
import { ShopViewComponent } from './warehouse/views/shop-view.component';
import { DisposalsViewComponent } from './warehouse/views/disposals-view.component';

const managerRoles = ['ADMIN', 'WAREHOUSE_MANAGER'];
const specialistRoles = ['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_SPECIALIST'];
const workerRoles = ['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_SPECIALIST', 'WAREHOUSE_WORKER'];
const viewerRoles = ['VIEWER'];

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  {
    path: '',
    component: WarehouseShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'shop', component: ShopViewComponent, canActivate: [authGuard], data: { roles: viewerRoles } },
      { path: 'dashboard', component: DashboardViewComponent, canActivate: [authGuard], data: { roles: specialistRoles } },
      { path: 'operator', component: OperatorPanelViewComponent, canActivate: [authGuard], data: { roles: workerRoles } },
      { path: 'alerts', component: AlertsViewComponent, canActivate: [authGuard], data: { roles: specialistRoles } },
      { path: 'products', component: ProductsViewComponent, canActivate: [authGuard], data: { roles: specialistRoles } },
      { path: 'suppliers', component: SuppliersViewComponent, canActivate: [authGuard], data: { roles: managerRoles } },
      { path: 'locations', component: LocationsViewComponent, canActivate: [authGuard], data: { roles: managerRoles } },
      { path: 'stock', component: StockViewComponent, canActivate: [authGuard], data: { roles: specialistRoles } },
      { path: 'batches', component: BatchesViewComponent, canActivate: [authGuard], data: { roles: specialistRoles } },
      { path: 'receive', component: ReceiveViewComponent, canActivate: [authGuard], data: { roles: workerRoles } },
      { path: 'issue', component: IssueViewComponent, canActivate: [authGuard], data: { roles: specialistRoles } },
      { path: 'orders', component: OrdersViewComponent, canActivate: [authGuard], data: { roles: specialistRoles } },
      { path: 'putaway-tasks', component: PutawayTasksViewComponent, canActivate: [authGuard], data: { roles: workerRoles } },
      { path: 'pick-tasks', component: PickTasksViewComponent, canActivate: [authGuard], data: { roles: workerRoles } },
      { path: 'purchase-orders', component: PurchaseOrdersViewComponent, canActivate: [authGuard], data: { roles: managerRoles } },
      { path: 'inventory-counts', component: InventoryCountsViewComponent, canActivate: [authGuard], data: { roles: managerRoles } },
      { path: 'returns', component: ReturnsViewComponent, canActivate: [authGuard], data: { roles: managerRoles } },
      { path: 'quality-inspections', component: QualityInspectionsViewComponent, canActivate: [authGuard], data: { roles: managerRoles } },
      { path: 'invoice', component: InvoiceViewComponent, canActivate: [authGuard], data: { roles: managerRoles } },
      { path: 'invoices', component: InvoicesViewComponent, canActivate: [authGuard], data: { roles: managerRoles } },
      { path: 'movements', component: MovementsViewComponent, canActivate: [authGuard], data: { roles: specialistRoles } },
      { path: 'warehouse-documents', component: WarehouseDocumentsViewComponent, canActivate: [authGuard], data: { roles: specialistRoles } },
      { path: 'disposals', component: DisposalsViewComponent, canActivate: [authGuard], data: { roles: specialistRoles } },
      { path: 'scanner', component: BarcodeScannerViewComponent, canActivate: [authGuard], data: { roles: workerRoles } },
      { path: 'reports', component: ReportsViewComponent, canActivate: [authGuard], data: { roles: managerRoles } },
      { path: 'data-exchange', component: DataExchangeViewComponent, canActivate: [authGuard], data: { roles: managerRoles } },
      { path: 'monitoring', component: MonitoringViewComponent, canActivate: [authGuard], data: { roles: managerRoles } }
    ]
  },
  { path: '**', redirectTo: '' }
];
