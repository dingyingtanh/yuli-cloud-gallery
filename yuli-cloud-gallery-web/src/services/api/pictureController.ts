// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 POST /picture/delete */
export async function deletePicture(body: API.DeleteRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/picture/delete', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/edit */
export async function editPicture(body: API.PictureEditRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/picture/edit', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/edit/batch */
export async function editPictureByBatch(
  body: API.PictureEditByBatchRequest,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponseBoolean>('/picture/edit/batch', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /picture/get */
export async function getPictureById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getPictureByIdParams,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponsePicture>('/picture/get', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /picture/get/vo */
export async function getPictureVoById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getPictureVOByIdParams,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponsePictureVO>('/picture/get/vo', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/list/page */
export async function listPicturePage(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.listPicturePageParams,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponsePagePicture>('/picture/list/page', {
    method: 'POST',
    // 按索引传递每个标签，保留标签自身的逗号。
    paramsSerializer: { indexes: true },
    params: {
      ...params,
      pictureQueryRequest: undefined,
      ...params['pictureQueryRequest'],
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/list/page/user */
export async function listPicturePageForUser(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.listPicturePageForUserParams,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponsePagePictureVO>('/picture/list/page/user', {
    method: 'POST',
    // 按索引传递每个标签，保留标签自身的逗号。
    paramsSerializer: { indexes: true },
    params: {
      ...params,
      pictureQueryRequest: undefined,
      ...params['pictureQueryRequest'],
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/list/page/vo/cache */
export async function listPictureVoPageCache(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.listPictureVOPageCacheParams,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponsePagePictureVO>('/picture/list/page/vo/cache', {
    method: 'POST',
    // 按索引传递每个标签，保留标签自身的逗号。
    paramsSerializer: { indexes: true },
    params: {
      ...params,
      pictureQueryRequest: undefined,
      ...params['pictureQueryRequest'],
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/out_painting/create_task */
export async function createPictureOutPaintingTask(
  body: API.CreatePictureOutPaintingTaskRequest,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponseCreateOutPaintingTaskResponse>(
    '/picture/out_painting/create_task',
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      data: body,
      ...(options || {}),
    },
  )
}

/** 此处后端没有提供注释 POST /picture/out_painting/query_task */
export async function getPictureOutPaintingTask(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getPictureOutPaintingTaskParams,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponseGetOutPaintingTaskResponse>('/picture/out_painting/query_task', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/review */
export async function doPictureReview(
  body: API.PictureReviewRequest,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponseBoolean>('/picture/review', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/search/color */
export async function searchPictureByColor(
  body: API.SearchPictureByColorRequest,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponseListPictureVO>('/picture/search/color', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/search/picture */
export async function searchPictureByPicture(
  body: API.SearchPictureByPictureRequest,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponseListImageSearchResult>('/picture/search/picture', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /picture/tag_category */
export async function listPictureTagCategory(options?: { [key: string]: any }) {
  return request<API.BaseResponsePictureTagCategory>('/picture/tag_category', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/update */
export async function updatePicture(
  body: API.PictureUpdateRequest,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponseBoolean>('/picture/update', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 上传图片接口 */
export async function uploadPicture(
  params: API.PictureUploadRequest,
  file?: File,
  options?: { [key: string]: any },
) {
  // 构造 FormData
  const formData = new FormData()

  // 1. 添加文件
  if (file) {
    formData.append('file', file)
  }

  // 2. 添加其他参数（排除 undefined 和 null）
  Object.entries(params || {}).forEach(([key, value]) => {
    if (value === undefined || value === null) return
    // 数组类型需要循环 append
    if (Array.isArray(value)) {
      value.forEach((item) => formData.append(key, item))
    }
    // 对象类型需要序列化
    else if (typeof value === 'object') {
      formData.append(key, JSON.stringify(value))
    }
    // 基础类型直接 append
    else {
      formData.append(key, String(value))
    }
  })

  // 发送请求，注意 headers 不要设置 Content-Type，浏览器会自动设置 boundary
  return request<API.BaseResponsePictureVO>('/picture/upload', {
    method: 'POST',
    data: formData,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/upload/batch */
export async function uploadPictureBatch(
  body: API.PictureUploadByBatchRequest,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponseInteger>('/picture/upload/batch', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /picture/url/upload */
export async function uploadPictureByUrl(
  params: API.PictureUploadRequest,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponsePictureVO>('/picture/url/upload', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}
