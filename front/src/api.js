const sessionKey = 'moire-session'
let tokens = JSON.parse(sessionStorage.getItem(sessionKey) || 'null')
let renewal

export function saveSession(value) {
  tokens = value
  if (value) sessionStorage.setItem(sessionKey, JSON.stringify(value))
  else sessionStorage.removeItem(sessionKey)
}

export function hasSession() {
  return Boolean(tokens)
}

async function request(path, { method = 'GET', body, token, signal } = {}) {
  let response
  try {
    response = await fetch(`/api${path}`, {
      method, signal,
      headers: {
        ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch (error) {
    if (error.name === 'AbortError') throw error
    throw new Error('서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.')
  }
  const payload = await response.json().catch(() => null)
  if (!response.ok || !payload?.success) {
    const error = new Error(payload?.message || `요청을 처리할 수 없습니다. (${response.status})`)
    error.status = response.status
    throw error
  }
  return payload.data
}

export async function api(path, options = {}) {
  if (options.public) return request(path, options)
  const session = tokens
  try {
    return await request(path, { ...options, token: session?.accessToken })
  } catch (error) {
    if (error.status !== 401 || !session || !tokens) throw error
    if (tokens === session) {
      renewal ??= request('/members/reissue', {
        method: 'POST', body: { refreshToken: session.refreshToken },
      }).then((next) => {
        if (tokens === session) saveSession(next)
      }).catch((failure) => {
        if ([400, 401, 403].includes(failure.status) && tokens === session) {
          saveSession(null)
          window.dispatchEvent(new Event('session-expired'))
        }
        throw failure
      }).finally(() => { renewal = undefined })
      await renewal
    }
    if (options.signal?.aborted || !tokens) throw error
    return request(path, { ...options, token: tokens.accessToken })
  }
}
