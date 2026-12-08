import { api } from '@/boot/axios'

export const guestApi = {
  create: (nickname) => api.post('/guest', { nickname }).then((res) => res.data),
  findByNickname: (nickname) => api.get('/guest', { params: { nickname } }).then((res) => res.data),
}
