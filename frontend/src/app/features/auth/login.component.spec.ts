/// <reference types="jasmine" />

import { HttpErrorResponse } from '@angular/common/http';
import { TestBed, ComponentFixture } from '@angular/core/testing';
import { Router } from '@angular/router';
import { throwError } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { LoginComponent } from './login.component';

describe('LoginComponent', () => {
  let fixture: ComponentFixture<LoginComponent>;
  let component: LoginComponent;
  const auth = jasmine.createSpyObj<AuthService>('AuthService', ['login']);
  const router = jasmine.createSpyObj<Router>('Router', ['navigate']);

  beforeEach(async () => {
    auth.login.and.returnValue(throwError(() => new HttpErrorResponse({
      status: 403,
      error: { message: 'Tu usuario está inactivo.' }
    })));

    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [
        { provide: AuthService, useValue: auth },
        { provide: Router, useValue: router }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(LoginComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('displays the inactive-user message returned by the API', () => {
    component.username = 'student-demo';
    component.password = 'secret';

    component.submit();
    fixture.detectChanges();

    expect(component.error).toBe('Tu usuario está inactivo.');
    expect(fixture.nativeElement.querySelector('.alert-danger').textContent)
      .toContain('Tu usuario está inactivo.');
    expect(component.loading).toBeFalse();
    expect(router.navigate).not.toHaveBeenCalled();
  });
});
