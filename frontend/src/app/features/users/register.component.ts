// Les formulaires réactifs améliorent le retour d’information, tandis que le backend reste la source de vérité.
import {Component,inject} from '@angular/core';
import {FormBuilder,ReactiveFormsModule,Validators} from '@angular/forms';
import {Router} from '@angular/router';
import {WalletApiService} from '../../core/wallet-api.service';

/** Enregistre un utilisateur avant de rediriger vers le tableau de bord du portefeuille généré. */
@Component({selector:'kp-register',standalone:true,imports:[ReactiveFormsModule],templateUrl:'./register.component.html'})
export class RegisterComponent {
 private readonly builder=inject(FormBuilder);
 private readonly api=inject(WalletApiService);
 private readonly router=inject(Router);
 readonly form=this.builder.nonNullable.group({
  firstName:['',[Validators.required,Validators.maxLength(80)]],
  lastName:['',[Validators.required,Validators.maxLength(80)]],
  phoneNumber:['',[Validators.required,Validators.maxLength(32)]],
  email:['',[Validators.required,Validators.email,Validators.maxLength(254)]]
 });
 busy=false;
 error='';
 /** Envoie les détails valides du profil et suit l’identifiant utilisateur créé. */
 submit():void {
  if(this.form.invalid||this.busy)return;
  this.busy=true;this.error='';
  this.api.createUser(this.form.getRawValue()).subscribe({
   next:created=>this.router.navigate(['/users',created.userId]),
   error:failure=>{this.error=failure.error?.detail||'Impossible de créer le profil. Vérifiez les informations et réessayez.';this.busy=false;}
  });
 }
}
