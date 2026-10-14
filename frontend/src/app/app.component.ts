import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
/** Coquille commune qui porte la navigation et la zone d’affichage des pages. */
@Component({
  selector: 'kp-root',
  standalone: true,
  imports: [RouterLink, RouterOutlet],
  templateUrl: './app.component.html',
})
export class AppComponent {}
