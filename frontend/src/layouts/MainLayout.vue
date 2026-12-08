<template>
  <q-layout view="hHh lpR fFf" class="sky-layout">
    <q-header class="app-header">
      <q-toolbar class="app-toolbar">
        <router-link class="brand" to="/" aria-label="스카이로그 시작 화면">
          <span class="brand-symbol"><q-icon name="flight" size="24px" /></span>
          <span>skylog<span class="brand-dot">.</span></span>
        </router-link>
        <span class="header-description">나의 비행을 모으는 곳</span>
        <q-space />
        <nav class="header-nav" aria-label="주 메뉴">
          <router-link v-if="!travel.guest" to="/" :class="{ active: route.name === 'welcome' }"
            >시작하기</router-link
          >
          <template v-else>
            <router-link to="/records/new" :class="{ active: route.name === 'new-record' }"
              >기록 작성</router-link
            >
            <button type="button" class="nav-leave" @click="leave">나가기</button>
          </template>
        </nav>
        <div v-if="travel.guest" class="guest-button guest-badge">
          <q-avatar size="30px" class="guest-avatar">{{
            travel.guest.nickname.slice(0, 1)
          }}</q-avatar>
          <span class="guest-name">{{ travel.guest.nickname }}</span>
        </div>
      </q-toolbar>
    </q-header>
    <q-page-container><router-view /></q-page-container>
    <footer class="app-footer">
      <span><strong>skylog.</strong> Every flight, a little story.</span>
      <span>게스트 모드 · 이 브라우저에서 시작한 닉네임으로 기록이 이어집니다.</span>
    </footer>
  </q-layout>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { useTravelStore } from '@/stores/travel'
const route = useRoute()
const router = useRouter()
const travel = useTravelStore()

// 작성 중 확인 창에서 취소하면 이동하지 않고 게스트도 유지합니다.
async function leave() {
  const failure = await router.push({ name: 'welcome', query: { leave: '1' } })
  if (failure) return
  travel.leave()
  router.replace({ name: 'welcome' })
}
</script>
