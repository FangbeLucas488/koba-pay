import { UserProfile, Wallet, WalletTransaction } from '../../../core/models/wallet.models';

/** Regroupe les ressources nécessaires au rendu complet du tableau de bord. */
export interface WalletDashboardViewModel {
  user: UserProfile;
  wallet: Wallet;
  transactions: WalletTransaction[];
}
