import type { components } from '../__generated__/backend.js';
import { BaseApi } from './base-api.js';

export type LoginRequest = components['schemas']['LoginRequest'];
export type LoginResponse = components['schemas']['LoginResponse'];
export type PrincipalResponse = components['schemas']['PrincipalResponse'];

/** Backend /api/v1/auth/* calls. One method per backend endpoint. */
export class AuthApi extends BaseApi {
  login(body: LoginRequest): Promise<LoginResponse> {
    return this.post<LoginResponse>('api/v1/auth/login', { body });
  }

  async logout(): Promise<void> {
    await this.post('api/v1/auth/logout');
  }

  me(): Promise<PrincipalResponse> {
    return this.get<PrincipalResponse>('api/v1/auth/me');
  }
}
