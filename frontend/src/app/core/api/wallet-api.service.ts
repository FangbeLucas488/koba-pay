import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CreateUserRequest,
  CreatedUserResponse,
  MoneyRequest,
  UserProfile,
  Wallet,
  WalletTransaction,
} from '../models/wallet.models';

/** Centralise les appels HTTP partagés par les écrans utilisateur et portefeuille. */
@Injectable({ providedIn: 'root' })
export class WalletApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = 'http://localhost:8080/api/v1';

  /** Crée un profil et son portefeuille initial auprès de l’API. */
  createUser(body: CreateUserRequest): Observable<CreatedUserResponse> {
    return this.http.post<CreatedUserResponse>(`${this.baseUrl}/users`, body);
  }

  /** Charge les informations publiques d’un profil. */
  getUser(id: string): Observable<UserProfile> {
    return this.http.get<UserProfile>(`${this.baseUrl}/users/${id}`);
  }

  /** Charge le portefeuille associé à un profil. */
  getWallet(userId: string): Observable<Wallet> {
    return this.http.get<Wallet>(`${this.baseUrl}/users/${userId}/wallet`);
  }

  /** Récupère l’historique d’un portefeuille. */
  getTransactions(walletId: string): Observable<WalletTransaction[]> {
    return this.http.get<WalletTransaction[]>(`${this.baseUrl}/wallets/${walletId}/transactions`);
  }

  /** Envoie une demande de dépôt simulé. */
  deposit(walletId: string, body: MoneyRequest): Observable<WalletTransaction> {
    return this.http.post<WalletTransaction>(`${this.baseUrl}/wallets/${walletId}/deposit`, body);
  }

  /** Envoie une demande de retrait simulé. */
  withdraw(walletId: string, body: MoneyRequest): Observable<WalletTransaction> {
    return this.http.post<WalletTransaction>(`${this.baseUrl}/wallets/${walletId}/withdraw`, body);
  }
}
