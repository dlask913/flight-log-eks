import { api } from '@/boot/axios'

export const flightRecordApi = {
  listByGuest: (guestId) => api.get(`/flight-records/${guestId}`).then((res) => res.data),
  create: (record) => api.post('/flight-records', record).then((res) => res.data),
  // 서버가 연결된 사진도 함께 삭제합니다.
  remove: (flightRecordId, guestId) =>
    api.delete(`/flight-records/${flightRecordId}`, { params: { guestId } }),
}
