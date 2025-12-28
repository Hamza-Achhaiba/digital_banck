import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { ClientService } from '../services/client.service';
import { AccountsService } from '../services/accounts.service';
import { Client } from '../model/client.model';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-new-account',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './new-account.component.html',
})
export class NewAccountComponent implements OnInit {
  newAccountForm!: FormGroup;
  clients: Client[] = [];
  clientIdFromRoute: number | null = null;
  loading = false;
  successMessage = '';
  errorMessage = '';

  constructor(
    private fb: FormBuilder,
    private clientService: ClientService,
    private accountsService: AccountsService,
    private router: Router,
    private route: ActivatedRoute,
    private auth: AuthService
  ) {}

  ngOnInit(): void {
    this.newAccountForm = this.fb.group({
      clientId: [null, Validators.required],
      type: ['COURANT', Validators.required],
      initialBalance: [0, [Validators.required, Validators.min(0)]],
      overdraft: [0],
      interestRate: [0]
    });

    const routeClientId = this.route.snapshot.params['id'];
    if (routeClientId) {
      this.clientIdFromRoute = +routeClientId;
      this.newAccountForm.patchValue({ clientId: this.clientIdFromRoute });
    }

    // prevent non-admins to access this page
    if (!this.auth.isAdmin()) {
      this.errorMessage = "Accès refusé : vous n'avez pas les droits pour créer des comptes";
      this.newAccountForm.disable();
      return;
    }

    // Load clients only if we don't have a preselected client
    if (!this.clientIdFromRoute) {
      this.clientService.getClients().subscribe({
        next: (data) => this.clients = data,
        error: (err) => console.error('Erreur chargement clients', err)
      });
    }

    // Toggle validators based on type
    this.newAccountForm.get('type')!.valueChanges.subscribe((val) => {
      if (val === 'COURANT') {
        this.newAccountForm.get('overdraft')!.setValidators([Validators.min(0)]);
        this.newAccountForm.get('interestRate')!.clearValidators();
      } else {
        this.newAccountForm.get('interestRate')!.setValidators([Validators.min(0)]);
        this.newAccountForm.get('overdraft')!.clearValidators();
      }
      this.newAccountForm.get('overdraft')!.updateValueAndValidity();
      this.newAccountForm.get('interestRate')!.updateValueAndValidity();
    });
  }

  onSubmit() {
    if (this.newAccountForm.invalid) {
      this.newAccountForm.markAllAsTouched();
      return;
    }

    const clientId = this.newAccountForm.value.clientId;
    const type = this.newAccountForm.value.type;
    const initialBalance = this.newAccountForm.value.initialBalance;
    const overdraft = this.newAccountForm.value.overdraft;
    const interestRate = this.newAccountForm.value.interestRate;

    const payload: any = {
      type: type,
      initialBalance: initialBalance
    };
    if (type === 'COURANT') { payload.overdraft = overdraft; }
    if (type === 'EPARGNE') { payload.interestRate = interestRate; }

    this.loading = true;
    this.errorMessage = '';
    this.successMessage = '';

    this.accountsService.createAccountForClient(clientId, payload).subscribe({
      next: (res) => {
        this.successMessage = 'Compte créé avec succès';
        // navigate back to client accounts
        setTimeout(() => {
          this.router.navigate(['/client-accounts', clientId]);
        }, 800);
      },
      error: (err) => {
        this.errorMessage = err.error?.message || err.message || 'Erreur création compte';
        this.loading = false;
      }
    });
  }

  cancel() {
    const clientId = this.newAccountForm.value.clientId;
    if (clientId) this.router.navigate(['/client-accounts', clientId]);
    else this.router.navigate(['/clients']);
  }
}
