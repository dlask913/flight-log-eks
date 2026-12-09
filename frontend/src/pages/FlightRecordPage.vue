<template>
  <q-page class="record-page page-shell">
    <header class="record-heading">
      <div>
        <div class="eyebrow">MY FLIGHT JOURNAL</div>
        <h1>또 하나의 비행, 새로운 이야기.</h1>
        <p>{{ travel.guest?.nickname }}님, 기억하고 싶은 비행의 순간을 남겨보세요.</p>
      </div>
      <div class="record-count">
        <q-icon name="flight_takeoff" /><span
          >나의 비행 <strong>{{ travel.myRecords.length }}</strong></span
        >
      </div>
    </header>
    <div class="record-grid">
      <q-form ref="recordForm" class="record-form" @submit="submitRecord">
        <section class="form-card">
          <div class="card-heading">
            <span class="section-icon"><q-icon name="flight_takeoff" /></span>
            <div>
              <h2>탑승 정보</h2>
              <p>어떤 비행이었나요?</p>
            </div>
            <span class="required-note">* 필수 입력</span>
          </div>
          <div class="form-fields">
            <div class="field-row">
              <q-select
                v-model="form.airlineCode"
                outlined
                :options="airlines"
                emit-value
                map-options
                label="항공사 *"
                :rules="[(v) => Boolean(v) || '항공사를 선택해 주세요.']"
                lazy-rules
              />
              <q-input
                v-model="form.flightNumber"
                outlined
                label="편명 *"
                placeholder="예: KE703"
                maxlength="8"
                :rules="flightNumberRules"
                lazy-rules
                @update:model-value="normalizeFlightNumber"
                ><template #prepend><q-icon name="confirmation_number" size="20px" /></template
              ></q-input>
            </div>
            <div class="airport-row">
              <AirportSelect
                v-model="form.depAirportCode"
                label="출발 공항 *"
                icon="flight_takeoff"
                :rules="departureRules"
              />
              <q-btn
                flat
                round
                icon="swap_horiz"
                class="swap-button"
                aria-label="출발 공항과 도착 공항 바꾸기"
                @click="swapAirports"
                ><q-tooltip>출발·도착 바꾸기</q-tooltip></q-btn
              >
              <AirportSelect
                v-model="form.arrAirportCode"
                label="도착 공항 *"
                icon="flight_land"
                :rules="arrivalRules"
              />
            </div>
            <q-input
              v-model="form.flightDate"
              outlined
              type="date"
              label="탑승 날짜 *"
              stack-label
              :max="today"
              min="1900-01-01"
              :rules="dateRules"
              lazy-rules
              class="date-input"
            />
            <fieldset class="seat-fieldset">
              <legend>좌석 등급 <span class="required-mark">*</span></legend>
              <div class="seat-options">
                <button
                  v-for="seat in seatClasses"
                  :key="seat.value"
                  type="button"
                  class="seat-option"
                  :class="{ selected: form.seatClass === seat.value }"
                  :aria-pressed="form.seatClass === seat.value"
                  @click="form.seatClass = seat.value"
                >
                  <q-icon :name="seat.icon" size="24px" /><span
                    ><strong>{{ seat.label }}</strong
                    ><small>{{ seat.english }}</small></span
                  ><q-icon
                    v-if="form.seatClass === seat.value"
                    name="check_circle"
                    size="18px"
                    class="seat-check"
                  />
                </button>
              </div>
            </fieldset>
          </div>
        </section>
        <section class="form-card story-card">
          <div class="card-heading">
            <span class="section-icon"><q-icon name="edit_note" /></span>
            <div>
              <h2>비행의 한 장면</h2>
              <p>창밖의 풍경도, 맛있었던 기내식도 좋아요.</p>
            </div>
            <span class="optional-tag">선택</span>
          </div>
          <q-input
            v-model="form.comment"
            outlined
            type="textarea"
            aria-label="탑승 후기"
            placeholder="이 비행은 어떤 기억으로 남았나요?"
            maxlength="500"
            counter
            :rows="4"
          />
        </section>
        <section class="form-card photo-card">
          <div class="card-heading">
            <span class="section-icon"><q-icon name="photo_camera" /></span>
            <div>
              <h2>그날의 사진</h2>
              <p>JPEG·PNG, 한 장 10MB 이하로 최대 3장까지 올릴 수 있어요.</p>
            </div>
            <span class="optional-tag">선택</span>
          </div>
          <q-file
            v-model="photos"
            outlined
            multiple
            append
            accept=".jpg,.jpeg,.png,image/jpeg,image/png"
            :max-files="MAX_PHOTOS"
            :max-file-size="MAX_PHOTO_BYTES"
            :max-total-size="MAX_TOTAL_BYTES"
            label="사진 선택"
            aria-label="사진 선택"
            :error="Boolean(photoError)"
            :error-message="photoError"
            @rejected="onPhotoRejected"
            @update:model-value="photoError = ''"
          >
            <template #prepend><q-icon name="add_photo_alternate" /></template>
          </q-file>
          <div v-if="photoPreviews.length" class="photo-previews">
            <figure v-for="(url, index) in photoPreviews" :key="url">
              <img :src="url" :alt="`선택한 사진 ${index + 1}`" />
              <q-btn
                round
                dense
                unelevated
                size="sm"
                icon="close"
                class="photo-remove"
                aria-label="사진 빼기"
                @click="removePhoto(index)"
              />
            </figure>
          </div>
        </section>
        <q-banner v-if="saveError" rounded class="error-banner" role="alert"
          ><template #avatar><q-icon name="error_outline" /></template>{{ saveError }}</q-banner
        >
        <div class="form-actions">
          <p><q-icon name="lock_outline" size="16px" /> 나만의 여행 기록으로 간직해요.</p>
          <q-btn
            type="submit"
            unelevated
            color="primary"
            no-caps
            icon="check"
            label="비행 기록 남기기"
            class="primary-action"
            :loading="saving"
          />
        </div>
        <q-linear-progress
          v-if="uploadProgress !== null"
          :value="uploadProgress"
          rounded
          size="6px"
          color="primary"
          aria-label="사진 업로드 진행률"
        />
      </q-form>
      <aside class="record-sidebar">
        <div class="preview-label">
          <q-icon name="confirmation_number" size="18px" /><span>나의 탑승권</span
          ><span class="preview-tag">미리보기</span>
        </div>
        <BoardingPass :record="form" :nickname="travel.guest?.nickname ?? ''" />
        <div class="writing-tip">
          <span class="tip-icon"><q-icon name="lightbulb_outline" size="22px" /></span>
          <div>
            <h3>기억이 선명할 때 남겨보세요</h3>
            <p>
              짧은 한 줄도 좋아요.<br />다음 여행을 기다리는 동안,<br />지난 비행은 좋은 추억이 될
              거예요.
            </p>
          </div>
        </div>
      </aside>
    </div>
    <q-banner v-if="listError" rounded class="error-banner q-mt-lg" role="alert"
      ><template #avatar><q-icon name="error_outline" /></template>{{ listError }}</q-banner
    >
    <section
      v-if="travel.myRecords.length"
      id="my-records"
      class="saved-records"
      aria-labelledby="saved-title"
    >
      <div class="saved-heading">
        <h2 id="saved-title">
          차곡차곡, 나의 비행 <span>{{ travel.myRecords.length }}</span>
        </h2>
        <span>탑승 날짜 최신순</span>
      </div>
      <div class="saved-list">
        <article
          v-for="record in travel.myRecords"
          :key="record.flightRecordId"
          class="saved-record"
        >
          <span class="saved-icon"><q-icon name="flight_takeoff" /></span>
          <div class="saved-route">
            <strong>{{ record.depAirportCode }} <span>—</span> {{ record.arrAirportCode }}</strong>
            <span
              v-if="travel.weatherOf(record)?.available"
              class="saved-weather"
              role="img"
              title="도착지 날씨"
              :aria-label="weatherLabel(travel.weatherOf(record))"
            >
              <q-icon :name="weatherIcon(travel.weatherOf(record).condition)" />
              {{ travel.weatherOf(record).label ?? '' }}
              {{ Math.round(travel.weatherOf(record).temperatureMax) }}° /
              {{ Math.round(travel.weatherOf(record).temperatureMin) }}°
            </span>
            <span
              >{{ airportCity(record.depAirportCode) }} ·
              {{ airportCity(record.arrAirportCode) }}</span
            >
          </div>
          <div class="saved-meta">
            <strong>{{ record.flightDate.replaceAll('-', '.') }}</strong>
            <span>{{ record.flightNumber }} · {{ seatLabel(record.seatClass) }}</span>
          </div>
          <p v-if="record.comment" class="saved-comment">{{ record.comment }}</p>
          <div v-if="record.photos?.length" class="saved-photos">
            <a
              v-for="photo in record.photos"
              :key="photo.photoId"
              :href="photo.imageUrl"
              target="_blank"
              rel="noopener"
              aria-label="원본 사진 새 탭에서 보기"
            >
              <img
                :src="photo.thumbnailUrl ?? photo.imageUrl"
                :alt="`${record.depAirportCode}–${record.arrAirportCode} 사진 ${photo.sortOrder + 1}`"
                loading="lazy"
              />
            </a>
          </div>
          <div class="saved-actions">
            <q-btn
              flat
              dense
              no-caps
              size="sm"
              icon="delete_outline"
              label="삭제"
              :aria-label="`${record.depAirportCode}–${record.arrAirportCode} ${record.flightDate} 기록 삭제`"
              @click="askDelete(record)"
            />
          </div>
        </article>
      </div>
      <p v-if="hasWeather" class="weather-credit">
        날씨 데이터
        <a href="https://open-meteo.com/" target="_blank" rel="noopener">Open-Meteo.com</a> (CC BY
        4.0)
      </p>
    </section>
    <q-dialog v-model="showSuccess" aria-labelledby="success-title">
      <q-card class="success-card"
        ><div class="success-icon"><q-icon name="check" size="30px" /></div>
        <h2 id="success-title">비행의 한 페이지가 완성됐어요!</h2>
        <p>나의 비행 기록에 저장했어요.</p>
        <p v-if="photoResult" class="photo-result" :class="{ failed: photoResult.failed }">
          {{ photoResult.message }}
        </p>
        <div class="success-route">
          {{ savedRecord?.depAirportCode }} <q-icon name="flight_takeoff" />
          {{ savedRecord?.arrAirportCode }}
        </div>
        <q-btn
          unelevated
          color="primary"
          no-caps
          class="full-width primary-action"
          label="내 기록 확인하기"
          @click="viewRecords" /><q-btn
          flat
          color="primary"
          no-caps
          class="full-width q-mt-sm"
          label="다른 비행도 기록하기"
          @click="showSuccess = false"
      /></q-card>
    </q-dialog>
    <q-dialog v-model="showDelete" :persistent="deleting" aria-labelledby="delete-title">
      <q-card class="success-card"
        ><div class="success-icon delete-icon"><q-icon name="delete_outline" size="30px" /></div>
        <h2 id="delete-title">이 비행 기록을 삭제할까요?</h2>
        <p class="delete-summary">
          {{ deleteTarget?.depAirportCode }} → {{ deleteTarget?.arrAirportCode }} ·
          {{ deleteTarget?.flightDate.replaceAll('-', '.') }}
        </p>
        <p v-if="deleteTarget?.photos?.length">
          연결된 사진 {{ deleteTarget.photos.length }}장도 함께 삭제돼요.
        </p>
        <p>삭제한 기록은 되돌릴 수 없어요.</p>
        <p v-if="deleteError" class="photo-result failed" role="alert">{{ deleteError }}</p>
        <q-btn
          unelevated
          color="negative"
          no-caps
          class="full-width primary-action q-mt-lg"
          label="삭제"
          :loading="deleting"
          @click="confirmDelete" /><q-btn
          flat
          color="primary"
          no-caps
          class="full-width q-mt-sm"
          label="취소"
          :disable="deleting"
          @click="showDelete = false"
      /></q-card>
    </q-dialog>
  </q-page>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import AirportSelect from '@/components/AirportSelect.vue'
