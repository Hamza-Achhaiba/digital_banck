import { Routes } from '@angular/router';
import { LoginComponent } from './login/login.component';
import { DashboardComponent } from './dashboard/dashboard.component';
import { ClientsComponent } from './clients/clients.component';
import { AccountsComponent } from './accounts/accounts.component';
import { NewClientComponent } from './new-client/new-client.component';
import { NewAccountComponent } from './new-account/new-account.component';
import { ClientAccountsComponent } from './client-accounts/client-accounts.component';
import { EditClientComponent } from './edit-client/edit-client.component';
import { AdminAuditComponent } from './admin-audit/admin-audit.component';
import { AuthGuard } from './guards/auth.guard';

export const routes: Routes = [
  // Route publique
  { path: 'login', component: LoginComponent },

  // Dashboard - ADMIN uniquement
  {
    path: 'dashboard',
    component: DashboardComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ROLE_ADMIN'] }
  },

  // Routes ADMIN uniquement
  {
    path: 'clients',
    component: ClientsComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ROLE_ADMIN'] }
  },
  {
    path: 'new-client',
    component: NewClientComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ROLE_ADMIN'] }
  },
  {
    path: 'edit-client/:id',
    component: EditClientComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ROLE_ADMIN'] }
  },

  // Create account for a client (ADMIN)
  {
    path: 'clients/:id/new-account',
    component: NewAccountComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ROLE_ADMIN'] }
  },

  // Routes ADMIN et CLIENT
  {
    path: 'client-accounts/:id',
    component: ClientAccountsComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ROLE_ADMIN', 'ROLE_CLIENT'] }
  },
  {
    path: 'accounts/:accountId',
    component: AccountsComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ROLE_ADMIN', 'ROLE_CLIENT'] }
  },
  {
    path: 'accounts',
    component: AccountsComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ROLE_ADMIN', 'ROLE_CLIENT'] }
  },
  {
    path: 'admin/audit',
    component: AdminAuditComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ROLE_ADMIN'] }
  },

  // Redirections
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: '**', redirectTo: 'login' }
];
