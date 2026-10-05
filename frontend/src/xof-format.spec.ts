// Jasmine vérifie que le formatage XOF utilise l’échelle monétaire sans décimales requise.
describe('Koba-Pay XOF display rule', () => {
  it('formats XOF without fractional units', () => {
    const options = new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'XOF' }).resolvedOptions();
    expect(options.maximumFractionDigits).toBe(0);
  });
});
