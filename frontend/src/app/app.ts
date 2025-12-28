import { Component } from '@angular/core';
import { MainLayoutComponent } from './main-layout/main-layout.component';
import {ReactiveFormsModule} from '@angular/forms';
import {CommonModule} from '@angular/common';

@Component({
  selector: 'app-root',
  standalone: true,
  template: `
    <app-main-layout></app-main-layout>
  `,
  imports: [MainLayoutComponent, ReactiveFormsModule,CommonModule]
})
export class App {}
