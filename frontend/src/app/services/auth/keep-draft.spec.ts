import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { answerSettings, loginUrl, setUpApp, signIn } from '../../testing/auth-testing';
import { Auth } from './auth';
import { KeepDraft } from './keep-draft';

@Component({
  imports: [ReactiveFormsModule, KeepDraft],
  template: `<form [formGroup]="form" appKeepDraft="proof"><input formControlName="link" /></form>`,
})
class ProofForm {
  readonly form = new FormGroup({ link: new FormControl('') });
}

describe('Input in progress', () => {
  let leaveTo: ReturnType<typeof setUpApp>['leaveTo'];

  beforeEach(() => {
    ({ leaveTo } = setUpApp());
    signIn('APPRENTICE', ['ALTERNANT']);
  });

  function open(): ComponentFixture<ProofForm> {
    const fixture = TestBed.createComponent(ProofForm);
    fixture.detectChanges();
    return fixture;
  }

  function type(fixture: ComponentFixture<ProofForm>, text: string): void {
    const field: HTMLInputElement = fixture.nativeElement.querySelector('input');
    field.value = text;
    field.dispatchEvent(new Event('input'));
  }

  function shownIn(fixture: ComponentFixture<ProofForm>): string {
    return fixture.nativeElement.querySelector('input').value;
  }

  async function restartLogin(): Promise<void> {
    void TestBed.inject(Auth).login('/alternant/preuves');
    await answerSettings();
    await loginUrl(leaveTo);
  }

  it('comes back after the login is restarted, once', async () => {
    const before = open();
    type(before, 'https://github.com/alice/projet');
    await restartLogin();
    before.destroy();
    signIn('APPRENTICE', ['ALTERNANT']);

    const after = open();
    expect(shownIn(after)).toBe('https://github.com/alice/projet');
    expect(after.componentInstance.form.dirty).toBe(true);
    after.destroy();
    expect(shownIn(open())).toBe('');
  });

  it('is never shown to another user', async () => {
    const before = open();
    type(before, 'secret');
    await restartLogin();
    before.destroy();
    signIn('APPRENTICE', ['ALTERNANT'], {}, 'user-2');

    expect(shownIn(open())).toBe('');
  });
});
