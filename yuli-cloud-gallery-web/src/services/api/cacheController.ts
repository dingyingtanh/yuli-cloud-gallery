// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 POST /cache/refresh */
export async function refreshCache(
  body: API.CacheRefreshRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/cache/refresh', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /cache/refresh/all */
export async function refreshAllCache(options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/cache/refresh/all', {
    method: 'POST',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /cache/refresh/key */
export async function refreshCacheByKey(
  body: API.CacheRefreshRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/cache/refresh/key', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /cache/stats */
export async function getCacheStats(options?: { [key: string]: any }) {
  return request<API.BaseResponseCacheStatsVO>('/cache/stats', {
    method: 'GET',
    ...(options || {}),
  })
}
