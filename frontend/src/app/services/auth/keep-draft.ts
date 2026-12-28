import { DestroyRef, Directive, OnInit, inject, input } from '@angular/core';
import { FormGroupDirective } from '@angular/forms';
import { DraftStore } from './draft-store';

/** Puts a form's input back after a new login: `<form [formGroup]="form" appKeepDraft="proof">`. */
@Directive({ selector: 'form[formGroup][appKeepDraft]' })
export class KeepDraft implements OnInit {
  // Unique per form. Rows of a FormArray must exist before the form is displayed to be restored
  readonly appKeepDraft = input.required<string>();

  private readonly drafts = inject(DraftStore);
  private readonly formGroup = inject(FormGroupDirective);
  private readonly destroyRef = inject(DestroyRef);

  ngOnInit(): void {
    const form = this.formGroup.form;
    const draft = this.drafts.take(this.appKeepDraft());
    if (draft) {
      form.patchValue(draft);
      form.markAsDirty();
    }
    this.destroyRef.onDestroy(this.drafts.register(this.appKeepDraft(), () => form.getRawValue()));
  }
}
