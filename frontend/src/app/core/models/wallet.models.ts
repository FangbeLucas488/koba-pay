/** Corps accepté par l’API lors de la création d’un profil utilisateur. */
export interface CreateUserRequest {
  firstName: string;
  lastName: string;
  phoneNumber: string;
  email: string;
}

/** Champs publics d’un profil, sans données d’authentification. */
export interface UserProfile {
  id: string;
  firstName: string;
  lastName: string;
  phoneNumber: string;
  email: string;
  registrationDate: string;
}

/** Représentation publique du portefeuille associé à un profil. */
export interface Wallet {
  id: string;
  userId: string;
  balance: number;
  currency: string;
  createdAt: string;
}

/** Mouvement enregistré dans l’historique du portefeuille. */
export interface WalletTransaction {
  id: string;
  type: 'DEPOSIT' | 'WITHDRAWAL';
  amount: number;
  balanceBefore: number;
  balanceAfter: number;
  createdAt: string;
  description: string | null;
  reference: string;
}

/** Montant et libellé transmis pour simuler un dépôt ou un retrait. */
export interface MoneyRequest {
  amount: number;
  description: string;
}

/** Identifiants des ressources créées lors d’une inscription réussie. */
export interface CreatedUserResponse {
  userId: string;
  walletId: string;
}
