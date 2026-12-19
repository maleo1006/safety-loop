import { get, post } from '@/utils/request'
import type { LoginVO, MeVO } from '@/types/auth'

export function login(username: string, password: string) {
  return post<LoginVO>('/auth/login', { username, password })
}

export function me() {
  return get<MeVO>('/auth/me')
}

export function logout() {
  return post<void>('/auth/logout')
}
