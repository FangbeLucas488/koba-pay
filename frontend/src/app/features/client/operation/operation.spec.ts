import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { API_BASE_URL } from '@core/config/app-config';
import { Operation } from '@features/client/operation/operation';

const BASE_URL = 'http://api.test';
const NBSP = '\u00A0';

describe('Operation', () => {
  let fixture: ComponentFixture<Operation>;
  let http: HttpTestingController;

  const element = () => fixture.nativeElement as HTMLElement;
  const typeInto = (selector: string, text: string) => {
    const input = element().querySelector<HTMLInputElement>(selector)!;
    input.value = text;
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new Event('blur'));
    fixture.detectChanges();
  };

  beforeEach(async () => {
    sessionStorage.setItem(
      'kobapay.session',
      JSON.stringify({
        token: 'jwt',
        user: { id: 7, lastName: 'Koné', firstName: 'Awa', email: 'a@b.ci', phone: '+2250712345678', role: 'CLIENT', createdAt: '2026-10-01' },
      }),
    );
    await TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: API_BASE_URL, useValue: BASE_URL },
      ],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Operation);
    fixture.detectChanges();
    // The wallet of the signed-in client is requested through the "/users/:id/wallet" endpoint.
    http
      .expectOne((request) => request.url.endsWith('/users/7/wallet'))
      .flush({ id: 3, number: 'KP-48213', balance: 245000, currency: 'XOF', ownerId: 7, ownerName: 'Koné Awa', transactionCount: 6, createdAt: '2026-10-01' });
    await fixture.whenStable();
    fixture.detectChanges();
  });

  afterEach(() => {
    sessionStorage.clear();
    TestBed.resetTestingModule();
  });

  it('shows the deposit recap and computes the balance after the operation', () => {
    typeInto('#operation-amount', '50000');
    expect(element().textContent).toContain(`50${NBSP}000`);
    expect(element().textContent).toContain(`295${NBSP}000 FCFA`);
    expect(element().querySelector('h1')?.textContent).toContain('Déposer');
  });

  it('applies the 500 FCFA fee in withdrawal mode', async () => {
    fixture.componentRef.setInput('mode', 'withdrawal');
    await fixture.whenStable();
    fixture.detectChanges();
    typeInto('#operation-amount', '50000');
    expect(element().querySelector('h1')?.textContent).toContain('Retirer');
    expect(element().textContent).toContain(`50${NBSP}500 FCFA`);
    expect(element().textContent).toContain(`194${NBSP}500 FCFA`);
  });

  it('sends the selected operator, the amount and the international phone on submit', async () => {
    typeInto('#operation-amount', '25000');
    typeInto('#operation-phone', '07 00 00 00 00');
    const radios = element().querySelectorAll<HTMLInputElement>('input[type="radio"]');
    expect(radios.length).toBe(4);
    expect(radios[0].checked).toBe(true); // first operator preselected like in the mockup
    radios[1].click();
    fixture.detectChanges();

    element().querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    const request = http.expectOne((req) => req.url.endsWith('/wallets/3/deposit'));
    expect(request.request.body).toEqual({ amount: 25000, operatorCode: 'MTN_MOMO', phone: '+2250700000000' });
    request.flush({});
  });

  it('blocks a withdrawal above the available balance', async () => {
    fixture.componentRef.setInput('mode', 'withdrawal');
    await fixture.whenStable();
    fixture.detectChanges();
    typeInto('#operation-amount', '300000');
    typeInto('#operation-phone', '0700000000');

    element().querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    fixture.detectChanges();

    http.expectNone((req) => req.url.includes('/withdraw'));
    expect(element().textContent).toContain('Solde insuffisant pour ce retrait.');
  });
});
