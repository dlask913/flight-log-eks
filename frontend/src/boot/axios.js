import { defineBoot } from '#q-app'
import axios from 'axios'

// 같은 도메인의 /api 경로로 요청합니다. (배포: ALB Ingress, 로컬: devServer proxy)
const api = axios.create({ baseURL: '/api', timeout: 10000 })

const ERROR_MESSAGES = {
  GUEST_NOT_FOUND: '이 닉네임으로 남긴 기록을 찾지 못했어요. 다시 입력해 주세요.',
  FLIGHT_RECORD_NOT_FOUND: '이미 삭제되었거나 찾을 수 없는 기록이에요.',
  PHOTO_CLEANUP_FAILED:
    '사진을 정리하지 못해 기록을 삭제하지 못했어요. 잠시 후 다시 시도해 주세요.',
}

// 백엔드 오류 응답({ code, message })을 화면에 보여줄 메시지로 바꿉니다.
// 업로드 검증 오류(INVALID_UPLOAD)는 서버의 안내 문구를 그대로 사용합니다.
// 호출하는 쪽에서 분기할 수 있도록 오류 코드와 HTTP 상태를 함께 담습니다.
api.interceptors.response.use(
  (response) => response,
  (cause) => {
    const data = cause.response?.data
    const message = !cause.response
      ? '서버에 연결하지 못했어요. 잠시 후 다시 시도해 주세요.'
      : data?.code === 'INVALID_UPLOAD'
        ? data.message
        : (ERROR_MESSAGES[data?.code] ?? '요청을 처리하지 못했어요. 잠시 후 다시 시도해 주세요.')
    const error = new Error(message, { cause })
    error.code = data?.code ?? null
    error.status = cause.response?.status ?? null
    return Promise.reject(error)
  },
)

export default defineBoot(({ app }) => {
  app.config.globalProperties.$api = api
})

export { api }
