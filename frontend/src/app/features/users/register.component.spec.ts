// Jasmine vérifie que la page d’onboarding autonome reste utilisable.
import {ComponentFixture,TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';
import {provideHttpClient} from '@angular/common/http';
import {RegisterComponent} from './register.component';
/** Tests de fumée de la page d’inscription. */
describe('RegisterComponent',()=>{
 let fixture:ComponentFixture<RegisterComponent>;
 /** Fournit les dépendances de routeur et HTTP du composant sans accès réseau. */
 beforeEach(async()=>{
  await TestBed.configureTestingModule({imports:[RegisterComponent],providers:[provideRouter([]),provideHttpClient()]}).compileComponents();
  fixture=TestBed.createComponent(RegisterComponent);fixture.detectChanges();
 });
 /** Confirme que l’action principale d’inscription est présente. */
 it('shows the create-wallet action',()=>expect(fixture.nativeElement.textContent).toContain('Créer mon portefeuille'));
});