import BoardingPass from '@/components/BoardingPass.vue'
import { airlines, airportCity, seatClasses, seatLabel } from '@/data/flight-catalog'
import { useTravelStore } from '@/stores/travel'

const travel = useTravelStore()
const WEATHER_ICONS = {
  CLEAR: 'wb_sunny',
  PARTLY_CLOUDY: 'wb_cloudy',
  CLOUDY: 'cloud',
  FOG: 'blur_on',
  DRIZZLE: 'grain',
  RAIN: 'umbrella',
  SNOW: 'ac_unit',
  THUNDERSTORM: 'thunderstorm',
}
const weatherIcon = (condition) => WEATHER_ICONS[condition] ?? 'cloud'
// 화면 읽기 프로그램용 문장: "도착지 날씨, 흐림, 최고 17도, 최저 8도"
const weatherLabel = (weather) =>
  [
    '도착지 날씨',
    weather.label,
    `최고 ${Math.round(weather.temperatureMax)}도`,
    `최저 ${Math.round(weather.temperatureMin)}도`,
  ]
    .filter(Boolean)
    .join(', ')
const hasWeather = computed(() =>
  travel.myRecords.some((record) => travel.weatherOf(record)?.available),
)
const recordForm = ref(null)
const form = reactive(emptyForm())
const saveError = ref('')
const listError = ref('')
const saving = ref(false)
const showSuccess = ref(false)
const savedRecord = ref(null)
// 사진 제한은 media-service 설정과 같습니다. (최종 검증은 서버에서 이미지 내용으로 다시 수행)
const MAX_PHOTOS = 3
const MAX_PHOTO_BYTES = 10 * 1024 * 1024
const MAX_TOTAL_BYTES = 31 * 1024 * 1024
const photos = ref([])
const photoPreviews = ref([])
const photoError = ref('')
const photoResult = ref(null)
const uploadProgress = ref(null)
const now = new Date()
const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
const departureRules = [
  (v) => Boolean(v) || '출발 공항을 선택해 주세요.',
  (v) => !v || v !== form.arrAirportCode || '출발·도착 공항은 달라야 해요.',
]
const arrivalRules = [
  (v) => Boolean(v) || '도착 공항을 선택해 주세요.',
  (v) => !v || v !== form.depAirportCode || '출발·도착 공항은 달라야 해요.',
]
const flightNumberRules = [
  (v) => Boolean(v) || '편명을 입력해 주세요.',
  (v) => /^[A-Z0-9]{2}\d{1,4}[A-Z]?$/.test(v) || '항공사 코드와 숫자로 입력해 주세요. 예: KE703',
  (v) =>
    !form.airlineCode ||
    v.startsWith(form.airlineCode) ||
    `선택한 항공사의 코드 ${form.airlineCode}로 시작해 주세요.`,
]
const dateRules = [
  (v) => Boolean(v) || '탑승 날짜를 선택해 주세요.',
  (v) =>
    (/^\d{4}-\d{2}-\d{2}$/.test(v) && v >= '1900-01-01' && v <= today) ||
    '오늘까지의 올바른 탑승 날짜를 입력해 주세요.',
]

