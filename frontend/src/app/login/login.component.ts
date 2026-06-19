import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent {
  email = '';
  password = '';
  errorMessage = '';

  constructor(private router: Router) {}

  login(): void {
    if (!this.email || !this.password) {
      this.errorMessage = 'Введите email и пароль';
      return;
    }

    localStorage.setItem('isAuth', 'true');
    localStorage.setItem('userEmail', this.email);

    this.router.navigate(['/app']);
  }
}