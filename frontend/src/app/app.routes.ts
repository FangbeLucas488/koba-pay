// Les routes de fonctionnalité séparent l’onboarding utilisateur de la gestion du portefeuille.
import {Routes} from '@angular/router';
import {RegisterComponent} from './features/users/register.component';
import {WalletPageComponent} from './features/wallets/wallet-page.component';
export const routes:Routes=[
 {path:'',pathMatch:'full',redirectTo:'register'},
 {path:'register',component:RegisterComponent},
 {path:'users/:userId',component:WalletPageComponent},
 {path:'**',redirectTo:'register'}
];
