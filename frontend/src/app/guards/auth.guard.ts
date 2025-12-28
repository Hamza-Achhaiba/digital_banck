import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const AuthGuard: CanActivateFn = (route, state) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  console.log('🛡️ Guard - Checking route:', state.url);
  console.log('🔑 Guard - Token exists:', !!localStorage.getItem('token'));
  console.log('🔑 Guard - Is authenticated:', authService.isAuthenticated());
  console.log('👤 Guard - Current user:', authService.getCurrentUser());

  const token = localStorage.getItem('token');

  if (!token) {
    console.log('❌ Guard - No token, redirecting to login');
    router.navigate(['/login'], {
      queryParams: { returnUrl: state.url }
    });
    return false;
  }

  const user = authService.getCurrentUser();

  if (!user) {
    console.log('❌ Guard - No user data, redirecting to login');
    router.navigate(['/login'], {
      queryParams: { returnUrl: state.url }
    });
    return false;
  }

  const requiredRoles = route.data['roles'] as string[];

  if (requiredRoles && requiredRoles.length > 0) {
    console.log('🎭 Guard - Required roles:', requiredRoles);
    console.log('🎭 Guard - User roles:', user.roles);

    const hasRole = requiredRoles.some(role => user.roles.includes(role));

    if (!hasRole) {
      console.log('❌ Guard - Access denied (insufficient permissions)');
      router.navigate(['/login']);
      return false;
    }
  }

  console.log('✅ Guard - Access granted');
  return true;
};
