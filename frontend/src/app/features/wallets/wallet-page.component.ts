// RxJS compose les lectures associées afin que le template puisse utiliser le pipe async sans abonnements manuels.
import {AsyncPipe,DatePipe,DecimalPipe} from '@angular/common';
import {Component,inject,OnInit} from '@angular/core';
import {FormBuilder,ReactiveFormsModule,Validators} from '@angular/forms';
import {ActivatedRoute,RouterLink} from '@angular/router';
import {EMPTY,Observable,switchMap,map,catchError} from 'rxjs';
import {WalletApiService,UserProfile,Wallet,WalletTransaction} from '../../core/wallet-api.service';

/** Données rendues ensemble après la fin des requêtes de profil, portefeuille et historique. */
interface WalletViewModel {user:UserProfile;wallet:Wallet;transactions:WalletTransaction[];}

/** Le tableau de bord combine les flux de profil, solde, historique, dépôt et retrait. */
@Component({selector:'kp-wallet-page',standalone:true,imports:[AsyncPipe,DatePipe,DecimalPipe,ReactiveFormsModule,RouterLink],templateUrl:'./wallet-page.component.html'})
export class WalletPageComponent implements OnInit {
 private readonly route=inject(ActivatedRoute);
 private readonly builder=inject(FormBuilder);
 private readonly api=inject(WalletApiService);
 vm$?:Observable<WalletViewModel>;
 private userId='';
 busy=false;
 error='';
 readonly depositForm=this.operationForm();
 readonly withdrawForm=this.operationForm();

 /** Charge les données du tableau de bord à partir de l’identifiant utilisateur dans la route actuelle. */
 ngOnInit():void {
  this.userId=this.route.snapshot.paramMap.get('userId')||'';
  if(!this.userId){this.error='Le profil utilisateur demandé est introuvable.';return;}
  this.loadDashboard();
 }

 private operationForm(){
  return this.builder.nonNullable.group({
   amount:[0,[Validators.required,Validators.min(1),Validators.pattern(/^\d+$/)]],
   description:['',[Validators.maxLength(240)]]
  });
 }

 private loadDashboard():void {
  this.vm$=this.api.getUser(this.userId).pipe(
   switchMap(user=>this.api.getWallet(this.userId).pipe(
    switchMap(wallet=>this.api.getTransactions(wallet.id).pipe(
     map(transactions=>({user,wallet,transactions}))
    ))
   )),
   catchError(failure=>{this.error=failure.error?.detail||'Le tableau de bord du portefeuille n\'a pas pu être chargé.';return EMPTY;})
  );
 }

 /** Envoie une requête de simulation puis remplace le modèle de vue à partir de l’état persistant. */
 submit(kind:'deposit'|'withdraw'):void {
  if(this.busy||!this.userId)return;
  const form=kind==='deposit'?this.depositForm:this.withdrawForm;
  if(form.invalid)return;
  this.busy=true;this.error='';
  const request=form.getRawValue();
  const operation=this.api.getWallet(this.userId).pipe(
   switchMap(wallet=>kind==='deposit'?this.api.deposit(wallet.id,request):this.api.withdraw(wallet.id,request))
  );
  operation.subscribe({
   next:()=>{form.reset({amount:0,description:''});this.busy=false;this.loadDashboard();},
   error:failure=>{this.error=failure.error?.detail||'L\'opération n\'a pas pu être effectuée.';this.busy=false;}
  });
 }
}
