// Le shell racine gère la marque partagée pendant que les routes sélectionnent une page de fonctionnalité.
import {Component} from '@angular/core';
import {RouterLink,RouterOutlet} from '@angular/router';
/** Héberge la navigation et la fonctionnalité autonome active. */
@Component({selector:'kp-root',standalone:true,imports:[RouterLink,RouterOutlet],template:'<header class="bg-ink text-white shadow"><div class="mx-auto flex max-w-6xl justify-between px-5 py-4"><a routerLink="/register" class="text-xl font-bold">koba<span class="text-teal-300">pay</span></a><a routerLink="/register" class="rounded border border-white/30 px-4 py-2">Créer un portefeuille</a></div></header><main class="mx-auto max-w-6xl px-5 py-8"><router-outlet /></main>'})
export class AppComponent {}
