/** Vérifie que l’affichage monétaire XOF ne présente aucune fraction. */
describe('Koba-Pay XOF display rule', () => {
  it('formats XOF without fractional units', () => {
    const options = new Intl.NumberFormat('fr-FR', {
      style: 'currency',
      currency: 'XOF',
    }).resolvedOptions();
    expect(options.maximumFractionDigits).toBe(0);
  });
});
