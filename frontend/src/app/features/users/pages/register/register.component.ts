import { Component, inject } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { Router } from '@angular/router';
import { WalletApiService } from '../../../../core/api/wallet-api.service';

/** Présente le formulaire d’inscription et prépare les données du futur accès sécurisé. */
@Component({
  selector: 'kp-register',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './register.component.html',
})
export class RegisterComponent {
  private readonly builder = inject(FormBuilder);
  private readonly api = inject(WalletApiService);
  private readonly router = inject(Router);

  /** Vérifie que les deux valeurs de mot de passe saisies sont identiques. */
  private readonly passwordMatchValidator: ValidatorFn = (
    control: AbstractControl,
  ): ValidationErrors | null => {
    const password = control.get('password')?.value;
    const confirmation = control.get('passwordConfirmation')?.value;
    return password === confirmation ? null : { passwordMismatch: true };
  };

  /** Les mots de passe sont validés dans l’interface, mais exclus de l’API actuelle. */
  readonly form = this.builder.nonNullable.group(
    {
      firstName: ['', [Validators.required, Validators.maxLength(80)]],
      lastName: ['', [Validators.required, Validators.maxLength(80)]],
      phoneNumber: ['', [Validators.required, Validators.maxLength(32)]],
      email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
      password: ['', [Validators.required, Validators.minLength(8)]],
      passwordConfirmation: ['', [Validators.required]],
    },
    { validators: this.passwordMatchValidator },
  );

  busy = false;
  error = '';

  /** Soumet uniquement les champs acceptés par l’API et ouvre le portefeuille créé. */
  submit(): void {
    if (this.form.invalid || this.busy) {
      return;
    }

    this.busy = true;
    this.error = '';
    const { firstName, lastName, phoneNumber, email } = this.form.getRawValue();

    this.api.createUser({ firstName, lastName, phoneNumber, email }).subscribe({
      next: (created) => this.router.navigate(['/users', created.userId]),
      error: (failure) => {
        this.error =
          failure.error?.detail ||
          'Impossible de créer le profil. Vérifiez les informations et réessayez.';
        this.busy = false;
      },
    });
  }
}
