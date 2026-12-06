<template>
  <q-page class="welcome-page page-shell">
    <section class="welcome-hero" aria-labelledby="welcome-title">
      <div class="hero-copy">
        <span class="eyebrow light"><span class="tiny-line" /> YOUR PERSONAL FLIGHT JOURNAL</span>
        <h1 id="welcome-title">
          어디로 떠났든,<br />당신의 비행은<br /><span>이야기가 되니까.</span>
        </h1>
        <p>
          설레던 이륙부터 낯선 도시의 첫 풍경까지.<br />흩어져 있던 비행의 순간을 한곳에 모아보세요.
        </p>
      </div>
      <div class="journey-art" aria-hidden="true">
        <div class="orbit orbit-one" />
        <div class="orbit orbit-two" />
        <div class="orbit orbit-three" />
        <span class="map-dot dot-seoul" /><span class="map-label label-seoul">SEOUL</span>
        <span class="map-dot dot-tokyo" /><span class="map-label label-tokyo">TOKYO</span>
        <svg class="flight-path" viewBox="0 0 560 240" fill="none">
          <path
            d="M62 180C170 5 365 10 490 132"
            stroke="#9fcbd4"
            stroke-width="1.5"
            stroke-dasharray="5 7"
          />
          <circle cx="62" cy="180" r="5" fill="#bdedf0" />
          <circle cx="490" cy="132" r="5" fill="#bdedf0" />
        </svg>
        <q-icon name="flight" class="hero-plane" />
        <div class="hero-ticket">
          <div class="ticket-top"><span>skylog.</span><span>BOARDING PASS</span></div>
          <div class="ticket-route">
            <div><strong>ICN</strong><span>서울 · 인천</span></div>
            <q-icon name="flight_takeoff" />
            <div><strong>NRT</strong><span>도쿄 · 나리타</span></div>
          </div>
          <div class="ticket-bottom">
            <span>PASSENGER<strong>YOUR NEXT STORY</strong></span
            ><span class="ticket-barcode" />
          </div>
        </div>
      </div>
      <div class="hero-bottom">
        <q-icon name="public" size="19px" /><span>세상은 넓고, 기록할 순간은 많으니까.</span>
      </div>
    </section>
    <section class="welcome-form-panel" aria-labelledby="nickname-title">
      <div class="welcome-form-content">
        <div class="welcome-step"><span class="step-marker">01</span><span>여행의 시작</span></div>
        <h2 id="nickname-title">어떤 이름으로<br />기록을 남길까요?</h2>
        <p class="section-description">가입 절차 없이, 나만의 닉네임으로 시작하세요.</p>
        <q-form class="nickname-form" @submit="startJourney">
          <label class="field-label" for="nickname"
            >닉네임 <span class="required-mark">*</span></label
          >
          <q-input
            for="nickname"
            aria-label="닉네임"
            v-model="nickname"
            outlined
            placeholder="예: 구름수집가"
            autocomplete="nickname"
            maxlength="12"
            counter
            :rules="nicknameRules"
            lazy-rules
            :error="Boolean(error)"
            :error-message="error"
            @update:model-value="error = ''"
          >
            <template #prepend><q-icon name="person_outline" color="grey-6" /></template>
          </q-input>
          <p class="field-hint">한글, 영문, 숫자, 밑줄(_)을 사용해 2~12자로 입력해 주세요.</p>
          <q-btn
            type="submit"
            unelevated
            color="primary"
            no-caps
            class="primary-action full-width"
            label="나의 비행 기록 시작하기"
          />
          <div class="nickname-note">
            <q-icon name="info_outline" size="18px" /><span
              >닉네임은 중복해서 사용할 수 없어요.<br />미리보기에서는 이 브라우저의 닉네임만
              확인해요.</span
            >
          </div>
        </q-form>
        <div class="welcome-benefits">
          <div>
            <span class="benefit-icon"><q-icon name="flight_takeoff" /></span
            ><span>탑승한 항공편을<br /><strong>차곡차곡 기록</strong></span>
          </div>
          <div>
            <span class="benefit-icon"><q-icon name="auto_stories" /></span
            ><span>소중한 여행을<br /><strong>나만의 이야기로</strong></span>
          </div>
        </div>
      </div>
    </section>
  </q-page>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTravelStore } from '@/stores/travel'
const router = useRouter()
const travel = useTravelStore()
const nickname = ref(travel.guest?.nickname ?? '')
const error = ref('')
const nicknameRules = [
  (value) => Boolean(value.trim()) || '닉네임을 입력해 주세요.',
  (value) =>
    /^[가-힣a-zA-Z0-9_]{2,12}$/.test(value.trim()) ||
    '한글, 영문, 숫자, 밑줄로 2~12자를 입력해 주세요.',
]
function startJourney() {
  try {
    travel.startGuest(nickname.value.trim())
    router.push({ name: 'new-record' })
  } catch (cause) {
    error.value = cause.message
  }
}
</script>
