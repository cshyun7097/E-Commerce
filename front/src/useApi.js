import { useEffect, useState } from 'react'
import { api } from './api'

export function useApi(path, revision = 0, isPublic = false) {
  const [result, setResult] = useState(null)
  useEffect(() => {
    if (!path) return
    const controller = new AbortController()
    api(path, { public: isPublic, signal: controller.signal }).then((data) => {
      if (!controller.signal.aborted) setResult({ path, revision, data })
    }).catch((error) => {
      if (!controller.signal.aborted) setResult({ path, revision, error: error.message })
    })
    return () => controller.abort()
  }, [path, revision, isPublic])
  return result?.path === path && result?.revision === revision ? result : {}
}

