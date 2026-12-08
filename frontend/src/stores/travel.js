import { defineStore } from 'pinia'
import { guestApi } from '@/api/guest'
import { flightRecordApi } from '@/api/flight-records'
import { photoApi } from '@/api/photos'

// 서버가 발급한 게스트만 브라우저에 기억합니다. 기록은 서버에서 조회합니다.
const GUEST_KEY = 'skylog-guest-v1'

function readGuest() {
  try {
    const value = JSON.parse(localStorage.getItem(GUEST_KEY))
    if (value && Number.isInteger(value.guestId) && typeof value.nickname === 'string') return value
  } catch {
    // 저장된 값이 없거나 손상된 경우 새로 시작합니다.
  }
  return null
}

const byFlightDateDesc = (a, b) =>
  b.flightDate.localeCompare(a.flightDate) || b.flightRecordId - a.flightRecordId

export const useTravelStore = defineStore('travel', {
  state: () => ({ guest: readGuest(), records: [] }),
  getters: {
    myRecords: (state) => state.records,
  },
  actions: {
    setGuest(guest) {
      try {
        if (guest) localStorage.setItem(GUEST_KEY, JSON.stringify(guest))
        else localStorage.removeItem(GUEST_KEY)
      } catch {
        // 저장하지 못해도 이번 방문 동안은 사용할 수 있습니다.
      }
      this.guest = guest
      this.records = []
    },
    // 새 닉네임이면 게스트를 만들고 'created', 이미 있는 닉네임이면 'duplicate'를 반환합니다.
    async startGuest(nickname) {
      if (this.guest?.nickname === nickname) return 'created'
      try {
        this.setGuest(await guestApi.create(nickname))
        return 'created'
      } catch (error) {
        if (error.code === 'DUPLICATE_NICKNAME') return 'duplicate'
        throw error
      }
    },
    // 이미 있는 닉네임의 게스트로 이어서 사용합니다. (본인 확인 없음, 게스트 모드)
    async resumeGuest(nickname) {
      this.setGuest(await guestApi.findByNickname(nickname))
    },
    leave() {
      this.setGuest(null)
    },
    async loadRecords() {
      if (!this.guest) return
      this.records = await flightRecordApi.listByGuest(this.guest.guestId)
    },
    async saveRecord(fields) {
      if (!this.guest) throw new Error('먼저 닉네임을 입력해 주세요.')
      const record = await flightRecordApi.create({ ...fields, guestId: this.guest.guestId })
      this.records = [record, ...this.records].sort(byFlightDateDesc)
      return record
    },
    uploadPhotos(flightRecordId, files, onProgress) {
      return photoApi.upload({ guestId: this.guest.guestId, flightRecordId, files, onProgress })
    },
  },
})
