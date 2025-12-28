import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { CommonModule } from '@angular/common';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent implements OnInit {
  loginForm: FormGroup;
  errorMessage: string = '';
  loading: boolean = false;
  returnUrl: string = '';

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router,
    private route: ActivatedRoute
  ) {
    this.loginForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]]
    });
  }

  ngOnInit(): void {

    if (this.authService.isAuthenticated()) {
      const user = this.authService.getCurrentUser();
      if (user?.roles.includes('ROLE_ADMIN')) {
        this.router.navigate(['/dashboard']);
      } else {
        this.router.navigate(['/client-accounts', user?.clientId]);
      }
      return;
    }

    this.returnUrl = this.route.snapshot.queryParams['returnUrl'] || '';
    console.log('🎯 Login - returnUrl:', this.returnUrl);
  }

  onSubmit(): void {
    if (this.loginForm.invalid) {
      return;
    }

    this.loading = true;
    this.errorMessage = '';

    this.authService.login(this.loginForm.value).subscribe({
      next: (response) => {
        console.log('✅ Login réussi:', response);

        setTimeout(() => {
          if (this.returnUrl) {
            console.log('🎯 Redirecting to returnUrl:', this.returnUrl);
            this.router.navigateByUrl(this.returnUrl);
          } else {
            if (response.roles.includes('ROLE_ADMIN')) {
              console.log('🎯 Redirecting to dashboard (ADMIN)');
              this.router.navigate(['/dashboard']);
            } else if (response.roles.includes('ROLE_CLIENT')) {
              console.log('🎯 Redirecting to client accounts (CLIENT)');
              this.router.navigate(['/client-accounts', response.clientId]);
            }
          }
          this.loading = false;
        }, 100);
      },
      error: (err) => {
        console.error('❌ Erreur login:', err);
        this.errorMessage = 'Email ou mot de passe incorrect';
        this.loading = false;
      }
    });
  }
} 

