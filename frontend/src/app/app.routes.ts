import {Routes} from '@angular/router';
import { RegisterComponent } from './features/users/pages/register/register.component';
import { WalletDashboardComponent } from './features/wallets/pages/wallet-dashboard/wallet-dashboard.component';

/** Déclare les pages publiques et le parcours d’accès au portefeuille utilisateur. */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'register' },
  { path: 'register', component: RegisterComponent },
  { path: 'users/:userId', component: WalletDashboardComponent },
  { path: '**', redirectTo: 'register' },
];
