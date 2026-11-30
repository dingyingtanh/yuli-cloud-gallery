import request from '@/request'

export interface Submission {
  id: string
  name?: string
  reviewStatus: number
  reviewMessage?: string
}

interface SubmissionPage {
  code: number
  message?: string
  data?: { records: Submission[]; total: number }
}

/** 查询当前会话用户在公共图库的投稿。 */
export function getMySubmissions(current: number, pageSize: number, reviewStatus?: number) {
  return request.post<SubmissionPage>('/picture/my/submissions', { current, pageSize, reviewStatus })
}
