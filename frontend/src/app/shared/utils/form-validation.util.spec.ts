import { FormControl } from '@angular/forms';
import { decimalDigitsValidator, notBlankValidator, validDateValidator } from './form-validation.util';

describe('Warehouse field validation', () => {
  it('rejects whitespace-only required strings', () => {
    expect(notBlankValidator()(new FormControl('   '))).toEqual({ whitespace: true });
    expect(notBlankValidator()(new FormControl('A'))).toBeNull();
  });

  it('matches database decimal precision', () => {
    const validator = decimalDigitsValidator();
    for (const value of [0, 0.01, 9999999999.99]) expect(validator(new FormControl(value))).toBeNull();
    for (const value of [0.001, 10000000000, -1]) expect(validator(new FormControl(value))).toEqual({ decimalDigits: true });
  });

  it('accepts actual calendar dates only', () => {
    const validator = validDateValidator();
    expect(validator(new FormControl('2024-02-29'))).toBeNull();
    for (const value of ['2026-02-29', '2026-04-31', '2026-13-01', '20/12/2026']) {
      expect(validator(new FormControl(value))).toEqual({ date: true });
    }
  });
});
