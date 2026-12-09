import { api } from '@/boot/axios'

// 도착 공항·탑승 날짜별 날씨를 한 번에 조회합니다. (한 번에 최대 50건)
export const weatherApi = {
  searchDaily: (queries) => api.post('/weather/daily/search', queries).then((res) => res.data),
}
