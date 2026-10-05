// HttpClient et RxJS permettent de réutiliser le transport backend dans plusieurs composants de page.
import {HttpClient} from '@angular/common/http';
import {Injectable} from '@angular/core';
import {Observable} from 'rxjs';

/** Corps typé accepté au niveau de la création de profil. */
export interface CreateUserRequest {firstName:string;lastName:string;phoneNumber:string;email:string;}
/** Réponse JSON du profil utilisateur. */
export interface UserProfile {id:string;firstName:string;lastName:string;phoneNumber:string;email:string;registrationDate:string;}
/** Réponse JSON du portefeuille, avec des montants entiers en XOF. */
export interface Wallet {id:string;userId:string;balance:number;currency:string;createdAt:string;}
/** Réponse JSON d’une transaction réussie. */
export interface WalletTransaction {id:string;type:'DEPOSIT'|'WITHDRAWAL';amount:number;balanceBefore:number;balanceAfter:number;createdAt:string;description:string|null;reference:string;}
/** Corps de requête pour une opération simulée. */
export interface MoneyRequest {amount:number;description:string;}

/** Adaptateur réutilisable pour les ressources REST versionnées de Koba-Pay. */
@Injectable({providedIn:'root'})
export class WalletApiService {
 private readonly baseUrl='http://localhost:8080/api/v1';
 /** Injecte le transport HTTP partagé d’Angular. */
 constructor(private readonly http:HttpClient){}
 /** Crée un profil et reçoit l’identifiant de portefeuille généré automatiquement. */
 createUser(body:CreateUserRequest):Observable<{userId:string;walletId:string}>{return this.http.post<{userId:string;walletId:string}>(this.baseUrl+'/users',body);}
 /** Récupère un profil. */
 getUser(id:string):Observable<UserProfile>{return this.http.get<UserProfile>(this.baseUrl+'/users/'+id);}
 /** Récupère le portefeuille unique du profil. */
 getWallet(userId:string):Observable<Wallet>{return this.http.get<Wallet>(this.baseUrl+'/users/'+userId+'/wallet');}
 /** Récupère les opérations réussies en commençant par les plus récentes. */
 getTransactions(walletId:string):Observable<WalletTransaction[]>{return this.http.get<WalletTransaction[]>(this.baseUrl+'/wallets/'+walletId+'/transactions');}
 /** Demande un dépôt simulé. */
 deposit(walletId:string,body:MoneyRequest):Observable<WalletTransaction>{return this.http.post<WalletTransaction>(this.baseUrl+'/wallets/'+walletId+'/deposit',body);}
 /** Demande un retrait simulé. */
 withdraw(walletId:string,body:MoneyRequest):Observable<WalletTransaction>{return this.http.post<WalletTransaction>(this.baseUrl+'/wallets/'+walletId+'/withdraw',body);}
}
