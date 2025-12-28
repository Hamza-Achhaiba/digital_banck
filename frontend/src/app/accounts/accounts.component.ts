import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { AccountsService } from '../services/accounts.service';
import { AuthService } from '../services/auth.service';
import { Observable, catchError, throwError } from 'rxjs';
import { AccountDetails } from '../model/account.model';

@Component({
  selector: 'app-accounts',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './accounts.component.html',
})
export class AccountsComponent implements OnInit {
  accountFormGroup!: FormGroup;
  operationsFormGroup!: FormGroup;
  currentPage: number = 0;
  pageSize: number = 5;
  accountObservable!: Observable<AccountDetails>;
  errorMessage!: string;
  successMessage!: string;
  showErrorModal: boolean = false;
  errorModalMessage: string = '';

  constructor(
    private fb: FormBuilder,
    private accountsService: AccountsService,
    private route: ActivatedRoute,
    public authService: AuthService
  ) {}

  ngOnInit(): void {
    // Formulaire de recherche
    this.accountFormGroup = this.fb.group({
      accountId: ['', Validators.required]
    });

    // Formulaire des opérations
    this.operationsFormGroup = this.fb.group({
      operationType: ['DEBIT', Validators.required],
      amount: [0, [Validators.required, Validators.min(1)]],
      description: ['', Validators.required],
      accountDestination: ['']
    });

    // Récupérer l'ID depuis l'URL (si présent)
    const accountId = this.route.snapshot.params['accountId'];

    if (accountId) {
      console.log('✅ Account ID détecté dans l\'URL:', accountId);
      // Pré-remplir le champ et charger automatiquement
      this.accountFormGroup.patchValue({ accountId: accountId });
      this.handleSearchAccount();
    }
  }

  handleSearchAccount() {
    const accountId = this.accountFormGroup.value.accountId;
    this.errorMessage = '';

    this.accountObservable = this.accountsService
      .getAccount(accountId, this.currentPage, this.pageSize)
      .pipe(
        catchError((err) => {
          this.errorMessage = err.error?.message || 'Compte introuvable';
          return throwError(() => err);
        })
      );
  }

  gotoPage(page: number) {
    this.currentPage = page;
    this.handleSearchAccount();
  }

  handleAccountOperation() {
    const accountId = this.accountFormGroup.value.accountId;
    const operationType = this.operationsFormGroup.value.operationType;
    const amount = this.operationsFormGroup.value.amount;
    const description = this.operationsFormGroup.value.description;
    const accountDestination = this.operationsFormGroup.value.accountDestination;

    const handleError = (err: any) => {
      const serverMsg = typeof err.error === 'string' ? err.error : err.error?.message;
      this.errorMessage = serverMsg || err.message || 'Erreur lors de l\'opération';
      this.successMessage = '';
    };

    const handleSuccess = (msg: string) => {
      this.successMessage = msg;
      this.errorMessage = '';
      this.operationsFormGroup.reset({ operationType: 'DEBIT' });
      this.handleSearchAccount();
    };

    if (operationType === 'DEBIT') {
      this.accountsService.debit(accountId, amount, description).subscribe({
        next: () => handleSuccess('Débit effectué avec succès'),
        error: handleError
      });
    } else if (operationType === 'CREDIT') {
      this.accountsService.credit(accountId, amount, description).subscribe({
        next: () => handleSuccess('Crédit effectué avec succès'),
        error: handleError
      });
    } else if (operationType === 'TRANSFER') {
      if (!accountDestination) {
        this.errorMessage = 'Veuillez saisir le compte de destination';
        return;
      }
      this.accountsService.transfer(accountId, accountDestination, amount).subscribe({
        next: () => handleSuccess('Virement effectué avec succès'),
        error: (err) => {
          const serverMsg = typeof err.error === 'string' ? err.error : err.error?.message || err.message;
          this.errorModalMessage = serverMsg || 'Erreur lors du virement';
          this.showErrorModal = true;
        }
      });
    }
  }

  activateAccount(accountId: string) {
    this.accountsService.activateAccount(accountId).subscribe({
      next: () => {
        this.successMessage = 'Compte activé avec succès';
        this.errorMessage = '';
        this.handleSearchAccount();
      },
      error: err => { this.errorMessage = err.error?.message || err.message; }
    });
  }

  suspendAccount(accountId: string) {
    this.accountsService.suspendAccount(accountId).subscribe({
      next: () => {
        this.successMessage = 'Compte suspendu avec succès';
        this.errorMessage = '';
        this.handleSearchAccount();
      },
      error: err => { this.errorMessage = err.error?.message || err.message; }
    });
  }

  closeErrorModal() {
    this.showErrorModal = false;
    this.errorModalMessage = '';
  }
}
