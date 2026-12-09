import { defineStore } from 'pinia'
import { guestApi } from '@/api/guest'
import { flightRecordApi } from '@/api/flight-records'
import { photoApi } from '@/api/photos'
import { weatherApi } from '@/api/weather'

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

const WEATHER_BATCH_SIZE = 50
const weatherKey = (airportCode, date) => `${airportCode}:${date}`

// 브라우저 기준 오늘 날짜(yyyy-MM-dd)
function todayString() {
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

const byFlightDateDesc = (a, b) =>
  b.flightDate.localeCompare(a.flightDate) || b.flightRecordId - a.flightRecordId

// 비행 기록과 사진은 서비스별 DB에 있으므로 flightRecordId로 묶습니다.
function attachPhotos(records, photos) {
  const photosByRecord = new Map()
  photos.forEach((photo) => {
    const list = photosByRecord.get(photo.flightRecordId) ?? []
    list.push(photo)
    photosByRecord.set(photo.flightRecordId, list)
  })
  return records.map((record) => ({
    ...record,
    photos: photosByRecord.get(record.flightRecordId) ?? [],
  }))
}

export const useTravelStore = defineStore('travel', {
  state: () => ({ guest: readGuest(), records: [], weathers: {} }),
  getters: {
    myRecords: (state) => state.records,
    weatherOf: (state) => (record) =>
      state.weathers[weatherKey(record.arrAirportCode, record.flightDate)],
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
      const { guestId } = this.guest
      const [records, photos] = await Promise.all([
        flightRecordApi.listByGuest(guestId),
        // 사진을 불러오지 못해도 기록은 보여줍니다.
        photoApi.listByGuest(guestId).catch(() => []),
      ])
      this.records = attachPhotos(records, photos)
      this.loadWeathers(records) // 기다리지 않음: 목록을 먼저 보여주고 날씨는 나중에 채움
    },
    async saveRecord(fields) {
      if (!this.guest) throw new Error('먼저 닉네임을 입력해 주세요.')
      const record = await flightRecordApi.create({ ...fields, guestId: this.guest.guestId })
      this.records = [{ ...record, photos: [] }, ...this.records].sort(byFlightDateDesc)
      this.loadWeathers([record])
      return record
    },
    async deleteRecord(flightRecordId) {
      try {
        await flightRecordApi.remove(flightRecordId, this.guest.guestId)
      } catch (error) {
        // 이미 삭제된 기록이면 목록에서만 빼고 성공으로 처리합니다.
        if (error.code !== 'FLIGHT_RECORD_NOT_FOUND') throw error
      }
      this.records = this.records.filter((record) => record.flightRecordId !== flightRecordId)
    },
    // 날씨는 부가 정보라 실패해도 기록 표시에는 영향을 주지 않습니다.
    // 지난 날짜만, 이미 받은 조합은 다시 묻지 않습니다.
    async loadWeathers(records) {
      const today = todayString()
      const queries = new Map()
      records
        .filter((record) => record.flightDate < today)
        .forEach(({ arrAirportCode: airportCode, flightDate: date }) => {
          const key = weatherKey(airportCode, date)
          if (!(key in this.weathers)) queries.set(key, { airportCode, date })
        })
      const pending = [...queries.values()]
      for (let i = 0; i < pending.length; i += WEATHER_BATCH_SIZE) {
        try {
          const results = await weatherApi.searchDaily(pending.slice(i, i + WEATHER_BATCH_SIZE))
          results.forEach((weather) => {
            this.weathers[weatherKey(weather.airportCode, weather.date)] = weather
          })
        } catch {
          // 날씨 없이 기록만 표시합니다.
        }
      }
    },
    // 업로드한 사진을 해당 기록에 바로 붙여 목록에 표시합니다.
    async uploadPhotos(flightRecordId, files, onProgress) {
      const photos = await photoApi.upload({
        guestId: this.guest.guestId,
        flightRecordId,
        files,
        onProgress,
      })
      const record = this.records.find((entry) => entry.flightRecordId === flightRecordId)
      if (record) record.photos = photos
      return photos
    },
  },
})