function emptyForm() {
  return {
    airlineCode: null,
    flightNumber: '',
    depAirportCode: null,
    arrAirportCode: null,
    flightDate: '',
    seatClass: 'ECONOMY',
    comment: '',
  }
}
function normalizeFlightNumber(value) {
  form.flightNumber = value.toUpperCase().replace(/\s/g, '')
}
function swapAirports() {
  ;[form.depAirportCode, form.arrAirportCode] = [form.arrAirportCode, form.depAirportCode]
}
const REJECT_MESSAGES = {
  accept: 'JPEG 또는 PNG 사진만 올릴 수 있어요.',
  'max-file-size': '사진 한 장은 10MB 이하여야 해요.',
  'max-total-size': '사진 전체 크기는 31MB 이하여야 해요.',
  'max-files': '사진은 최대 3장까지 올릴 수 있어요.',
}
function onPhotoRejected(entries) {
  photoError.value = REJECT_MESSAGES[entries[0]?.failedPropValidation] ?? '올릴 수 없는 사진이에요.'
}
function removePhoto(index) {
  photos.value = photos.value.filter((_, i) => i !== index)
}
function revokePreviews() {
  photoPreviews.value.forEach((url) => URL.revokeObjectURL(url))
}
watch(photos, (files) => {
  revokePreviews()
  photoPreviews.value = (files ?? []).map((file) => URL.createObjectURL(file))
})
onBeforeUnmount(revokePreviews)

