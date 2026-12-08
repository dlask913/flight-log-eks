import { api } from '@/boot/axios'

// 메타데이터와 파일 순서를 맞춰 multipart로 전송합니다.
// Content-Type은 브라우저가 multipart boundary와 함께 설정합니다.
export const photoApi = {
  listByGuest: (guestId) => api.get('/photo', { params: { guestId } }).then((res) => res.data),
  upload: ({ guestId, flightRecordId, files, onProgress }) => {
    const form = new FormData()
    const metadata = {
      photos: files.map((_, index) => ({ guestId, flightRecordId, sortOrder: index })),
    }
    form.append('photoMetadata', new Blob([JSON.stringify(metadata)], { type: 'application/json' }))
    files.forEach((file) => form.append('imageFiles', file))
    return api
      .post('/photo', form, {
        timeout: 60000, // 최대 31MB 업로드
        onUploadProgress: (event) => event.total && onProgress?.(event.loaded / event.total),
      })
      .then((res) => res.data)
  },
}
