<template>
  <div class="boarding-pass">
    <div class="boarding-top">
      <span>BOARDING MEMORIES</span><q-icon name="flight" size="23px" />
    </div>
    <div class="boarding-route">
      <div>
        <strong>{{ record.depAirportCode || 'FROM' }}</strong><span>{{
          airportCity(record.depAirportCode)
        }}</span>
      </div>
      <div class="boarding-route-line">
        <span /><q-icon name="flight_takeoff" size="24px" /><span />
      </div>
      <div>
        <strong>{{ record.arrAirportCode || 'TO' }}</strong><span>{{
          airportCity(record.arrAirportCode)
        }}</span>
      </div>
    </div>
    <div class="boarding-divider" />
    <dl class="boarding-details">
      <div>
        <dt>PASSENGER · 여행자</dt>
        <dd>{{ nickname }}</dd>
      </div>
      <div>
        <dt>DATE · 탑승일</dt>
        <dd>{{ record.flightDate?.replaceAll('-', '.') || '날짜를 선택해 주세요' }}</dd>
      </div>
      <div>
        <dt>FLIGHT · 편명</dt>
        <dd>{{ record.flightNumber || '—' }}</dd>
      </div>
      <div>
        <dt>CLASS · 좌석</dt>
        <dd>{{ seatLabel(record.seatClass) }}</dd>
      </div>
    </dl>
    <div class="boarding-barcode" aria-hidden="true" />
    <div class="boarding-foot">A FLIGHT TO REMEMBER</div>
  </div>
</template>
<script setup>
import { airportCity, seatLabel } from '@/data/flight-catalog'
defineProps({
  record: { type: Object, required: true },
  nickname: { type: String, required: true },
})
</script>
