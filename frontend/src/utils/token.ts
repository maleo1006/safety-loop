/** token 存取：只跟 localStorage 打交道的地方收口在 utils，方便以后换 cookie/sessionStorage */
const TOKEN_KEY = 'sl_token'

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token: string) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}
