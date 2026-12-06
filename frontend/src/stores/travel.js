import { defineStore } from 'pinia'
const STORAGE_KEY = 'skylog-preview-v1'

function readPreview() {
  try {
    const value = JSON.parse(localStorage.getItem(STORAGE_KEY))
    if (value && Array.isArray(value.guests) && Array.isArray(value.records)) {
      const guests = value.guests.filter(
        (guest) => guest && typeof guest.id === 'string' && typeof guest.nickname === 'string',
      )
      const records = value.records.filter(
        (record) =>
          record &&
          typeof record.id === 'string' &&
          typeof record.guestId === 'string' &&
          typeof record.flightDate === 'string' &&
          typeof record.createdAt === 'string',
      )
      return {
        guests,
        records,
        activeGuestId: guests.some((guest) => guest.id === value.activeGuestId)
          ? value.activeGuestId
          : null,
      }
    }
  } catch {
    // 저장된 값이 없거나 손상된 경우 빈 미리보기로 시작합니다.
  }
  return { guests: [], records: [], activeGuestId: null }
}

export const useTravelStore = defineStore('travel', {
  state: readPreview,
  getters: {
    guest: (state) => state.guests.find((guest) => guest.id === state.activeGuestId) ?? null,
    myRecords: (state) =>
      state.records
        .filter((record) => record.guestId === state.activeGuestId)
        .sort(
          (a, b) =>
            b.flightDate.localeCompare(a.flightDate) || b.createdAt.localeCompare(a.createdAt),
        ),
  },
  actions: {
    persist(next) {
      try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(next))
      } catch {
        throw new Error('브라우저에 저장하지 못했어요. 저장 공간과 브라우저 설정을 확인해 주세요.')
      }
      this.$patch(next)
    },
    startGuest(nickname) {
      if (this.guest?.nickname === nickname) return
      if (this.guests.some((guest) => guest.nickname === nickname))
        throw new Error('이미 사용 중인 닉네임이에요. 다른 이름을 입력해 주세요.')
      const guest = { id: this.guest?.id ?? crypto.randomUUID(), nickname }
      this.persist({
        guests: this.guest
          ? this.guests.map((entry) => (entry.id === guest.id ? guest : entry))
          : [...this.guests, guest],
        records: this.records,
        activeGuestId: guest.id,
      })
    },
    saveRecord(fields) {
      if (!this.guest) throw new Error('먼저 닉네임을 입력해 주세요.')
      const record = {
        ...fields,
        id: crypto.randomUUID(),
        guestId: this.guest.id,
        createdAt: new Date().toISOString(),
      }
      this.persist({
        guests: this.guests,
        activeGuestId: this.activeGuestId,
        records: [...this.records, record],
      })
      return record
    },
  },
})
