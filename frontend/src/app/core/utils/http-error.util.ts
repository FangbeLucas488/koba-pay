import { HttpErrorResponse } from '@angular/common/http';

/** Extracts a user-facing message from an API error, falling back to the given default. */
export function extractErrorMessage(error: unknown, fallbackMessage: string): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) return 'Impossible de joindre le serveur. Vérifiez votre connexion.';
    const apiMessage = (error.error as { message?: unknown } | null)?.message;
    if (typeof apiMessage === 'string' && apiMessage.length > 0) return apiMessage;
  }
  return fallbackMessage;
}
