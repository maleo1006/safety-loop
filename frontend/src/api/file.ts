import { get, post } from '@/utils/request'
import type { FileVO } from '@/types/hazard'

/** 上传图片：先传后引用——业务表单只提交 fileId（docs/04 §2.4） */
export function uploadImage(file: File) {
  const form = new FormData()
  form.append('file', file)
  return post<FileVO>('/files/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

/** 换预签名 URL（1 小时有效，过期重调） */
export function presignFile(fileId: string) {
  return get<FileVO>(`/files/${fileId}`)
}
