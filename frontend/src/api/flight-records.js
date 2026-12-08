import { api } from '@/boot/axios'

export const flightRecordApi = {
  listByGuest: (guestId) => api.get(`/flight-records/${guestId}`).then((res) => res.data),
  create: (record) => api.post('/flight-records', record).then((res) => res.data),
}
