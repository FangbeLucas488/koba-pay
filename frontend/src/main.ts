// Angular démarre depuis une racine autonome avec le transport partagé et les routes de fonctionnalité.
import {bootstrapApplication} from '@angular/platform-browser';
import {provideHttpClient} from '@angular/common/http';
import {provideRouter} from '@angular/router';
import {AppComponent} from './app/app.component';
import {routes} from './app/app.routes';
bootstrapApplication(AppComponent,{providers:[provideHttpClient(),provideRouter(routes)]})
 .catch(error=>console.error(error));