async function uploadSelectedPhotos(flightRecordId) {
  const files = photos.value ?? []
  if (!files.length) return null
  uploadProgress.value = 0
  try {
    await travel.uploadPhotos(flightRecordId, files, (progress) => {
      uploadProgress.value = progress
    })
    return { failed: false, message: `사진 ${files.length}장도 함께 저장했어요.` }
  } catch (cause) {
    // 기록은 이미 저장되었으므로 사진 실패만 알립니다.
    return { failed: true, message: `기록은 저장했지만 사진을 올리지 못했어요. ${cause.message}` }
  } finally {
    uploadProgress.value = null
  }
}
async function submitRecord() {
  if (saving.value) return
  saving.value = true
  saveError.value = ''
  try {
    savedRecord.value = await travel.saveRecord({ ...form, comment: form.comment.trim() })
    photoResult.value = await uploadSelectedPhotos(savedRecord.value.flightRecordId)
    Object.assign(form, emptyForm())
    photos.value = []
    await nextTick()
    recordForm.value.resetValidation()
    showSuccess.value = true
  } catch (cause) {
    saveError.value = cause.message
  } finally {
    saving.value = false
  }
}
// 삭제 확인 창: 닫혀도 대상은 남겨 두어 닫히는 동안 내용이 비지 않게 합니다.
const showDelete = ref(false)
const deleteTarget = ref(null)
const deleting = ref(false)
const deleteError = ref('')
function askDelete(record) {
  deleteTarget.value = record
  deleteError.value = ''
  showDelete.value = true
}
async function confirmDelete() {
  if (deleting.value) return
  deleting.value = true
  deleteError.value = ''
  try {
    await travel.deleteRecord(deleteTarget.value.flightRecordId)
    showDelete.value = false
  } catch (cause) {
    deleteError.value = cause.message
  } finally {
    deleting.value = false
  }
}
async function viewRecords() {
  showSuccess.value = false
  await nextTick()
  document.getElementById('my-records')?.scrollIntoView({
    behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth',
    block: 'start',
  })
}
onMounted(() => {
  travel.loadRecords().catch((cause) => {
    listError.value = cause.message
  })
})
onBeforeRouteLeave(() => {
  const hasInput =
    form.airlineCode ||
    form.flightNumber ||
    form.depAirportCode ||
    form.arrAirportCode ||
    form.flightDate ||
    form.comment ||
    photos.value?.length ||
    form.seatClass !== 'ECONOMY'
  return !hasInput || window.confirm('작성 중인 내용이 있어요. 저장하지 않고 이동할까요?')
})
</script>
